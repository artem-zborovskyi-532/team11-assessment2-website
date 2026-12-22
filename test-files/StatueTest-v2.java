package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for Statue, one of the game's hidden events.
 * Covers the statue's own behaviour only. Hidden-until-triggered visibility,
 * who calls hit(), and whether the event helps or harms the player
 * are GameScreen behaviour and are not tested here.
 */
class StatueTest {

    private Texture normal;
    private Texture broken;
    private GameCounter counter;
    private Statue statue;

    @BeforeEach
    void setUp() {
        normal = mock(Texture.class);
        broken = mock(Texture.class);
        counter = mock(GameCounter.class);
        statue = new Statue(0, 0, 20, 10, normal, broken, 0.5f, counter);
    }

    /** Three hits, spaced past the 0.5 s cooldown, then one update. */
    private void breakStatue() {
        for (int i = 0; i < 3; i++) {
            statue.hit();
            statue.update(0.6f);
        }
    }

    // ---------- FR_HIDDEN_EVENTS / UR_EVENTS ----------

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: hidden event starts untriggered (statue intact, normal texture)")
    void startsIntact() {
        assertFalse(statue.isBroken());
        Batch batch = mock(Batch.class);
        statue.draw(batch);
        verify(batch).draw(normal, 0f, 0f, 20f, 10f);
    }

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: hidden event is triggered (statue breaks) after three separate hits")
    void breaksAfterThreeHits() {
        breakStatue();
        assertTrue(statue.isBroken());
    }

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: hidden event is not triggered after only two hits")
    void notBrokenAfterTwoHits() {
        statue.hit(); statue.update(0.6f);
        statue.hit(); statue.update(0.6f);
        assertFalse(statue.isBroken());
    }

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: hits during the 0.5 s cooldown are ignored")
    void rapidHitsCountOnce() {
        statue.hit();
        statue.hit();
        statue.hit();
        statue.update(0f);
        assertFalse(statue.isBroken());
    }

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: a hit counts again once the cooldown has elapsed")
    void hitCountsAfterCooldown() {
        statue.hit();
        statue.update(0.3f);
        statue.hit();
        statue.update(0.3f);
        statue.hit();
        statue.update(0.6f);
        statue.hit();
        statue.update(0f);
        assertTrue(statue.isBroken());
    }

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: Broken flag is set by update(), not by the third hit (documents behaviour)")
    void brokenFlagSetOnUpdate() {
        statue.hit(); statue.update(0.6f);
        statue.hit(); statue.update(0.6f);
        statue.hit();
        assertFalse(statue.isBroken());
        statue.update(0f);
        assertTrue(statue.isBroken());
    }

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: once triggered, the statue shows its broken texture")
    void brokenStatueUsesBrokenTexture() {
        breakStatue();
        Batch batch = mock(Batch.class);
        statue.draw(batch);
        verify(batch).draw(broken, 0f, 0f, 20f, 10f);
    }

    // ---------- FR_EVENT_COUNTER / UR_COUNTER ----------

    @Test
    @Tag("UR_COUNTER")
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: triggering the statue event increments the events counter once")
    void breakingIncrementsCounterOnce() {
        breakStatue();
        verify(counter, times(1)).eventTriggered();
    }

    @Test
    @Tag("UR_COUNTER")
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: an untriggered statue does not increment the events counter")
    void intactStatueDoesNotIncrement() {
        statue.hit();
        statue.update(0.6f);
        verify(counter, never()).eventTriggered();
    }

    @Test
    @Tag("UR_COUNTER")
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: breaking the statue does not count as an item used")
    void breakingDoesNotCountAsItem() {
        breakStatue();
        verify(counter, never()).itemUsed();
    }

    @Test
    @Tag("UR_COUNTER")
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: update() on an already broken statue increments again (documents latent defect)")
    void repeatedUpdateOnBrokenStatueIncrementsAgain() {
        breakStatue();
        statue.update(0.1f);
        statue.update(0.1f);
        verify(counter, times(3)).eventTriggered();
    }
}
