package xyz.kweknation.coinflip;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.UUID;

public final class StatsManager {

    public record Stat(UUID id, String name, long wins, long losses, long profit) {
    }

    private final KwekCoinflip plugin;
    private final File file;
    private final YamlConfiguration yml;
    private boolean saveQueued = false;

    public StatsManager(KwekCoinflip plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "stats.yml");
        this.yml = YamlConfiguration.loadConfiguration(file);
    }

    public void record(UUID winner, String winnerName, UUID loser, String loserName, long stake, long payout) {
        bump(winner, winnerName, 1, 0, payout - stake);
        bump(loser, loserName, 0, 1, -stake);
        queueSave();
    }

    private void bump(UUID id, String name, long w, long l, long profit) {
        String base = "players." + id;
        yml.set(base + ".name", name);
        yml.set(base + ".wins", yml.getLong(base + ".wins") + w);
        yml.set(base + ".losses", yml.getLong(base + ".losses") + l);
        yml.set(base + ".profit", yml.getLong(base + ".profit") + profit);
    }

    public Stat get(UUID id) {
        String base = "players." + id;
        if (!yml.contains(base)) return null;
        return new Stat(id, yml.getString(base + ".name", "?"),
                yml.getLong(base + ".wins"), yml.getLong(base + ".losses"), yml.getLong(base + ".profit"));
    }

    public Stat findByName(String name) {
        ConfigurationSection sec = yml.getConfigurationSection("players");
        if (sec == null) return null;
        for (String key : sec.getKeys(false)) {
            if (name.equalsIgnoreCase(sec.getString(key + ".name", ""))) {
                try {
                    return get(UUID.fromString(key));
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        return null;
    }

    public List<Stat> top(int n) {
        List<Stat> all = new ArrayList<>();
        ConfigurationSection sec = yml.getConfigurationSection("players");
        if (sec != null) {
            for (String key : sec.getKeys(false)) {
                try {
                    Stat s = get(UUID.fromString(key));
                    if (s != null) all.add(s);
                } catch (IllegalArgumentException ignored) {
                }
            }
        }
        all.sort(Comparator.comparingLong(Stat::profit).reversed());
        return all.size() > n ? new ArrayList<>(all.subList(0, n)) : all;
    }

    public boolean broadcastsOff(UUID id) {
        return yml.getBoolean("muted." + id, false);
    }

    /** @return true if broadcasts are now ON */
    public boolean toggleBroadcasts(UUID id) {
        boolean nowMuted = !broadcastsOff(id);
        yml.set("muted." + id, nowMuted ? true : null);
        queueSave();
        return !nowMuted;
    }

    private void queueSave() {
        if (saveQueued || !plugin.isEnabled()) return;
        saveQueued = true;
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            saveQueued = false;
            final String data = yml.saveToString();
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> write(data));
        }, 100L);
    }

    public void saveNow() {
        write(yml.saveToString());
    }

    private synchronized void write(String data) {
        try {
            file.getParentFile().mkdirs();
            Files.writeString(file.toPath(), data, StandardCharsets.UTF_8);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save stats.yml: " + e.getMessage());
        }
    }
}
