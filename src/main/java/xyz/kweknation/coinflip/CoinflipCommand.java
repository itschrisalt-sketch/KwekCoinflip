package xyz.kweknation.coinflip;

import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import xyz.kweknation.coinflip.gui.BrowseMenu;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ThreadLocalRandom;

public final class CoinflipCommand implements CommandExecutor, TabCompleter {

    private final KwekCoinflip plugin;

    public CoinflipCommand(KwekCoinflip plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!sender.hasPermission("kwekcf.use")) {
            Text.send(sender, "no-permission");
            return true;
        }
        if (args.length == 0) {
            if (sender instanceof Player p) new BrowseMenu(plugin, p, 0).open(p);
            else help(sender);
            return true;
        }
        String sub = args[0].toLowerCase(Locale.ROOT);
        switch (sub) {
            case "help" -> help(sender);
            case "menu", "list", "browse" -> {
                if (sender instanceof Player p) new BrowseMenu(plugin, p, 0).open(p);
                else Text.send(sender, "players-only");
            }
            case "create", "start", "new" -> {
                if (!(sender instanceof Player p)) {
                    Text.send(sender, "players-only");
                    return true;
                }
                create(p, args, 1);
            }
            case "cancel" -> {
                if (!(sender instanceof Player p)) {
                    Text.send(sender, "players-only");
                    return true;
                }
                if (plugin.games().cancelAllOf(p.getUniqueId(), "cancelled") == 0) Text.send(p, "cancelled-none");
            }
            case "stats" -> stats(sender, args);
            case "top", "leaderboard", "lb" -> top(sender);
            case "toggle" -> {
                if (!(sender instanceof Player p)) {
                    Text.send(sender, "players-only");
                    return true;
                }
                Text.send(p, plugin.stats().toggleBroadcasts(p.getUniqueId()) ? "toggle-on" : "toggle-off");
            }
            case "reload" -> {
                if (!sender.hasPermission("kwekcf.admin")) {
                    Text.send(sender, "no-permission");
                    return true;
                }
                plugin.reloadConfig();
                Text.send(sender, "reloaded");
            }
            default -> {
                // Shortcut: /cf 5k heads
                if (Text.parseAmount(args[0]) > 0 && sender instanceof Player p) {
                    create(p, args, 0);
                } else {
                    help(sender);
                }
            }
        }
        return true;
    }

    private void create(Player p, String[] args, int amountIndex) {
        if (args.length <= amountIndex) {
            Text.send(p, "invalid-amount");
            return;
        }
        long amount = Text.parseAmount(args[amountIndex]);
        if (amount < 1) {
            Text.send(p, "invalid-amount");
            return;
        }
        Side side;
        if (args.length > amountIndex + 1) {
            side = Side.parse(args[amountIndex + 1]);
            if (side == null) {
                Text.send(p, "invalid-side");
                return;
            }
        } else {
            side = ThreadLocalRandom.current().nextBoolean() ? Side.HEADS : Side.TAILS;
        }
        plugin.games().create(p, side, amount);
    }

    private void help(CommandSender s) {
        for (String line : plugin.getConfig().getStringList("messages.help")) s.sendMessage(Text.parse(line));
    }

    private void stats(CommandSender sender, String[] args) {
        StatsManager.Stat st;
        String name;
        if (args.length > 1) {
            name = args[1];
            st = plugin.stats().findByName(name);
        } else if (sender instanceof Player p) {
            name = p.getName();
            st = plugin.stats().get(p.getUniqueId());
        } else {
            Text.send(sender, "players-only");
            return;
        }
        if (st == null) {
            Text.send(sender, "stats-none", Text.str("player", name));
            return;
        }
        long total = st.wins() + st.losses();
        double rate = total == 0 ? 0 : (st.wins() * 100.0 / total);
        sender.sendMessage(Text.msg("stats-header", Text.str("player", st.name())));
        sender.sendMessage(Text.parse(plugin.getConfig().getString("messages.stats-line", ""),
                Text.str("wins", String.valueOf(st.wins())), Text.str("losses", String.valueOf(st.losses())),
                Text.str("rate", Text.num(Math.round(rate * 10) / 10.0)),
                net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.parsed("profit", Text.signed(st.profit()))));
    }

    private void top(CommandSender sender) {
        List<StatsManager.Stat> list = plugin.stats().top(10);
        if (list.isEmpty()) {
            Text.send(sender, "top-empty");
            return;
        }
        sender.sendMessage(Text.msg("top-header"));
        int rank = 1;
        for (StatsManager.Stat st : list) {
            sender.sendMessage(Text.parse(plugin.getConfig().getString("messages.top-line", ""),
                    Text.str("rank", String.valueOf(rank++)), Text.str("player", st.name()),
                    Text.str("wins", String.valueOf(st.wins())), Text.str("losses", String.valueOf(st.losses())),
                    net.kyori.adventure.text.minimessage.tag.resolver.Placeholder.parsed("profit", Text.signed(st.profit()))));
        }
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            List<String> subs = new ArrayList<>(List.of("create", "cancel", "stats", "top", "toggle", "help", "menu"));
            if (sender.hasPermission("kwekcf.admin")) subs.add("reload");
            for (String s : subs) if (s.startsWith(args[0].toLowerCase(Locale.ROOT))) out.add(s);
        } else if (args.length == 2 && args[0].equalsIgnoreCase("create")) {
            out.addAll(List.of("1000", "5k", "10k", "100k", "1m"));
        } else if (args.length == 3 && args[0].equalsIgnoreCase("create")) {
            out.addAll(List.of("heads", "tails"));
        } else if (args.length == 2 && args[0].equalsIgnoreCase("stats")) {
            for (Player p : Bukkit.getOnlinePlayers()) out.add(p.getName());
        }
        String last = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        out.removeIf(s -> !s.toLowerCase(Locale.ROOT).startsWith(last));
        return out;
    }
}
