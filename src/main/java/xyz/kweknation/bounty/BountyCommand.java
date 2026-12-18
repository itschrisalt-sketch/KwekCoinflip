package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.OptionalLong;
import java.util.UUID;

public final class BountyCommand implements CommandExecutor, TabCompleter {
    private final KwekBountyPlugin plugin;
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public BountyCommand(KwekBountyPlugin plugin) {
        this.plugin = plugin;
    }

    public void forget(UUID id) {
        cooldowns.remove(id);
    }

    @Override
    public boolean onCommand(CommandSender sender, Command cmd, String label, String[] args) {
        if (!sender.hasPermission("kwekbounty.use")) {
            plugin.messages().send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            if (label.equalsIgnoreCase("bounties") && sender instanceof Player) list(sender);
            else help(sender);
            return true;
        }
        switch (args[0].toLowerCase(Locale.ROOT)) {
            case "help" -> help(sender);
            case "list", "board", "gui" -> list(sender);
            case "check" -> check(sender, args);
            case "top" -> top(sender);
            case "stats" -> stats(sender, args);
            case "remove" -> remove(sender, args);
            case "server" -> server(sender, args);
            case "reload" -> reload(sender);
            default -> place(sender, args);
        }
        return true;
    }

    // ------------------------------------------------------------------ simple commands

    private void help(CommandSender sender) {
        Messages m = plugin.messages();
        m.sendList(sender, "help");
        if (sender.hasPermission("kwekbounty.admin")) m.sendList(sender, "help-admin");
    }

    private void list(CommandSender sender) {
        if (!(sender instanceof Player p)) {
            plugin.messages().send(sender, "players-only");
            return;
        }
        Fx.click(p);
        p.openInventory(new BountyMenu(plugin, p, 0, BountyManager.Sort.HIGHEST).getInventory());
    }

    private void check(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (args.length < 2) {
            m.send(sender, "usage");
            return;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            m.send(sender, "player-not-found", "player", args[1]);
            return;
        }
        Bounty b = plugin.manager().get(target.getUniqueId());
        String name = plugin.nameOf(target.getUniqueId());
        if (b == null) {
            m.send(sender, "no-bounty", "player", name);
            return;
        }
        m.send(sender, "check", "player", name, "total", m.money(b.total()),
                "placedby", Messages.players(b.contributors()), "since", TimeUtil.ago(b.since()));
    }

    /** Prints the leaderboard of best bounty hunters (also used by the GUI). */
    public void top(CommandSender sender) {
        Messages m = plugin.messages();
        List<Map.Entry<UUID, Stats>> hunters = plugin.manager().topHunters(10);
        m.sendPlain(sender, "top-header");
        if (hunters.isEmpty()) {
            m.sendPlain(sender, "top-empty");
        } else {
            int rank = 1;
            for (Map.Entry<UUID, Stats> e : hunters) {
                m.sendPlain(sender, "top-line", "rank", String.valueOf(rank++),
                        "player", plugin.nameOf(e.getKey()),
                        "claims", String.valueOf(e.getValue().claims),
                        "earned", m.money(e.getValue().earned));
            }
        }
        m.sendPlain(sender, "top-footer");
    }

    private void stats(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        OfflinePlayer target;
        if (args.length >= 2) {
            target = resolve(args[1]);
            if (target == null) {
                m.send(sender, "player-not-found", "player", args[1]);
                return;
            }
        } else if (sender instanceof Player p) {
            target = p;
        } else {
            m.send(sender, "usage");
            return;
        }
        UUID id = target.getUniqueId();
        Stats s = plugin.manager().statsOrEmpty(id);
        Bounty active = plugin.manager().get(id);
        m.sendList(sender, "stats-lines",
                "player", plugin.nameOf(id),
                "claims", String.valueOf(s.claims),
                "earned", m.money(s.earned),
                "placed", m.money(s.placed),
                "bounty", active == null ? m.raw("none") : m.money(active.total()));
    }

