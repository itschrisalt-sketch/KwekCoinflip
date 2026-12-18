package xyz.kweknation.bounty;

import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

public final class Bounty {
    /** Fake "placer" used for free bounties added by staff with /bounty server. */
    public static final UUID SERVER = new UUID(0L, 0L);

    private final UUID target;
    private final long since;
    private final Map<UUID, Long> contributions = new LinkedHashMap<>();
    private final Set<UUID> anonymous = new HashSet<>();

    public Bounty(UUID target, long since) {
        this.target = target;
        this.since = since;
    }

    public UUID target() {
        return target;
    }

    /** Epoch millis of when the first contribution was made. */
    public long since() {
        return since;
    }

    public void add(UUID placer, long amount, boolean anon) {
        contributions.merge(placer, amount, Long::sum);
        if (anon) anonymous.add(placer);
    }

    public boolean isAnonymous(UUID placer) {
        return anonymous.contains(placer);
    }

    public long total() {
        long sum = 0;
        for (long v : contributions.values()) sum += v;
        return sum;
    }

    public int contributors() {
        return contributions.size();
    }

    public Map.Entry<UUID, Long> top() {
        Map.Entry<UUID, Long> best = null;
        for (Map.Entry<UUID, Long> e : contributions.entrySet()) {
            if (best == null || e.getValue() > best.getValue()) best = e;
        }
        return best;
    }

    public Map<UUID, Long> contributions() {
        return Collections.unmodifiableMap(contributions);
    }
}
