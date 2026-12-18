package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextColor;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.Tag;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.command.CommandSender;

import java.util.ArrayList;
import java.util.List;

/**
 * MiniMessage helper. Besides the normal MiniMessage tags it adds the server theme:
 * &lt;primary&gt; &lt;secondary&gt; &lt;cmd&gt; &lt;text&gt; &lt;muted&gt; &lt;money&gt; &lt;success&gt; &lt;error&gt;
 * (colours come from the "theme:" section of config.yml) and &lt;sc:"some text"&gt; for small caps.
 */
public final class Messages {
    private static final MiniMessage MM = MiniMessage.miniMessage();
    private static final String[] THEME_KEYS = {
            "primary", "secondary", "cmd", "text", "muted", "money", "success", "error"
    };
    private static final String[] THEME_DEFAULTS = {
            "#FF69B4", "#FFC83D", "#FFFF55", "#EDEDED", "#A0A0A0", "#FFD84D", "#7CE38B", "#FF5C5C"
    };

    private final KwekBountyPlugin plugin;
    private TagResolver resolver;

    public Messages(KwekBountyPlugin plugin) {
        this.plugin = plugin;
        reload();
    }

    /** Re-reads the theme colours from the config. */
    public void reload() {
        TagResolver.Builder builder = TagResolver.builder();
        for (int i = 0; i < THEME_KEYS.length; i++) {
            String hex = plugin.getConfig().getString("theme." + THEME_KEYS[i], THEME_DEFAULTS[i]);
            TextColor color = TextColor.fromHexString(hex);
            if (color == null) color = TextColor.fromHexString(THEME_DEFAULTS[i]);
            builder.resolver(TagResolver.resolver(THEME_KEYS[i], Tag.styling(color)));
        }
        builder.resolver(TagResolver.resolver("sc", (args, ctx) -> {
            String text = args.popOr("The <sc> tag needs text, e.g. <sc:\"bounty\">").value();
            return Tag.selfClosingInserting(Component.text(SmallCaps.of(text)));
        }));
        this.resolver = builder.build();
    }

    public String raw(String key) {
        return plugin.getConfig().getString("messages." + key, key);
    }

    /** Replaces {key} placeholders (pairs of key, value) and parses MiniMessage. */
    public Component parse(String text, String... pairs) {
        for (int i = 0; i + 1 < pairs.length; i += 2) {
            text = text.replace("{" + pairs[i] + "}", pairs[i + 1]);
        }
        return MM.deserialize(text, resolver);
    }

    /** Message with the prefix in front. */
    public Component msg(String key, String... pairs) {
        return parse(raw("prefix") + raw(key), pairs);
    }

    /** Message without the prefix. */
    public Component plain(String key, String... pairs) {
        return parse(raw(key), pairs);
    }

    public List<Component> list(String key, String... pairs) {
        List<Component> out = new ArrayList<>();
        for (String line : plugin.getConfig().getStringList("messages." + key)) {
            out.add(parse(line, pairs));
        }
        return out;
    }

    public void send(CommandSender to, String key, String... pairs) {
        to.sendMessage(msg(key, pairs));
    }

    public void sendPlain(CommandSender to, String key, String... pairs) {
        to.sendMessage(plain(key, pairs));
    }

    public void sendList(CommandSender to, String key, String... pairs) {
        for (Component c : list(key, pairs)) to.sendMessage(c);
    }

    public String money(long amount) {
        return plugin.getConfig().getString("currency-symbol", "₱") + MoneyUtil.compact(amount);
    }

    public static String players(int n) {
        return n + (n == 1 ? " player" : " players");
    }
}
