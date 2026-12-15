package io.github.goose_patrol;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class GooseUtilTest {

    private Input input;
    private Graphics graphics;

    /** Minimal entity with no texture, hitbox scale 0.5 (radius = width / 2). */
    private static class TestEntity extends Entity {
        TestEntity(float x, float y, float w, float h) {
            super(x, y, w, h, null, 0.5f);
        }
        @Override
        void update(float delta) { }
    }

    @BeforeEach
    void setUp() {
        input = mock(Input.class);
        graphics = mock(Graphics.class);
        Gdx.input = input;
        Gdx.graphics = graphics;
        GooseUtil.colorTimer = 0f;
    }

    @AfterEach
    void tearDown() {
        Gdx.input = null;
        Gdx.graphics = null;
        GooseUtil.colorTimer = 0f;
    }

    // ---------- FR_ITEM_USE (key mapping) ----------

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: pressing key 1 selects item 1")
    void key1UsesItem1() {
        when(input.isKeyJustPressed(Input.Keys.NUM_1)).thenReturn(true);
        assertEquals(1, GooseUtil.getItemUsed());
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: pressing key 2 selects item 2")
    void key2UsesItem2() {
        when(input.isKeyJustPressed(Input.Keys.NUM_2)).thenReturn(true);
        assertEquals(2, GooseUtil.getItemUsed());
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: no item key pressed returns -1")
    void noKeyReturnsMinusOne() {
        assertEquals(-1, GooseUtil.getItemUsed());
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: if both keys are pressed in the same frame, item 1 wins (documents behaviour)")
    void bothKeysItem1Wins() {
        when(input.isKeyJustPressed(Input.Keys.NUM_1)).thenReturn(true);
        when(input.isKeyJustPressed(Input.Keys.NUM_2)).thenReturn(true);
        assertEquals(1, GooseUtil.getItemUsed());
    }

    // ---------- FR_GEESE_APPROACH (spawn placement) ----------

    @Test
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH (supporting): geese spawn 240-320 units from the player in x, on both sides")
    void spawnXInRangeOnBothSides() {
        Player p = mock(Player.class);
        when(p.getCenterX()).thenReturn(500f);
        boolean left = false, right = false;
        for (int i = 0; i < 2000; i++) {
            float x = GooseUtil.getEnemySpawnX(p);
            float d = Math.abs(x - 500f);
            assertTrue(d >= 240f - 1e-3f && d <= 320f + 1e-3f, "distance was " + d);
            if (x < 500f) left = true; else right = true;
        }
        assertTrue(left && right);
    }

    @Test
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH (supporting): geese spawn 240-320 units from the player in y, above and below")
    void spawnYInRangeOnBothSides() {
        Player p = mock(Player.class);
        when(p.getCenterY()).thenReturn(300f);
        boolean below = false, above = false;
        for (int i = 0; i < 2000; i++) {
            float y = GooseUtil.getEnemySpawnY(p);
            float d = Math.abs(y - 300f);
            assertTrue(d >= 240f - 1e-3f && d <= 320f + 1e-3f, "distance was " + d);
            if (y < 300f) below = true; else above = true;
        }
        assertTrue(below && above);
    }

    // ---------- separate() ----------

    @Test
    @DisplayName("separate moves only the target, away from the actor, by half the overlap")
    void separateMovesTargetHalfOverlap() {
        TestEntity target = new TestEntity(0, 0, 10, 10);
        TestEntity actor = new TestEntity(4, 0, 10, 10);
        GooseUtil.separate(target, actor);
        assertEquals(2f, target.getCenterX(), 1e-3f);
        assertEquals(5f, target.getCenterY(), 1e-3f);
        assertEquals(9f, actor.getCenterX(), 1e-3f);
    }

    @Test
    @DisplayName("separate leaves entities that are not overlapping unchanged")
    void separateNoOverlap() {
        TestEntity target = new TestEntity(0, 0, 10, 10);
        TestEntity actor = new TestEntity(50, 0, 10, 10);
        GooseUtil.separate(target, actor);
        assertEquals(5f, target.getCenterX(), 1e-3f);
    }

    @Test
    @DisplayName("separate leaves entities that are exactly touching unchanged")
    void separateTouching() {
        TestEntity target = new TestEntity(0, 0, 10, 10);
        TestEntity actor = new TestEntity(10, 0, 10, 10);
        GooseUtil.separate(target, actor);
        assertEquals(5f, target.getCenterX(), 1e-3f);
    }

    @Test
    @DisplayName("separate does nothing for entities at exactly the same position (documents limitation)")
    void separateCoincidentEntitiesUnchanged() {
        TestEntity target = new TestEntity(0, 0, 10, 10);
        TestEntity actor = new TestEntity(0, 0, 10, 10);
        GooseUtil.separate(target, actor);
        assertEquals(5f, target.getCenterX(), 1e-3f);
        assertFalse(Float.isNaN(target.getCenterX()));
    }

    // ---------- rainbowColors() ----------

    @Test
    @DisplayName("rainbowColors: first call after 0.5 s gives hue 30 (orange), fully opaque")
    void rainbowFirstColour() {
        when(graphics.getDeltaTime()).thenReturn(0.5f);
        Color c = GooseUtil.rainbowColors();
        assertEquals(1f, c.r, 0.01f);
        assertEquals(0.5f, c.g, 0.01f);
        assertEquals(0f, c.b, 0.01f);
        assertEquals(1f, c.a, 1e-6f);
    }

    @Test
    @DisplayName("rainbowColors: hue wraps back to red after 360")
    void rainbowHueWraps() {
        GooseUtil.colorTimer = 359f;
        when(graphics.getDeltaTime()).thenReturn(1f / 60f);
        Color c = GooseUtil.rainbowColors();
        assertEquals(1f, c.r, 0.01f);
        assertEquals(0f, c.g, 0.01f);
        assertEquals(0f, c.b, 0.01f);
    }

    @Test
    @DisplayName("rainbowColors: colour changes as time passes")
    void rainbowAdvancesWithTime() {
        when(graphics.getDeltaTime()).thenReturn(0.1f);
        Color first = GooseUtil.rainbowColors();
        Color second = GooseUtil.rainbowColors();
        assertTrue(second.g > first.g);
    }
}