package com.l299l.newbedwars.api.view;

import java.util.Set;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * Data an addon keeps on an arena or team, saved in the arena file. Each addon has its own namespace, so
 * addons never see each other's keys. Changes are written to disk shortly after, there is no save method.
 * <p>
 * The getters return {@code defaultValue} when the key is missing or holds another type, e.g. {@code getInt}
 * on a text value.
 * <p>
 * The getters, {@link #has} and {@link #keys} are safe from any thread (momentarily stale at worst). {@code set} and
 * {@code remove} must be called on the server main thread and throw {@link IllegalStateException} otherwise.
 */
public interface ExtraData {
    @Nullable String getString(@NotNull String key, @Nullable String defaultValue);

    int getInt(@NotNull String key, int defaultValue);

    double getDouble(@NotNull String key, double defaultValue);

    boolean getBoolean(@NotNull String key, boolean defaultValue);

    /** A {@code null} value removes the key. */
    void set(@NotNull String key, @Nullable String value);

    void set(@NotNull String key, int value);

    void set(@NotNull String key, double value);

    void set(@NotNull String key, boolean value);

    boolean has(@NotNull String key);

    void remove(@NotNull String key);

    /** A copy; changing it doesn't change the data. */
    @NotNull Set<String> keys();
}
