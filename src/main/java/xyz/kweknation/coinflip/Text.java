package xyz.kweknation.coinflip;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

import java.util.Locale;

/** Formatting helpers: MiniMessage, KwekNation colours, ₱ amounts, small caps. */
public final class Text {
    public static final String GOLD = "#FFAA00";
    public static final String ORANGE = "#FF8A1F";
    public static final String GREEN = "#7CFC4B";
    public static final String RED = "#FF5555";
    public static final String GRAY = "#B8B8B8";
    public static final String PURPLE = "#B24BF3";

    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String SMALL = "ᴀʙᴄᴅᴇꜰɢʜɪᴊᴋʟᴍɴᴏᴘǫʀꜱᴛᴜᴠᴡxʏᴢ";
    private static KwekCoinflip plugin;

    private Text() {
    }

    static void init(KwekCoinflip p) {
        plugin = p;
    }

    public static Component parse(String mini, TagResolver... resolvers) {
        return MM.deserialize(mini, resolvers).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    public static Component msg(String key, TagResolver... resolvers) {
        String prefix = plugin.getConfig().getString("prefix", "");
        String body = plugin.getConfig().getString("messages." + key, "<red>Missing message: " + key);
        return MM.deserialize(prefix + " " + body, resolvers);
    }

    public static void send(CommandSender to, String key, TagResolver... resolvers) {
        to.sendMessage(msg(key, resolvers));
    }

    public static String symbol() {
        return plugin.getConfig().getString("currency-symbol", "₱");
    }

    /** Small caps for GUI labels (only letters, so don't pass MiniMessage tags). */
    public static String sc(String s) {
        if (!plugin.getConfig().getBoolean("small-caps-gui", true)) return s;
        StringBuilder sb = new StringBuilder(s.length());
        for (char c : s.toCharArray()) {
            char l = Character.toLowerCase(c);
            if (l >= 'a' && l <= 'z') sb.append(SMALL.charAt(l - 'a'));
            else sb.append(c);
        }
        return sb.toString();
    }

    public static String compact(long v) {
        if (v < 1000) return Long.toString(v);
        double d;
        String suf;
        if (v >= 1_000_000_000_000L) { d = v / 1e12; suf = "t"; }
        else if (v >= 1_000_000_000L) { d = v / 1e9; suf = "b"; }
        else if (v >= 1_000_000L) { d = v / 1e6; suf = "m"; }
        else { d = v / 1e3; suf = "k"; }
        String s = String.format(Locale.US, "%.2f", d);
        s = s.replaceAll("0+$", "").replaceAll("\\.$", "");
        return s + suf;
    }

    public static String money(long v) {
        return symbol() + compact(v);
    }

    public static String moneyFull(long v) {
        return symbol() + String.format(Locale.US, "%,d", v);
    }

    /** Green amount placeholder, e.g. {@code <amount>}. */
    public static TagResolver amt(String name, long v) {
        return Placeholder.parsed(name, "<" + GREEN + ">" + money(v) + "</" + GREEN + ">");
    }

    public static TagResolver side(String name, Side s) {
        return Placeholder.parsed(name, s.tag());
    }

    public static TagResolver str(String name, String v) {
        return Placeholder.unparsed(name, v);
    }

    /** +₱1.2k in green / -₱300 in red. */
    public static String signed(long v) {
        if (v < 0) return "<" + RED + ">-" + money(-v) + "</" + RED + ">";
        return "<" + GREEN + ">+" + money(v) + "</" + GREEN + ">";
    }

    public static String num(double d) {
        if (d == Math.rint(d)) return Long.toString((long) d);
        return String.format(Locale.US, "%.2f", d).replaceAll("0+$", "").replaceAll("\\.$", "");
    }

    public static String ago(long millis) {
        long s = Math.max(0, millis / 1000);
        if (s < 60) return s + "s";
        long m = s / 60;
        if (m < 60) return m + "m";
        return (m / 60) + "h " + (m % 60) + "m";
    }

    /** Accepts 1000, 1,000, 5k, 2.5m, 1b, 1t. Returns -1 if invalid. */
    public static long parseAmount(String raw) {
        if (raw == null) return -1;
        String s = raw.trim().toLowerCase(Locale.ROOT).replace(",", "").replace("_", "").replace(symbol().toLowerCase(Locale.ROOT), "");
        if (s.isEmpty()) return -1;
        double mult = 1;
        char last = s.charAt(s.length() - 1);
        if (last == 'k') mult = 1e3;
        else if (last == 'm') mult = 1e6;
        else if (last == 'b') mult = 1e9;
        else if (last == 't') mult = 1e12;
        if (mult != 1) s = s.substring(0, s.length() - 1);
        if (!s.matches("\\d+(\\.\\d+)?")) return -1;
        try {
            double v = Double.parseDouble(s) * mult;
            if (!Double.isFinite(v) || v < 1 || v > 1e15) return -1;
            return (long) Math.floor(v + 1e-6);
        } catch (NumberFormatException e) {
            return -1;
        }
    }
}
