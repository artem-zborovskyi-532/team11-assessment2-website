package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for StatueEvent, the statue event managed by EventManager.
 * Seeds are Mockito mocks that report whether they overlap the statue,
 * so each test controls exactly when the statue is hit.
 */
@Tag("UR_EVENTS")
class StatueEventTest {

    private Texture normal;
    private Texture broken;
    private StatueEvent statue;
    private Player player;
    private Array<SeedProjectile> hitting;
    private Array<SeedProjectile> missing;
    private float savedMaxFullness;

    @BeforeEach
    void setUp() {
        normal = mock(Texture.class);
        broken = mock(Texture.class);
        statue = new StatueEvent(0, 0, 20, 10, normal, broken, mock(Texture.class), mock(Texture.class), 0.5f);
        player = mock(Player.class);
        SeedProjectile onStatue = mock(SeedProjectile.class);
        when(onStatue.overlaps(statue)).thenReturn(true);
        hitting = Array.with(onStatue);
        missing = Array.with(mock(SeedProjectile.class));
        savedMaxFullness = Goose.maxFullness;
    }

    @AfterEach
    void tearDown() {
        Goose.maxFullness = savedMaxFullness;
    }

    private boolean hitThreeTimes() {
        boolean triggered = false;
        for (int i = 0; i < 3; i++) {
            triggered = statue.checkTrigger(player, hitting);
            statue.update(0.6f);
        }
        return triggered;
    }

    // ---------- Before triggering ----------

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: statue starts untriggered with its normal texture")
    void startsIntact() {
        assertFalse(statue.isBroken());
        Batch batch = mock(Batch.class);
        statue.draw(batch);
        verify(batch).draw(normal, 0f, 0f, 20f, 10f);
    }

    @Test
    @Tag("FR_EVENT_BALANCE")
    @DisplayName("FR_EVENT_BALANCE: statue is a harmful event")
    void statueIsHarmful() {
        assertFalse(statue.isBeneficial());
    }

    @Test
    @DisplayName("Statue is always drawn and blocks movement")
    void statueIsVisibleAndSolid() {
        assertTrue(statue.isVisible());
        assertTrue(statue.isSolid());
    }

    // ---------- Trigger ----------

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: seeds that miss the statue do not trigger it")
    void missesDoNotTrigger() {
        for (int i = 0; i < 5; i++) {
            assertFalse(statue.checkTrigger(player, missing));
            statue.update(0.6f);
        }
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: statue is triggered by three separate hits")
    void triggeredAfterThreeHits() {
        assertTrue(hitThreeTimes());
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: statue is not triggered after only two hits")
    void notTriggeredAfterTwoHits() {
        assertFalse(statue.checkTrigger(player, hitting));
        statue.update(0.6f);
        assertFalse(statue.checkTrigger(player, hitting));
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: hits during the 0.5 s cooldown are ignored")
    void rapidHitsCountOnce() {
        statue.checkTrigger(player, hitting);
        statue.checkTrigger(player, hitting);
        assertFalse(statue.checkTrigger(player, hitting));
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: a hit counts again once the cooldown has elapsed")
    void hitCountsAfterCooldown() {
        statue.checkTrigger(player, hitting);
        statue.update(0.3f);
        statue.checkTrigger(player, hitting);
        statue.update(0.3f);
        statue.checkTrigger(player, hitting);
        statue.update(0.6f);
        assertTrue(statue.checkTrigger(player, hitting));
    }

    // ---------- After triggering ----------

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: once triggered, the statue is broken and shows its broken texture")
    void triggeredStatueUsesBrokenTexture() {
        statue.trigger(player);
        assertTrue(statue.isBroken());
        Batch batch = mock(Batch.class);
        statue.draw(batch);
        verify(batch).draw(broken, 0f, 0f, 20f, 10f);
    }

    @Test
    @Tag("FR_EVENT_BALANCE")
    @DisplayName("FR_EVENT_BALANCE: a broken statue spawns a Long Boi straight away")
    void brokenStatueSpawnsLongBoi() {
        Array<Goose> geese = new Array<>();
        statue.trigger(player);
        statue.updateEffect(0.1f, geese);
        assertEquals(1, geese.size);
        assertEquals(50, geese.first().getPointsOnFeed());
    }

    @Test
    @Tag("FR_EVENT_BALANCE")
    @DisplayName("FR_EVENT_BALANCE: further Long Bois spawn every 25 seconds")
    void longBoiSpawnsOnInterval() {
        Array<Goose> geese = new Array<>();
        statue.trigger(player);
        statue.updateEffect(0.1f, geese);
        statue.updateEffect(24f, geese);
        assertEquals(1, geese.size);
        statue.updateEffect(1f, geese);
        assertEquals(2, geese.size);
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: breaking the statue through EventManager counts one event")
    void breakingCountsOneEvent() {
        GameCounter counter = new GameCounter();
        EventManager events = new EventManager(counter);
        events.add(statue);
        Array<Goose> geese = new Array<>();
        for (int i = 0; i < 6; i++) {
            events.update(0.6f, player, hitting, geese);
        }
        assertTrue(statue.isBroken());
        assertEquals(1, counter.getEventsTriggered());
        assertEquals(0, counter.getItemsUsed());
    }
}
