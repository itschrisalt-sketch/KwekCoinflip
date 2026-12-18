package xyz.kweknation.coinflip;

import java.util.Locale;

public enum Side {
    HEADS("#FFD43B"),
    TAILS("#FF8A1F");

    private final String color;

    Side(String color) {
        this.color = color;
    }

    public String color() {
        return color;
    }

    public Side other() {
        return this == HEADS ? TAILS : HEADS;
    }

    /** MiniMessage-coloured label, e.g. {@code <#FFD43B>HEADS</#FFD43B>}. */
    public String tag() {
        return "<" + color + ">" + name() + "</" + color + ">";
    }

    public static Side parse(String s) {
        if (s == null) return null;
        return switch (s.toLowerCase(Locale.ROOT)) {
            case "h", "head", "heads" -> HEADS;
            case "t", "tail", "tails" -> TAILS;
            default -> null;
        };
    }
}
