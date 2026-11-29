package com.paulorchard.islandcraft.movementofarrakis.api;

/** The moves another mod can refuse or be told about. */
public enum ClimbMove {
    /** The one-movement climb of a low ledge. */
    DIRECT_CLIMB,
    /** The jump up into a hang. */
    GRAB,
    /** From the hang to standing on top. */
    PULL_UP
}
