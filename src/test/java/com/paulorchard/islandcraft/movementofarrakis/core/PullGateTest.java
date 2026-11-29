package com.paulorchard.islandcraft.movementofarrakis.core;

import com.paulorchard.islandcraft.movementofarrakis.core.PullGate.Outcome;
import org.junit.jupiter.api.Test;

import java.util.function.BooleanSupplier;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.fail;

class PullGateTest {
    private static final BooleanSupplier YES = () -> true;
    private static final BooleanSupplier NO = () -> false;
    private static final BooleanSupplier NOT_ASKED = () -> fail("should not be asked");

    @Test
    void asksNothingUntilAQueuedPressIsDue() {
        assertEquals(Outcome.WAIT, PullGate.decide(false, false, 1, 0.3, NOT_ASKED, NOT_ASKED));
        assertEquals(Outcome.WAIT, PullGate.decide(true, true, 1, 0.3, NOT_ASKED, NOT_ASKED));
        assertEquals(Outcome.WAIT, PullGate.decide(true, false, 0.29, 0.3, NOT_ASKED, NOT_ASKED));
    }

    @Test
    void otherModsAreAskedOnlyAfterThereIsRoom() {
        assertEquals(Outcome.NO_ROOM, PullGate.decide(true, false, 0.3, 0.3, NO, NOT_ASKED));
    }

    @Test
    void startsOrIsRefused() {
        assertEquals(Outcome.START, PullGate.decide(true, false, 0.3, 0.3, YES, YES));
        assertEquals(Outcome.REFUSED, PullGate.decide(true, false, 0.3, 0.3, YES, NO));
    }
}
