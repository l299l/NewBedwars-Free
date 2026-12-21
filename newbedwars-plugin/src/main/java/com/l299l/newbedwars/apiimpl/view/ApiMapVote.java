package com.l299l.newbedwars.apiimpl.view;

import com.l299l.newbedwars.api.view.MapVoteView;
import com.l299l.newbedwars.arena.IArena;
import com.l299l.newbedwars.arena.group.MapVote;
import com.l299l.newbedwars.arena.group.MapVoteManager;
import com.l299l.newbedwars.arena.group.VoteOption;
import com.l299l.newbedwars.utils.SafeRead;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public final class ApiMapVote implements MapVoteView {
    private final MapVoteManager manager;
    private final IArena host;
    private final MapVote vote;

    public ApiMapVote(MapVoteManager manager, IArena host, MapVote vote) {
        this.manager = manager;
        this.host = host;
        this.vote = vote;
    }

    @Override
    public String getArenaName() {
        return host.getArenaName();
    }

    @Override
    public Map<String, Integer> getVotes() {
        return SafeRead.retry(() -> {
            List<String> keys = new ArrayList<>();
            for (VoteOption option : manager.allOptions(host)) keys.add(option.key());
            return Collections.unmodifiableMap(vote.counts(keys));
        }, Map.of());
    }

    @Override
    public boolean isOpen() {
        return !vote.isClosed() && manager.isOpen(host);
    }

    @Override
    public long getClosesAt() {
        return vote.getClosesAt();
    }
}
