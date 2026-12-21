package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.anyFloat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

/**
 * Tests for EventManager using a stub event whose trigger condition is set by the test.
 */
@Tag("UR_EVENTS")
class EventManagerTest {

    private static class StubEvent extends HiddenEvent {
        boolean condition;
        boolean solid;
        int triggers;
        int effects;

        StubEvent(Texture texture) {
            super(0, 0, 10, 10, texture, 0.5f, true);
        }

        @Override
        public boolean checkTrigger(Player player, Array<SeedProjectile> seeds) {
            return condition;
        }

        @Override
        public void onTrigger(Player player) {
            triggers++;
        }

        @Override
        public void updateEffect(float delta, Array<Goose> geese) {
            effects++;
        }

        @Override
        public boolean isSolid() {
            return solid;
        }
    }

    private GameCounter counter;
    private EventManager events;
    private Texture texture;
    private StubEvent event;
    private Player player;
    private Array<SeedProjectile> seeds;
    private Array<Goose> geese;

    @BeforeEach
    void setUp() {
        counter = mock(GameCounter.class);
        events = new EventManager(counter);
        texture = mock(Texture.class);
        event = new StubEvent(texture);
        events.add(event);
        player = mock(Player.class);
        seeds = new Array<>();
        geese = new Array<>();
    }

    private void update(int frames) {
        for (int i = 0; i < frames; i++) events.update(0.1f, player, seeds, geese);
    }

    // ---------- Triggering ----------

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: an event is not triggered while its condition is not met")
    void notTriggeredWithoutCondition() {
        update(3);
        assertFalse(event.isTriggered());
        assertEquals(0, event.triggers);
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: an event is triggered once when its condition is met")
    void triggeredOnceWhenConditionMet() {
        event.condition = true;
        update(5);
        assertTrue(event.isTriggered());
        assertEquals(1, event.triggers);
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: effects keep updating every frame after triggering")
    void effectsUpdateAfterTriggering() {
        update(2);
        assertEquals(0, event.effects);
        event.condition = true;
        update(4);
        assertEquals(3, event.effects);
    }

    // ---------- FR_EVENT_COUNTER ----------

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: an event is counted once however long its condition stays met")
    void eventCountedOnce() {
        event.condition = true;
        update(10);
        verify(counter, times(1)).eventTriggered();
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: an event that is not triggered is not counted")
    void untriggeredEventNotCounted() {
        update(10);
        verify(counter, never()).eventTriggered();
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: each triggered event is counted separately")
    void eachEventCounted() {
        StubEvent second = new StubEvent(texture);
        events.add(second);
        event.condition = true;
        second.condition = true;
        update(3);
        verify(counter, times(2)).eventTriggered();
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: triggering an event does not count as an item used")
    void eventNotCountedAsItem() {
        event.condition = true;
        update(3);
        verify(counter, never()).itemUsed();
    }

    // ---------- Drawing ----------

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: a hidden event is not drawn before it is triggered")
    void hiddenEventNotDrawnBeforeTrigger() {
        Batch batch = mock(Batch.class);
        events.draw(batch);
        verify(batch, never()).draw(eq(texture), anyFloat(), anyFloat(), anyFloat(), anyFloat());
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: a hidden event is drawn once it has been triggered")
    void hiddenEventDrawnAfterTrigger() {
        event.condition = true;
        update(1);
        Batch batch = mock(Batch.class);
        events.draw(batch);
        verify(batch).draw(texture, 0f, 0f, 10f, 10f);
    }

    // ---------- Collision ----------

    @Test
    @DisplayName("A solid event pushes an overlapping entity away")
    void solidEventSeparatesEntity() {
        event.solid = true;
        Player real = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        float startX = real.getCenterX();
        events.keepApart(real);
        assertNotEquals(startX, real.getCenterX());
    }

    @Test
    @DisplayName("A non-solid event does not move an overlapping entity")
    void nonSolidEventDoesNotSeparate() {
        Player real = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        float startX = real.getCenterX();
        float startY = real.getCenterY();
        events.keepApart(real);
        assertEquals(startX, real.getCenterX());
        assertEquals(startY, real.getCenterY());
    }
}
