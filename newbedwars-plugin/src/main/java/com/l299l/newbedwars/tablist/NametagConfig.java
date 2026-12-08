package com.l299l.newbedwars.tablist;

public record NametagConfig(Boolean enabled, String prefix, String suffix, Visibility visibility) {
    public static final String DEFAULT_PREFIX = "{teamColor}[{teamShort}] ";
    public static final NametagConfig EMPTY = new NametagConfig(null, null, null, null);

    public enum Visibility {
        ALWAYS,
        TEAM,
        NEVER
    }

    public NametagConfig merge(NametagConfig fallback) {
        if (fallback == null) return this;
        return new NametagConfig(enabled != null ? enabled : fallback.enabled,
                prefix != null ? prefix : fallback.prefix,
                suffix != null ? suffix : fallback.suffix,
                visibility != null ? visibility : fallback.visibility);
    }

    public boolean isEnabled() {
        return enabled == null || enabled;
    }

    public String prefixText() {
        return prefix == null ? DEFAULT_PREFIX : prefix;
    }

    public String suffixText() {
        return suffix == null ? "" : suffix;
    }

    public Visibility visibilityOrDefault() {
        return visibility == null ? Visibility.ALWAYS : visibility;
    }
}
