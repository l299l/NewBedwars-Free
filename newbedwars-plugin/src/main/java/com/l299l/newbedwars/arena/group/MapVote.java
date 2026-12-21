package com.l299l.newbedwars.arena.group;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.UUID;

public final class MapVote {
    private record Ballot(String option, int weight) {}

    private final Map<UUID, Ballot> votes = new HashMap<>();
    private boolean closed;
    private long closesAt;

    public boolean vote(UUID voter, String arena) {
        return vote(voter, arena, 1);
    }

    public boolean vote(UUID voter, String arena, int weight) {
        if (closed) return false;
        votes.put(voter, new Ballot(key(arena), weight));
        return true;
    }

    public void removeVoter(UUID voter) {
        votes.remove(voter);
    }

    public void removeOption(String arena) {
        String k = key(arena);
        votes.values().removeIf(b -> b.option().equals(k));
    }

    public String voteOf(UUID voter) {
        Ballot ballot = votes.get(voter);
        return ballot == null ? null : ballot.option();
    }

    public int votes(String arena) {
        String k = key(arena);
        int n = 0;
        for (Ballot b : votes.values()) {
            if (b.option().equals(k)) n += b.weight();
        }
        return n;
    }

    public long getClosesAt() {
        return closesAt;
    }

    public void setClosesAt(long closesAt) {
        this.closesAt = closesAt;
    }

    public Map<String, Integer> counts(Collection<String> options) {
        Map<String, Integer> counts = new LinkedHashMap<>();
        for (String option : options) counts.put(option, votes(option));
        return counts;
    }

    public String winner(List<String> options, Random random) {
        if (options.isEmpty()) return null;
        int best = -1;
        List<String> tied = new ArrayList<>();
        for (Map.Entry<String, Integer> e : counts(options).entrySet()) {
            if (e.getValue() > best) {
                best = e.getValue();
                tied.clear();
                tied.add(e.getKey());
            } else if (e.getValue() == best) {
                tied.add(e.getKey());
            }
        }
        return tied.get(random.nextInt(tied.size()));
    }

    public boolean isClosed() {
        return closed;
    }

    public void close() {
        closed = true;
    }

    private static String key(String arena) {
        return arena.toLowerCase(Locale.ROOT);
    }
}
