package com.l299l.newbedwars.api.view;

import org.bukkit.Location;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

public interface GeneratorView {
    @NotNull GeneratorKind getKind();

    @NotNull Location getLocation();

    /**
     * The id of a {@link GeneratorKind#CUSTOM} generator in the {@code CustomGenerators} section of the
     * arena's generator file; null for the other kinds.
     *
     * @since 2.8-beta
     */
    @Nullable String getCustomId();
}
