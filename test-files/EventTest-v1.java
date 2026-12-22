package io.github.goose_patrol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests that timed events (migration, goslings, frenzy) are counted by the events counter.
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
    private GameCounter counter;

    @BeforeEach
    void setUp() {
        event = new StubEvent();
        counter = mock(GameCounter.class);
        event.setCounter(counter);
    }

    private void startFirstOccurrence() {
        event.tick(1f);
        event.tick(1f);
        event.tick(0.1f);
    }

    // ---------- FR_EVENT_COUNTER ----------

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: an event is not counted before its cooldown has run out")
    void notCountedBeforeStart() {
        event.tick(1f);
        event.tick(1f);
        assertFalse(event.eventActive());
        verify(counter, never()).eventTriggered();
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: an event is counted once when it starts")
    void countedWhenStarted() {
        startFirstOccurrence();
        assertTrue(event.eventActive());
        assertEquals(1, event.starts);
        verify(counter, times(1)).eventTriggered();
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: an active event is not counted again while it lasts")
    void notCountedAgainWhileActive() {
        startFirstOccurrence();
        event.tick(0.3f);
        event.tick(0.3f);
        verify(counter, times(1)).eventTriggered();
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: an event is counted again each time it comes back after its cooldown")
    void countedEachOccurrence() {
        startFirstOccurrence();
        event.tick(1f);
        event.tick(0.1f);
        event.tick(2f);
        event.tick(0.1f);
        assertEquals(2, event.starts);
        verify(counter, times(2)).eventTriggered();
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: an event starting does not count as an item used")
    void notCountedAsItem() {
        startFirstOccurrence();
        verify(counter, never()).itemUsed();
    }

    @Test
    @DisplayName("An event without a counter still starts without failing")
    void startsWithoutCounter() {
        StubEvent uncounted = new StubEvent();
        assertDoesNotThrow(() -> {
            uncounted.tick(2f);
            uncounted.tick(0.1f);
        });
        assertTrue(uncounted.eventActive());
    }
}
