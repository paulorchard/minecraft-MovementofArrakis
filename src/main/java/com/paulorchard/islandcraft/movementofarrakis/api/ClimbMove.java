package com.paulorchard.islandcraft.movementofarrakis.api;

/** The moves another mod can refuse or be told about. */
public enum ClimbMove {
    /** The one-movement climb of a low ledge, from the ground or straight over from the air. */
    DIRECT_CLIMB,
    /** Into a hang: the jump up from the ground, or a catch from the air. */
    GRAB,
    /** From the hang to standing on top. */
    PULL_UP
}
