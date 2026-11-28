package com.paulorchard.islandcraft.movementofarrakis.core;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class HandsModeTest {
    @Test
    void autoFollowsFirstPersonModel() {
        assertTrue(HandsMode.auto.hidesHands(true));
        assertFalse(HandsMode.auto.hidesHands(false));
    }

    @Test
    void hiddenAndVanillaIgnoreFirstPersonModel() {
        for (boolean present : new boolean[] {true, false}) {
            assertTrue(HandsMode.parse("hidden").hidesHands(present));
            assertFalse(HandsMode.parse("vanilla").hidesHands(present));
        }
    }

    @Test
    void oldClimbingIsAcceptedAndBecomesAuto() {
        assertTrue(HandsMode.isSavable("climbing"));
        assertTrue(HandsMode.isOld("climbing"));
        assertEquals(HandsMode.auto, HandsMode.parse("climbing"));
    }

    @Test
    void savedValuesAreKeptAndNonsenseIsNotSavable() {
        assertEquals(HandsMode.hidden, HandsMode.parse("hidden"));
        assertEquals(HandsMode.vanilla, HandsMode.parse("VANILLA"));
        assertFalse(HandsMode.isOld("hidden"));
        assertFalse(HandsMode.isSavable("sideways"));
    }
}
