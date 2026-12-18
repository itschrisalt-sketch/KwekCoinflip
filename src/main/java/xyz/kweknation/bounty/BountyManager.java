package xyz.kweknation.bounty;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.atomic.AtomicLong;
import java.util.logging.Level;

public final class BountyManager {

    public enum Sort {
        HIGHEST, NEWEST, ONLINE;

        public Sort next() {
            return values()[(ordinal() + 1) % values().length];
        }
    }

    private final KwekBountyPlugin plugin;
    private final File bountyFile;
    private final File statsFile;
    private final Map<UUID, Bounty> bounties = new LinkedHashMap<>();
    private final Map<UUID, Stats> stats = new HashMap<>();

    private final Object ioLock = new Object();
    private final AtomicLong saveSeq = new AtomicLong();
    private long writtenSeq = 0;

    public BountyManager(KwekBountyPlugin plugin) {
        this.plugin = plugin;
        this.bountyFile = new File(plugin.getDataFolder(), "bounties.yml");
        this.statsFile = new File(plugin.getDataFolder(), "stats.yml");
    }

    // ------------------------------------------------------------------ loading

    public void load() {
        bounties.clear();
        stats.clear();
        loadBounties();
        loadStats();
    }

    private void loadBounties() {
        if (!bountyFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(bountyFile);
        ConfigurationSection root = yaml.getConfigurationSection("bounties");
        if (root == null) return;
        for (String targetKey : root.getKeys(false)) {
            try {
                UUID target = UUID.fromString(targetKey);
                ConfigurationSection sec = root.getConfigurationSection(targetKey);
                if (sec == null) continue;
                Bounty b = new Bounty(target, sec.getLong("_since", System.currentTimeMillis()));
                for (String key : sec.getKeys(false)) {
                    if (key.equals("_since")) continue;
                    UUID placer = UUID.fromString(key);
                    long amount;
                    boolean anon = false;
                    if (sec.isConfigurationSection(key)) {
                        amount = sec.getLong(key + ".amount");
                        anon = sec.getBoolean(key + ".anon", false);
                    } else {
                        amount = sec.getLong(key);
                    }
                    if (amount > 0) b.add(placer, amount, anon);
                }
                if (b.total() > 0) bounties.put(target, b);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Skipping invalid entry in bounties.yml: " + targetKey);
            }
        }
    }

    private void loadStats() {
        if (!statsFile.exists()) return;
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(statsFile);
        ConfigurationSection root = yaml.getConfigurationSection("stats");
        if (root == null) return;
        for (String key : root.getKeys(false)) {
            try {
                UUID id = UUID.fromString(key);
                Stats s = new Stats();
                s.claims = root.getInt(key + ".claims");
                s.earned = root.getLong(key + ".earned");
                s.placed = root.getLong(key + ".placed");
                if (!s.isEmpty()) stats.put(id, s);
            } catch (IllegalArgumentException ex) {
                plugin.getLogger().warning("Skipping invalid entry in stats.yml: " + key);
            }
        }
    }

    // ------------------------------------------------------------------ saving

    private String bountiesYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Bounty b : bounties.values()) {
            String base = "bounties." + b.target();
            yaml.set(base + "._since", b.since());
            for (Map.Entry<UUID, Long> e : b.contributions().entrySet()) {
                String path = base + "." + e.getKey();
                if (b.isAnonymous(e.getKey())) {
                    yaml.set(path + ".amount", e.getValue());
                    yaml.set(path + ".anon", true);
                } else {
                    yaml.set(path, e.getValue());
                }
            }
        }
        return yaml.saveToString();
    }

    private String statsYaml() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Stats> e : stats.entrySet()) {
            String base = "stats." + e.getKey();
            yaml.set(base + ".claims", e.getValue().claims);
            yaml.set(base + ".earned", e.getValue().earned);
            yaml.set(base + ".placed", e.getValue().placed);
        }
        return yaml.saveToString();
    }

    /** Snapshot on the main thread, write the files off-thread so the server never lags. */
    public void save() {
        final String b = bountiesYaml();
        final String s = statsYaml();
        final long seq = saveSeq.incrementAndGet();
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(seq, b, s));
    }

    /** Blocking save, used on shutdown. */
    public void saveNow() {
        write(saveSeq.incrementAndGet(), bountiesYaml(), statsYaml());
    }

    private void write(long seq, String bountyData, String statsData) {
        synchronized (ioLock) {
            if (seq < writtenSeq) return; // a newer snapshot was already written
            try {
                plugin.getDataFolder().mkdirs();
                atomicWrite(bountyFile, bountyData);
                atomicWrite(statsFile, statsData);
                writtenSeq = seq;
            } catch (IOException ex) {
                plugin.getLogger().log(Level.SEVERE, "Could not save KwekBounty data", ex);
            }
        }
    }

    private static void atomicWrite(File target, String data) throws IOException {
        File tmp = new File(target.getParentFile(), target.getName() + ".tmp");
        Files.writeString(tmp.toPath(), data, StandardCharsets.UTF_8);
        try {
            Files.move(tmp.toPath(), target.toPath(),
                    StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
        } catch (IOException atomicFailed) {
            Files.move(tmp.toPath(), target.toPath(), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    // ------------------------------------------------------------------ bounties

    public Bounty get(UUID target) {
        return bounties.get(target);
    }

    public Bounty add(UUID target, UUID placer, long amount, boolean anon) {
        Bounty b = bounties.computeIfAbsent(target, id -> new Bounty(id, System.currentTimeMillis()));
        b.add(placer, amount, anon);
        if (!placer.equals(Bounty.SERVER)) stats(placer).placed += amount;
        save();
        return b;
    }

    public Bounty remove(UUID target) {
        Bounty b = bounties.remove(target);
        if (b != null) save();
        return b;
    }

    public List<Bounty> sorted() {
        return sorted(Sort.HIGHEST);
    }

    public List<Bounty> sorted(Sort sort) {
        List<Bounty> list = new ArrayList<>(bounties.values());
        Comparator<Bounty> byTotal = Comparator.comparingLong(Bounty::total).reversed();
        switch (sort) {
            case NEWEST -> list.sort(Comparator.comparingLong(Bounty::since).reversed());
            case ONLINE -> list.sort(Comparator
                    .comparing((Bounty b) -> Bukkit.getPlayer(b.target()) == null)
                    .thenComparing(byTotal));
            default -> list.sort(byTotal);
        }
        return list;
    }

    public long pool() {
        long sum = 0;
        for (Bounty b : bounties.values()) sum += b.total();
        return sum;
    }

    public int size() {
        return bounties.size();
    }

    // ------------------------------------------------------------------ stats

    public Stats stats(UUID id) {
        return stats.computeIfAbsent(id, k -> new Stats());
    }

    public Stats statsOrEmpty(UUID id) {
        Stats s = stats.get(id);
        return s == null ? new Stats() : s;
    }

    public void recordClaim(UUID hunter, long payout) {
        Stats s = stats(hunter);
        s.claims++;
        s.earned += payout;
        save();
    }

    /** Hunters ranked by total earnings. */
    public List<Map.Entry<UUID, Stats>> topHunters(int limit) {
        List<Map.Entry<UUID, Stats>> list = new ArrayList<>();
        for (Map.Entry<UUID, Stats> e : stats.entrySet()) {
            if (e.getValue().earned > 0) list.add(e);
        }
        list.sort((a, b) -> Long.compare(b.getValue().earned, a.getValue().earned));
        return list.size() > limit ? new ArrayList<>(list.subList(0, limit)) : list;
    }
}
