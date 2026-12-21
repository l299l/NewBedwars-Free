package com.l299l.newbedwars.api.group;

/**
 * Result of changing an arena group.
 *
 * @since 3.0.0
 */
public enum GroupResult {
    SUCCESS,
    /** The name is empty or contains spaces. */
    INVALID_NAME,
    /** A group can't have the name of an arena. */
    NAME_IS_ARENA,
    /** The material is not an item. */
    INVALID_ITEM,
    /** A group with that name exists. */
    EXISTS,
    /** There is no group with that name. */
    NOT_FOUND,
    ARENA_NOT_FOUND,
    ALREADY_IN_GROUP,
    IN_OTHER_GROUP,
    /** Team count or team size differs from the group's other arenas. */
    INCOMPATIBLE,
    NOT_IN_GROUP,
    /** Groups are managed by the lobby server of the network. */
    UNAVAILABLE
}
