package io.github.goose_patrol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests the timing shared by the migration, gosling and frenzy events.
 * A stub event with a 2 second cooldown and a 1 second duration records how often it starts.
 */
@Tag("UR_EVENTS")
class EventTest {

    private static class StubEvent extends Event {
        int starts;

        StubEvent() {
            super(2f, 1f);
        }

        @Override
        protected void startEvent() {
            starts++;
        }

        @Override
        protected void fireEvent() {
        }

        @Override
        protected void endEvent() {
        }
    }

    private StubEvent event;

    @BeforeEach
    void setUp() {
        event = new StubEvent();
    }

    private void startFirstOccurrence() {
        event.tick(1f);
        event.tick(1f);
        event.tick(0.1f);
    }

    // ---------- Cooldown and duration ----------

    @Test
    @DisplayName("UR_EVENTS: an event does not start before its cooldown has run out")
    void waitsForCooldown() {
        event.tick(1f);
        event.tick(1f);
        assertFalse(event.eventActive());
        assertEquals(0, event.starts);
    }

    @Test
    @DisplayName("UR_EVENTS: an event starts once its cooldown has run out")
    void startsAfterCooldown() {
        startFirstOccurrence();
        assertTrue(event.eventActive());
        assertEquals(1, event.starts);
    }

    @Test
    @DisplayName("UR_EVENTS: an active event does not start again while it lasts")
    void doesNotRestartWhileActive() {
        startFirstOccurrence();
        event.tick(0.3f);
        event.tick(0.3f);
        assertTrue(event.eventActive());
        assertEquals(1, event.starts);
    }

    @Test
    @DisplayName("UR_EVENTS: an event ends after its duration and comes back after its cooldown")
    void returnsAfterCooldown() {
        startFirstOccurrence();
        event.tick(1f);
        event.tick(0.1f);
        assertFalse(event.eventActive());
        event.tick(2f);
        event.tick(0.1f);
        assertTrue(event.eventActive());
        assertEquals(2, event.starts);
    }

    // ---------- Clearing the cooldown ----------

    @Test
    @DisplayName("UR_EVENTS: an event with its cooldown cleared starts at the next update")
    void clearedCooldownStartsAtOnce() {
        event.clearCooldown();
        event.tick(0.1f);
        assertTrue(event.eventActive());
        assertEquals(1, event.starts);
    }

    @Test
    @DisplayName("UR_EVENTS: clearing the cooldown of an active event does not extend or restart it")
    void clearedCooldownIgnoredWhileActive() {
        startFirstOccurrence();
        event.clearCooldown();
        event.tick(1f);
        event.tick(0.1f);
        assertFalse(event.eventActive());
        event.tick(1f);
        event.tick(0.1f);
        assertFalse(event.eventActive());
        assertEquals(1, event.starts);
    }
}
