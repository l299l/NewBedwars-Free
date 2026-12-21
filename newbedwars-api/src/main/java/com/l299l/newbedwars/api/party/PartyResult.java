package com.l299l.newbedwars.api.party;

/**
 * Result of a {@link PartyService} call.
 *
 * @since 3.0.0
 */
public enum PartyResult {
    SUCCESS,
    /** The two players are the same. */
    SELF,
    /** The player who would join (or create a party) is already in one. */
    ALREADY_IN_PARTY,
    /** The acting player is not in a party. */
    NOT_IN_PARTY,
    /** The acting player is not the party leader. */
    NOT_LEADER,
    /** The target is not a member of the party. */
    NOT_MEMBER,
    /** There is no pending invite of that leader. */
    NO_INVITE,
    /** The party has too many pending invites. */
    TOO_MANY_INVITES,
    /** The invited player is not online. */
    TARGET_OFFLINE,
    /** Network mode: parties belong to the proxy and can't be changed here. */
    UNAVAILABLE
}
