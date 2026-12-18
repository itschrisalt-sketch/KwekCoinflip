package xyz.kweknation.bounty;

/** Per-player bounty statistics. */
public final class Stats {
    public int claims;
    public long earned;
    public long placed;

    public boolean isEmpty() {
        return claims == 0 && earned == 0 && placed == 0;
    }
}