    private void remove(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!sender.hasPermission("kwekbounty.admin")) {
            m.send(sender, "no-permission");
            return;
        }
        if (args.length < 2) {
            m.send(sender, "usage");
            return;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            m.send(sender, "player-not-found", "player", args[1]);
            return;
        }
        Bounty b = plugin.manager().remove(target.getUniqueId());
        String name = plugin.nameOf(target.getUniqueId());
        if (b == null) {
            m.send(sender, "no-bounty", "player", name);
            return;
        }
        Economy eco = plugin.economy();
        if (eco != null) {
            for (Map.Entry<UUID, Long> e : b.contributions().entrySet()) {
                if (e.getKey().equals(Bounty.SERVER)) continue;
                eco.depositPlayer(Bukkit.getOfflinePlayer(e.getKey()), (double) e.getValue());
            }
        }
        m.send(sender, "removed", "player", name, "placedby", Messages.players(b.contributors()));
    }

    private void reload(CommandSender sender) {
        if (!sender.hasPermission("kwekbounty.admin")) {
            plugin.messages().send(sender, "no-permission");
            return;
        }
        plugin.reloadAll();
        plugin.messages().send(sender, "reloaded");
    }

    /** /bounty server <player> <amount> - staff add a free bounty (great for events). */
    private void server(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!sender.hasPermission("kwekbounty.admin")) {
            m.send(sender, "no-permission");
            return;
        }
        if (args.length < 3) {
            m.send(sender, "usage");
            return;
        }
        OfflinePlayer target = resolve(args[1]);
        if (target == null) {
            m.send(sender, "player-not-found", "player", args[1]);
            return;
        }
        OptionalLong parsed = MoneyUtil.parse(args[2]);
        if (parsed.isEmpty()) {
            m.send(sender, "invalid-amount");
            return;
        }
        long amount = parsed.getAsLong();
        UUID id = target.getUniqueId();
        Bounty b = plugin.manager().add(id, Bounty.SERVER, amount, false);
        String name = plugin.nameOf(id);
        String total = m.money(b.total());

        m.send(sender, "server-placed", "amount", m.money(amount), "player", name, "total", total);
        Player online = target.getPlayer();
        if (online != null) {
            m.send(online, "placed-target", "placer", m.raw("server-name"),
                    "amount", m.money(amount), "total", total);
            Fx.play(online, "block.note_block.bass", 1f, 0.7f);
        }
        if (plugin.getConfig().getBoolean("broadcast-on-place", true)) {
            Bukkit.broadcast(m.msg("broadcast-server", "amount", m.money(amount),
                    "player", name, "total", total));
        }
    }

    // ------------------------------------------------------------------ placing

    private void place(CommandSender sender, String[] args) {
        Messages m = plugin.messages();
        if (!(sender instanceof Player placer)) {
            m.send(sender, "players-only");
            return;
        }
        if (args.length < 2) {
            m.send(sender, "usage");
            return;
        }

        OfflinePlayer target = resolve(args[0]);
        if (target == null) {
            m.send(sender, "player-not-found", "player", args[0]);
            return;
        }
        if (!plugin.getConfig().getBoolean("allow-self", false)
                && target.getUniqueId().equals(placer.getUniqueId())) {
            m.send(sender, "cannot-self");
            return;
        }
        Player targetOnline = target.getPlayer();
        if (targetOnline != null && targetOnline.hasPermission("kwekbounty.immune")) {
            m.send(sender, "immune", "player", targetOnline.getName());
            return;
        }

        OptionalLong parsed = MoneyUtil.parse(args[1]);
        if (parsed.isEmpty()) {
            m.send(sender, "invalid-amount");
            return;
        }
        long amount = parsed.getAsLong();
        long min = plugin.getConfig().getLong("min-amount", 1000);
        long max = plugin.getConfig().getLong("max-amount", 0);
        if (amount < min) {
            m.send(sender, "too-low", "min", m.money(min));
            return;
        }
        if (max > 0 && amount > max) {
            m.send(sender, "too-high", "max", m.money(max));
            return;
        }

        boolean anon = false;
        if (args.length >= 3) {
            String flag = args[2].toLowerCase(Locale.ROOT);
            if (flag.equals("anon") || flag.equals("anonymous") || flag.equals("-a")) {
                if (!plugin.getConfig().getBoolean("allow-anonymous", true)) {
                    m.send(sender, "anonymous-disabled");
                    return;
                }
                if (!placer.hasPermission("kwekbounty.anonymous")) {
                    m.send(sender, "no-permission");
                    return;
                }
                anon = true;
            } else {
                m.send(sender, "usage");
                return;
            }
        }

        int cooldown = plugin.getConfig().getInt("place-cooldown-seconds", 10);
        if (cooldown > 0 && !placer.hasPermission("kwekbounty.bypass")) {
            Long last = cooldowns.get(placer.getUniqueId());
            if (last != null) {
                long left = (last + cooldown * 1000L - System.currentTimeMillis() + 999) / 1000;
                if (left > 0) {
                    m.send(sender, "cooldown", "seconds", String.valueOf(left));
                    return;
                }
            }
        }

        long fee = anon ? Math.round(amount * plugin.getConfig().getDouble("anonymous-fee-percent", 10) / 100.0) : 0;
        long cost = amount + fee;

        Economy eco = plugin.economy();
        if (eco == null) {
            m.send(sender, "economy-missing");
            return;
        }
        if (!eco.has(placer, (double) cost)) {
            m.send(sender, "not-enough-money", "amount", m.money(cost));
            return;
        }
        EconomyResponse response = eco.withdrawPlayer(placer, (double) cost);
        if (!response.transactionSuccess()) {
            m.send(sender, "payment-failed", "error", String.valueOf(response.errorMessage));
            return;
        }
        cooldowns.put(placer.getUniqueId(), System.currentTimeMillis());

        UUID targetId = target.getUniqueId();
        Bounty b = plugin.manager().add(targetId, placer.getUniqueId(), amount, anon);
        String targetName = plugin.nameOf(targetId);
        String total = m.money(b.total());
        String shownPlacer = anon ? m.raw("anonymous-name") : placer.getName();

        m.send(placer, "placed", "amount", m.money(amount), "player", targetName, "total", total);
        if (fee > 0) m.send(placer, "anonymous-fee", "fee", m.money(fee));
        Fx.play(placer, "entity.experience_orb.pickup", 1f, 1f);

        if (targetOnline != null && !targetOnline.equals(placer)) {
            m.send(targetOnline, "placed-target", "placer", shownPlacer,
                    "amount", m.money(amount), "total", total);
            Fx.play(targetOnline, "block.note_block.bass", 1f, 0.7f);
        }

        if (plugin.getConfig().getBoolean("broadcast-on-place", true)) {
            Component broadcast = m.msg("broadcast-placed", "placer", shownPlacer,
                    "amount", m.money(amount), "player", targetName, "total", total);
            for (Player pl : Bukkit.getOnlinePlayers()) {
                if (!pl.equals(placer)) pl.sendMessage(broadcast);
            }
            Bukkit.getConsoleSender().sendMessage(broadcast);
        }
    }

    private OfflinePlayer resolve(String name) {
        Player online = Bukkit.getPlayerExact(name);
        if (online != null) return online;
        OfflinePlayer off = Bukkit.getOfflinePlayerIfCached(name);
        if (off != null && off.hasPlayedBefore()) return off;
        return null;
    }

    // ------------------------------------------------------------------ tab complete

    @Override
    public List<String> onTabComplete(CommandSender sender, Command cmd, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (!sender.hasPermission("kwekbounty.use")) return out;
        boolean admin = sender.hasPermission("kwekbounty.admin");

        if (args.length == 1) {
            String prefix = args[0].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>(List.of("list", "check", "top", "stats", "help"));
            if (admin) options.addAll(List.of("remove", "server", "reload"));
            for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
            for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(prefix)) out.add(o);
        } else if (args.length == 2) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[1].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>();
            switch (sub) {
                case "check", "remove" -> {
                    for (Bounty b : plugin.manager().sorted()) options.add(plugin.nameOf(b.target()));
                }
                case "stats", "server" -> {
                    for (Player p : Bukkit.getOnlinePlayers()) options.add(p.getName());
                }
                case "list", "board", "gui", "top", "help", "reload" -> { }
                default -> options.addAll(List.of("1000", "5000", "10000", "50k", "100k", "1m"));
            }
            for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(prefix)) out.add(o);
        } else if (args.length == 3) {
            String sub = args[0].toLowerCase(Locale.ROOT);
            String prefix = args[2].toLowerCase(Locale.ROOT);
            List<String> options = new ArrayList<>();
            if (sub.equals("server")) {
                options.addAll(List.of("1000", "10k", "100k", "1m"));
            } else if (!List.of("list", "board", "gui", "check", "top", "stats", "help", "remove", "reload")
                    .contains(sub) && sender.hasPermission("kwekbounty.anonymous")
                    && plugin.getConfig().getBoolean("allow-anonymous", true)) {
                options.add("anon");
            }
            for (String o : options) if (o.toLowerCase(Locale.ROOT).startsWith(prefix)) out.add(o);
        }
        return out;
    }
}
