package com.l299l.newbedwars.api.text;

/**
 * What a placeholder needs to be resolved. A placeholder whose scope is not satisfied by the text it is used in
 * renders as empty.
 *
 * @since 2.9-beta
 */
public enum PlaceholderScope {
    /** Needs nothing; works in every text. */
    SERVER,
    /** Needs a player the text is about. */
    PLAYER,
    /** Needs an arena (the player plays, waits or spectates in one). */
    ARENA,
    /** Needs a team (the player is in one, or the text is about a team). */
    TEAM
}
