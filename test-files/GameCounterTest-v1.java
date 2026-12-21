package io.github.goose_patrol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for GameCounter, which keeps the items used and events triggered counts separately.
 */
@Tag("UR_COUNTER")
class GameCounterTest {

    private GameCounter counter;

    @BeforeEach
    void setUp() {
        counter = new GameCounter();
    }

    // ---------- Initial state ----------

    @Test
    @DisplayName("UR_COUNTER: both counts start at zero")
    void startsAtZero() {
        assertEquals(0, counter.getItemsUsed());
        assertEquals(0, counter.getEventsTriggered());
    }

    // ---------- FR_ITEM_COUNTER ----------

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using an item increases only the items used count")
    void itemUsedIncreasesOnlyItems() {
        counter.itemUsed();
        assertEquals(1, counter.getItemsUsed());
        assertEquals(0, counter.getEventsTriggered());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 5, 20})
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: items used count equals the number of items used")
    void itemCountMatchesUses(int uses) {
        for (int i = 0; i < uses; i++) counter.itemUsed();
        assertEquals(uses, counter.getItemsUsed());
    }

    // ---------- FR_EVENT_COUNTER ----------

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: triggering an event increases only the events count")
    void eventTriggeredIncreasesOnlyEvents() {
        counter.eventTriggered();
        assertEquals(1, counter.getEventsTriggered());
        assertEquals(0, counter.getItemsUsed());
    }

    @ParameterizedTest
    @ValueSource(ints = {1, 2, 5})
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: events count equals the number of events triggered")
    void eventCountMatchesTriggers(int triggers) {
        for (int i = 0; i < triggers; i++) counter.eventTriggered();
        assertEquals(triggers, counter.getEventsTriggered());
    }

    // ---------- Reset ----------

    @Test
    @Tag("FR_ITEM_COUNTER")
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("UR_COUNTER: reset sets both counts back to zero for a new game")
    void resetClearsBoth() {
        counter.itemUsed();
        counter.itemUsed();
        counter.eventTriggered();
        counter.reset();
        assertEquals(0, counter.getItemsUsed());
        assertEquals(0, counter.getEventsTriggered());
    }
}
