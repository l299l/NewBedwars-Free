package com.l299l.newbedwars.tablist;

public record BelowNameConfig(boolean enabled, String format, String title) {
    public static final String DEFAULT_FORMAT = "<red>{health}❤";
    public static final BelowNameConfig OFF = new BelowNameConfig(false, DEFAULT_FORMAT, "");
}
