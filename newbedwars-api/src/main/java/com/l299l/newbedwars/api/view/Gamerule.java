package com.l299l.newbedwars.api.view;

import org.jetbrains.annotations.NotNull;

import java.util.Optional;

/**
 * A boolean rule of an arena, the same ones {@code /bw arena gamerule} sets. Read them with
 * {@link ArenaView#getGamerule} and change them with {@link com.l299l.newbedwars.api.edit.ArenaEditor#setGamerule}.
 * <p>
 * Constants may be added in later versions: a {@code switch} over this enum needs a {@code default} branch.
 *
 * @since 3.0.0
 */
public enum Gamerule {
    RANDOM_TEAMS("RandomTeams"),
    ALLOW_PARTIES("AllowParties"),
    ALLOW_SPECTATORS("AllowSpectators"),
    ALLOW_TEAM_CHAT("AllowTeamChat"),
    ALLOW_GLOBAL_CHAT("AllowGlobalChat"),
    ALLOW_PRIVATE_CHAT("AllowPrivateChat"),
    ALLOW_TEAM_DAMAGE("AllowTeamDamage"),
    MAKE_SWORDS_PERMANENT("MakeSwordsPermanent"),
    MAKE_TOOLS_PERMANENT("MakeToolsPermanent"),
    ALLOW_MULTIPLE_GOLEMS("AllowMultipleGolems"),
    SPLIT_PARTIES_TO_START("SplitPartiesToStart"),
    MAP_VOTE("MapVote"),
    TEAM_SELECTION("TeamSelection"),
    TEAM_SELECTION_BALANCED("TeamSelectionBalanced"),
    TEAM_SELECTION_PARTY_LEADER("TeamSelectionPartyLeader"),
    ALLOW_SPECTATING_OTHER_TEAMS("AllowSpectatingOtherTeams"),
    TEAM_CHAT_BY_DEFAULT("TeamChatByDefault"),
    PREVENT_VOID_DROPS("PreventVoidDrops"),
    /**
     * Whether health regenerates on its own when a game starts; a game phase can still turn it off later.
     *
     * @since 3.0.0
     */
    NATURAL_REGENERATION("NaturalRegeneration");

    private final String key;

    Gamerule(String key) {
        this.key = key;
    }

    /** The name of the rule in the arena file and in {@code /bw arena gamerule}, e.g. {@code AllowParties}. */
    public @NotNull String getKey() {
        return key;
    }

    /** Finds a rule by its {@link #getKey() key}, ignoring case. */
    public static @NotNull Optional<Gamerule> byKey(@NotNull String key) {
        for (Gamerule rule : values()) {
            if (rule.key.equalsIgnoreCase(key)) return Optional.of(rule);
        }
        return Optional.empty();
    }
}
