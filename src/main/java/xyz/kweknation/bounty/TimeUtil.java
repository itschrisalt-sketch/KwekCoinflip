package xyz.kweknation.bounty;

public final class TimeUtil {
    private TimeUtil() {}

    /** "just now", "5m ago", "3h ago", "2d ago". */
    public static String ago(long sinceMillis) {
        long s = Math.max(0, (System.currentTimeMillis() - sinceMillis) / 1000);
        if (s < 60) return "just now";
        long m = s / 60;
        if (m < 60) return m + "m ago";
        long h = m / 60;
        if (h < 24) return h + "h ago";
        return (h / 24) + "d ago";
    }
}
