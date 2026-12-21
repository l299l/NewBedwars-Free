package com.l299l.newbedwars.panel.auth;

import java.util.Locale;
import java.util.regex.Pattern;

public record Account(String name, String passwordHash, String role, boolean mustChangePassword, long created, long oneTimeIssued) {
    public static final long ONE_TIME_LIFETIME_MILLIS = 24L * 60 * 60 * 1000;
    private static final Pattern NAME = Pattern.compile("[A-Za-z0-9_.-]{3,32}");

    public Account(String name, String passwordHash, String role, boolean mustChangePassword, long created) {
        this(name, passwordHash, role, mustChangePassword, created, 0);
    }

    public static boolean isValidName(String name) {
        return name != null && NAME.matcher(name).matches();
    }

    public String key() {
        return key(name);
    }

    public static String key(String name) {
        return name.toLowerCase(Locale.ROOT);
    }

    public Account withPassword(String hash, boolean mustChange) {
        return new Account(name, hash, role, mustChange, created, mustChange ? oneTimeIssued : 0);
    }

    public Account withOneTimePassword(String hash, long issuedAt) {
        return new Account(name, hash, role, true, created, issuedAt);
    }

    public boolean oneTimeExpired(long now) {
        return mustChangePassword && oneTimeIssued > 0 && now - oneTimeIssued > ONE_TIME_LIFETIME_MILLIS;
    }

    public Account withRole(String newRole) {
        return new Account(name, passwordHash, newRole, mustChangePassword, created, oneTimeIssued);
    }
}
