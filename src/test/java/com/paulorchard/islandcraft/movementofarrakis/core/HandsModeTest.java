package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandsModeTest {
    @Test
    void oldValuesBecomeArms() {
        for (String old : new String[] {"auto", "climbing", "AUTO"}) {
            assertTrue(HandsMode.isSavable(old));
            assertTrue(HandsMode.isOld(old));
            assertEquals(HandsMode.arms, HandsMode.parse(old));
        }
    }

    @Test
    void hiddenAndVanillaAreKept() {
        assertEquals(HandsMode.hidden, HandsMode.parse("hidden"));
        assertEquals(HandsMode.vanilla, HandsMode.parse("VANILLA"));
        assertFalse(HandsMode.isOld("hidden"));
        assertFalse(HandsMode.isOld("vanilla"));
        assertFalse(HandsMode.isSavable("sideways"));
    }

    @Test
    void onlyVanillaShowsVanillaHands() {
        assertTrue(HandsMode.arms.hidesVanillaHands());
        assertTrue(HandsMode.hidden.hidesVanillaHands());
        assertFalse(HandsMode.vanilla.hidesVanillaHands());
    }
}
