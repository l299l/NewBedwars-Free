package com.l299l.newbedwars.arena.phases;

public final class PhaseActionRun {
    private static Phase phase;
    private static boolean forced;

    private PhaseActionRun() {}

    public static void forcing(Runnable task) {
        boolean before = forced;
        forced = true;
        try {
            task.run();
        } finally {
            forced = before;
        }
    }

    public static void within(Phase current, Runnable task) {
        Phase before = phase;
        phase = current;
        try {
            task.run();
        } finally {
            phase = before;
        }
    }

    public static Phase phase() {
        return phase;
    }

    public static boolean forced() {
        return forced;
    }
}
