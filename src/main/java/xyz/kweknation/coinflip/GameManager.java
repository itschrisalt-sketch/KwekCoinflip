package xyz.kweknation.coinflip;

import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import xyz.kweknation.coinflip.gui.BrowseMenu;
import xyz.kweknation.coinflip.gui.FlipMenu;

import java.io.File;
import java.io.IOException;
import java.security.SecureRandom;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Owns all open coinflips. Money is escrowed (withdrawn) when a game is created and the
 * result is rolled + paid out the instant someone joins, so a crash/disconnect can never
 * eat money. Open games are mirrored to games.yml so a crash refunds them on next start.
 */
public final class GameManager {

    private final KwekCoinflip plugin;
    private final Map<Integer, Game> games = new LinkedHashMap<>();
    /** Escrow that still needs to be refunded (loaded from disk after a crash or failed refund). */
    private final List<Game> pending = new ArrayList<>();
    private final SecureRandom rng = new SecureRandom();
    private final File file;
    private int nextId = 1;

    public GameManager(KwekCoinflip plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "games.yml");
        load();
    }

    // ───────────────────────── persistence ─────────────────────────

    private void load() {
        if (!file.exists()) return;
        YamlConfiguration y = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection s = y.getConfigurationSection("games");
        if (s == null) return;
        for (String k : s.getKeys(false)) {
            ConfigurationSection g = s.getConfigurationSection(k);
            if (g == null) continue;
            try {
                pending.add(new Game(0, UUID.fromString(g.getString("owner", "")), g.getString("name", "?"),
                        Side.valueOf(g.getString("side", "HEADS")), g.getLong("amount"), g.getLong("created")));
            } catch (IllegalArgumentException ignored) {
            }
        }
    }

    private void save() {
        YamlConfiguration y = new YamlConfiguration();
        int i = 0;
        List<Game> all = new ArrayList<>(games.values());
        all.addAll(pending);
        for (Game g : all) {
            String p = "games." + (i++);
            y.set(p + ".owner", g.owner().toString());
            y.set(p + ".name", g.ownerName());
            y.set(p + ".side", g.side().name());
            y.set(p + ".amount", g.amount());
            y.set(p + ".created", g.created());
        }
        try {
            plugin.getDataFolder().mkdirs();
            y.save(file);
        } catch (IOException e) {
            plugin.getLogger().warning("Could not save games.yml: " + e.getMessage());
        }
    }

    // ───────────────────────── lifecycle ─────────────────────────

    public void start() {
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 20L * 5, 20L * 30);
    }

    private void tick() {
        tryRecoverPending();
        long expireMs = plugin.getConfig().getLong("limits.game-expire-minutes", 30) * 60_000L;
        if (expireMs <= 0) return;
        long now = System.currentTimeMillis();
        for (Game g : new ArrayList<>(games.values())) {
            if (now - g.created() >= expireMs) remove(g, "expired");
        }
    }

    private void tryRecoverPending() {
        if (pending.isEmpty() || !plugin.economy().available()) return;
        Iterator<Game> it = pending.iterator();
        while (it.hasNext()) {
            Game g = it.next();
            OfflinePlayer op = Bukkit.getOfflinePlayer(g.owner());
            if (plugin.economy().deposit(op, g.amount())) {
                it.remove();
                plugin.getLogger().info("Refunded leftover coinflip escrow of " + g.amount() + " to " + g.ownerName());
                Player online = op.getPlayer();
                if (online != null) Text.send(online, "cancelled", Text.amt("amount", g.amount()));
            }
        }
        save();
    }

    /** Refund everything still open (server stopping / plugin disabling). */
    public void shutdown() {
        for (Game g : new ArrayList<>(games.values())) {
            games.remove(g.id());
            refund(g);
        }
        save();
    }

    // ───────────────────────── queries ─────────────────────────

    public Game get(int id) {
        return games.get(id);
    }

    public List<Game> sorted() {
        List<Game> list = new ArrayList<>(games.values());
        list.sort(Comparator.<Game>comparingLong(Game::amount).reversed().thenComparingInt(Game::id));
        return list;
    }

    public int countOf(UUID owner) {
        int n = 0;
        for (Game g : games.values()) if (g.owner().equals(owner)) n++;
        return n;
    }

    public double taxPercent() {
        return Math.max(0, Math.min(100, plugin.getConfig().getDouble("bets.tax-percent", 5.0)));
    }

    public long taxOf(long pot) {
        return (long) Math.floor(pot * taxPercent() / 100.0);
    }

    public long payoutOf(long amount) {
        long pot = amount * 2;
        return pot - taxOf(pot);
    }

    // ───────────────────────── create / cancel ─────────────────────────

    public boolean create(Player p, Side side, long amount) {
        if (!plugin.economy().available()) {
            Text.send(p, "no-economy");
            return false;
        }
        long min = plugin.getConfig().getLong("bets.min", 100);
        long max = plugin.getConfig().getLong("bets.max", 1_000_000_000L);
        if (amount < min) {
            Text.send(p, "min-bet", Text.amt("amount", min));
            return false;
        }
        if (amount > max) {
            Text.send(p, "max-bet", Text.amt("amount", max));
            return false;
        }
        int limit = plugin.getConfig().getInt("limits.max-active-games", 3);
        if (limit > 0 && !p.hasPermission("kwekcf.bypass.limit") && countOf(p.getUniqueId()) >= limit) {
            Text.send(p, "max-games", Placeholder.unparsed("max", String.valueOf(limit)));
            return false;
        }
        if (!plugin.economy().has(p, amount)) {
            Text.send(p, "not-enough", Text.amt("amount", amount));
            return false;
        }
        if (!plugin.economy().withdraw(p, amount)) {
            Text.send(p, "economy-failed");
            return false;
        }
        Game g = new Game(nextId++, p.getUniqueId(), p.getName(), side, amount, System.currentTimeMillis());
        games.put(g.id(), g);
        save();
        Text.send(p, "created", Text.side("side", side), Text.amt("amount", amount));

        long announceMin = plugin.getConfig().getLong("announce.new-game-min", 10000);
        if (announceMin >= 0 && amount >= announceMin) {
            for (Player o : Bukkit.getOnlinePlayers()) {
                if (plugin.stats().broadcastsOff(o.getUniqueId())) continue;
                Text.send(o, "announce-new", Text.str("player", p.getName()), Text.amt("amount", amount), Text.side("side", side));
            }
        }
        refreshMenus();
        return true;
    }

    public int cancelAllOf(UUID owner, String messageKey) {
        int n = 0;
        for (Game g : new ArrayList<>(games.values())) {
            if (g.owner().equals(owner)) {
                remove(g, messageKey);
                n++;
            }
        }
        return n;
    }

    /** Removes a game, refunds the owner and optionally tells them (messageKey may be null). */
    public void remove(Game g, String messageKey) {
        if (games.remove(g.id()) == null) return;
        refund(g);
        save();
        if (messageKey != null) {
            Player online = Bukkit.getPlayer(g.owner());
            if (online != null) Text.send(online, messageKey, Text.amt("amount", g.amount()));
        }
        refreshMenus();
    }

    private void refund(Game g) {
        OfflinePlayer op = Bukkit.getOfflinePlayer(g.owner());
        if (!plugin.economy().deposit(op, g.amount())) {
            pending.add(g);
            plugin.getLogger().warning("Could not refund " + g.amount() + " to " + g.ownerName() + " right now; queued for retry.");
        }
    }

    // ───────────────────────── join / flip ─────────────────────────

    public void join(Player joiner, int id) {
        Game g = games.get(id);
        if (g == null) {
            Text.send(joiner, "game-gone");
            return;
        }
        if (g.owner().equals(joiner.getUniqueId())) {
            Text.send(joiner, "own-game");
            return;
        }
        Player owner = Bukkit.getPlayer(g.owner());
        if (owner == null || !owner.isOnline()) {
            remove(g, null);
            Text.send(joiner, "game-gone");
            return;
        }
        if (!plugin.economy().available()) {
            Text.send(joiner, "no-economy");
            return;
        }
        if (!plugin.economy().has(joiner, g.amount())) {
            Text.send(joiner, "not-enough", Text.amt("amount", g.amount()));
            return;
        }
        if (!plugin.economy().withdraw(joiner, g.amount())) {
            Text.send(joiner, "economy-failed");
            return;
        }

        // Claim the game first so it can never be joined twice.
        games.remove(g.id());

        Side result = rng.nextBoolean() ? Side.HEADS : Side.TAILS;
        boolean ownerWins = result == g.side();
        Player winner = ownerWins ? owner : joiner;
        Player loser = ownerWins ? joiner : owner;
        long pot = g.amount() * 2;
        long tax = taxOf(pot);
        long payout = pot - tax;

        if (!plugin.economy().deposit(winner, payout)) {
            // Payout failed: give both stakes back, nobody loses anything.
            refund(g);
            if (!plugin.economy().deposit(joiner, g.amount())) {
                pending.add(new Game(0, joiner.getUniqueId(), joiner.getName(), g.side().other(), g.amount(), System.currentTimeMillis()));
            }
            save();
            Text.send(owner, "economy-failed");
            Text.send(joiner, "economy-failed");
            refreshMenus();
            return;
        }
        save();
        plugin.stats().record(winner.getUniqueId(), winner.getName(), loser.getUniqueId(), loser.getName(), g.amount(), payout);

        final String taxText = Text.num(taxPercent());
        Runnable announce = () -> {
            if (winner.isOnline()) {
                Text.send(winner, "result-win", Text.amt("amount", payout), Text.str("player", loser.getName()),
                        Text.side("side", result), Text.str("tax", taxText));
            }
            if (loser.isOnline()) {
                Text.send(loser, "result-lose", Text.amt("amount", g.amount()), Text.str("player", winner.getName()),
                        Text.side("side", result));
            }
            long bigMin = plugin.getConfig().getLong("announce.big-win-min-pot", 100000);
            if (bigMin >= 0 && pot >= bigMin) {
                for (Player o : Bukkit.getOnlinePlayers()) {
                    if (plugin.stats().broadcastsOff(o.getUniqueId())) continue;
                    Text.send(o, "broadcast-win", Text.str("winner", winner.getName()), Text.str("loser", loser.getName()),
                            Text.amt("amount", payout), Text.side("side", result));
                }
            }
        };

        FlipMenu menu = new FlipMenu(plugin, owner, g.side(), joiner, result, winner, payout, announce);
        Bukkit.getScheduler().runTask(plugin, menu::start);
        refreshMenus();
    }

    public void refreshMenus() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof BrowseMenu bm) {
                bm.render();
            }
        }
    }
}
