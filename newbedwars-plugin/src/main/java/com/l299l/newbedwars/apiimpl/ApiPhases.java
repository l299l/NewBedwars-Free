package com.l299l.newbedwars.apiimpl;

import com.l299l.newbedwars.api.mode.PhaseInfo;
import com.l299l.newbedwars.arena.phases.Phase;
import com.l299l.newbedwars.arena.phases.PhaseAction;

import java.util.ArrayList;
import java.util.List;

public final class ApiPhases {
    private ApiPhases() {}

    public static PhaseInfo info(Phase phase) {
        List<String> actions = new ArrayList<>();
        for (PhaseAction action : phase.getActions()) actions.add(action.action());
        return new PhaseInfo(phase.getName(), phase.getInitialDuration(), actions);
    }
}
