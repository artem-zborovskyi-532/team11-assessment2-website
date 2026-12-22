package io.github.goose_patrol;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;
import static org.mockito.Mockito.*;

class PlayerTest {

    private Input input;
    private Player p;

    @BeforeEach
    void setUp() {
        input = mock(Input.class);
        Gdx.input = input;
        p = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        p.reset(50, 50);
    }

    @AfterEach
    void tearDown() {
        Gdx.input = null;
    }

    private void press(int... keys) {
        for (int k : keys) when(input.isKeyPressed(k)).thenReturn(true);
    }

    // ---------- UR_MOVEMENT / FR_MOVE_KEYS ----------

    static Stream<Arguments> keyCases() {
        return Stream.of(
                arguments(Input.Keys.W, 0f, 120f),
                arguments(Input.Keys.UP, 0f, 120f),
                arguments(Input.Keys.S, 0f, -120f),
                arguments(Input.Keys.DOWN, 0f, -120f),
                arguments(Input.Keys.A, -120f, 0f),
                arguments(Input.Keys.LEFT, -120f, 0f),
                arguments(Input.Keys.D, 120f, 0f),
                arguments(Input.Keys.RIGHT, 120f, 0f));
    }

    @ParameterizedTest
    @MethodSource("keyCases")
    @Tag("FR_MOVE_KEYS")
    @Tag("UR_MOVEMENT")
    @DisplayName("FR_MOVE_KEYS: each WASD / arrow key moves the avatar one second of speed in its direction")
    void keyMovesAvatar(int key, float dx, float dy) {
        press(key);
        p.update(1f);
        assertEquals(50f + dx, p.getCenterX(), 1e-3f);
        assertEquals(50f + dy, p.getCenterY(), 1e-3f);
    }

    @Test
    @Tag("FR_MOVE_KEYS")
    @DisplayName("FR_MOVE_KEYS: diagonal movement is not faster than straight movement")
    void diagonalIsNormalised() {
        press(Input.Keys.W, Input.Keys.D);
        p.update(1f);
        float dist = (float) Math.hypot(p.getCenterX() - 50f, p.getCenterY() - 50f);
        assertEquals(120f, dist, 1e-3f);
    }

    @Test
    @Tag("FR_MOVE_KEYS")
    @DisplayName("FR_MOVE_KEYS: opposite keys cancel out")
    void oppositeKeysCancel() {
        press(Input.Keys.W, Input.Keys.S);
        p.update(1f);
        assertEquals(50f, p.getCenterY(), 1e-3f);
    }

    @Test
    @Tag("FR_MOVE_KEYS")
    @DisplayName("FR_MOVE_KEYS: no keys pressed means no movement")
    void noKeysNoMovement() {
        p.update(1f);
        assertEquals(50f, p.getCenterX(), 1e-3f);
        assertEquals(50f, p.getCenterY(), 1e-3f);
    }

    @Test
    @Tag("FR_MOVE_KEYS")
    @DisplayName("FR_MOVE_KEYS: distance moved scales with delta")
    void movementScalesWithDelta() {
        press(Input.Keys.D);
        p.update(0.5f);
        assertEquals(110f, p.getCenterX(), 1e-3f);
    }

    @Test
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: with delta 0 the avatar does not move even with keys held")
    void zeroDeltaFreezesAvatar() {
        press(Input.Keys.D, Input.Keys.W);
        p.update(0f);
        assertEquals(50f, p.getCenterX(), 1e-3f);
        assertEquals(50f, p.getCenterY(), 1e-3f);
    }

    // ---------- FR_MAP_LIMITS ----------

    @Test
    @Tag("FR_MAP_LIMITS")
    @DisplayName("FR_MAP_LIMITS: avatar cannot pass the right and top edges")
    void keepInsideMaxEdges() {
        p.hitbox.x = 500f; p.hitbox.y = 500f;
        p.keepInside(100f, 80f);
        assertEquals(90f, p.getCenterX(), 1e-3f); // 100 - width/2
        assertEquals(70f, p.getCenterY(), 1e-3f); // 80 - height/2
    }

    @Test
    @Tag("FR_MAP_LIMITS")
    @DisplayName("FR_MAP_LIMITS: avatar cannot pass the left and bottom edges")
    void keepInsideMinEdges() {
        p.hitbox.x = -50f; p.hitbox.y = -50f;
        p.keepInside(100f, 80f);
        assertEquals(10f, p.getCenterX(), 1e-3f);
        assertEquals(10f, p.getCenterY(), 1e-3f);
    }

    @Test
    @Tag("FR_MAP_LIMITS")
    @DisplayName("FR_MAP_LIMITS: a position inside the map is unchanged")
    void keepInsideLeavesInsidePositionAlone() {
        p.hitbox.x = 40f; p.hitbox.y = 30f;
        p.keepInside(100f, 80f);
        assertEquals(40f, p.getCenterX(), 1e-3f);
        assertEquals(30f, p.getCenterY(), 1e-3f);
    }

    // ---------- UR_LOSE / FR_COLLISION_COUNT ----------

    @Test
    @Tag("UR_LOSE")
    @DisplayName("UR_LOSE: reset gives full health")
    void resetGivesFullHealth() {
        assertEquals(p.MAX_HEALTH, p.getHealth());
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: a hit reduces health and counts one collision")
    void hitReducesHealthAndCounts() {
        p.hit(3f);
        assertEquals(7f, p.getHealth(), 1e-5f);
        assertEquals(1, p.getHits());
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: a second hit during the hit cooldown is ignored")
    void hitDuringCooldownIgnored() {
        p.hit(3f);
        p.hit(3f);
        assertEquals(1, p.getHits());
        assertEquals(7f, p.getHealth(), 1e-5f);
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: another hit counts once the cooldown has elapsed")
    void hitAfterCooldownCounts() {
        p.hit(3f);
        p.update(1f); // cooldown is 0.9 s
        p.hit(3f);
        assertEquals(2, p.getHits());
        assertEquals(4f, p.getHealth(), 1e-5f);
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: a shielded player takes no damage and no collision is counted")
    void shieldBlocksHit() {
        p.setShield(3f);
        p.hit(3f);
        assertEquals(0, p.getHits());
        assertEquals(p.MAX_HEALTH, p.getHealth());
    }

    @Test
    @Tag("UR_LOSE")
    @DisplayName("UR_LOSE: a player is hittable again after the shield expires")
    void hitWorksAfterShieldExpires() {
        p.setShield(1f);
        p.update(1.5f);
        assertFalse(p.isShielded());
        p.hit(3f);
        assertEquals(1, p.getHits());
    }

    @Test
    @Tag("UR_LOSE")
    @DisplayName("UR_LOSE: health never goes below zero after an update")
    void healthClampedAtZero() {
        p.hit(100f);
        p.update(0f);
        assertEquals(0f, p.getHealth());
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: reset clears the collision count")
    void resetClearsHits() {
        p.hit(1f);
        p.reset(50, 50);
        assertEquals(0, p.getHits());
    }

    @Test
    @DisplayName("reset(x, y) places the avatar's CENTRE at (x, y) (documents behaviour; constructor uses bottom-left)")
    void resetPositionsCentre() {
        p.reset(30f, 40f);
        assertEquals(30f, p.getCenterX(), 1e-3f);
        assertEquals(40f, p.getCenterY(), 1e-3f);
    }

    // ---------- FR_ITEM_EFFECT (player side) ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: shield is active for its duration, then expires")
    void shieldExpires() {
        p.setShield(3f);
        assertTrue(p.isShielded());
        p.update(2f);
        assertTrue(p.isShielded());
        p.update(1.5f);
        assertFalse(p.isShielded());
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: healing restores health at potency per second")
    void healingRestoresHealth() {
        p.hit(5f);
        p.setHealingPotency(0.6f);
        p.setHealingTimer(3f);
        p.update(1f);
        assertEquals(5.6f, p.getHealth(), 1e-4f);
        assertTrue(p.isHealing());
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: healing stops once its timer has run out")
    void healingStopsAfterTimer() {
        p.hit(5f);
        p.setHealingPotency(0.6f);
        p.setHealingTimer(1f);
        p.update(1.5f);
        float after = p.getHealth();
        assertFalse(p.isHealing());
        p.update(1f);
        assertEquals(after, p.getHealth(), 1e-6f);
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: healing never takes health above the maximum")
    void healingDoesNotExceedMax() {
        p.hit(0.1f);
        p.setHealingPotency(0.6f);
        p.setHealingTimer(3f);
        p.update(1f);
        assertTrue(p.getHealth() <= p.MAX_HEALTH,
                "health was " + p.getHealth());
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: shield and healing together heal at double rate")
    void bothItemsDoubleHealing() {
        p.hit(5f);
        p.setHealingPotency(0.6f);
        p.setShield(3f);
        p.setHealingTimer(3f);
        p.update(1f);
        assertEquals(6.2f, p.getHealth(), 1e-4f);
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: combining shield + healing counts one event, only once while both stay active")
    void bothItemsCountOnce() {
        GameCounter counter = mock(GameCounter.class);
        p.setCounter(counter);
        p.setHealingPotency(0.6f);
        p.setShield(3f);
        p.setHealingTimer(3f);
        p.update(1f);
        p.update(1f);
        verify(counter, times(1)).eventTriggered();
        verify(counter, never()).itemUsed();
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: combining shield + healing again after one ends counts another event")
    void bothItemsCountAgainAfterGap() {
        GameCounter counter = mock(GameCounter.class);
        p.setCounter(counter);
        p.setHealingPotency(0.6f);
        p.setShield(1f);
        p.setHealingTimer(1f);
        p.update(0.5f);
        p.setShield(0f);
        p.update(0.1f);
        p.setShield(1f);
        p.update(0.1f);
        verify(counter, times(2)).eventTriggered();
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: combining shield + healing reports the combo for the Double Up achievement")
    void bothItemsReportAchievement() {
        AchievementTracker achievements = mock(AchievementTracker.class);
        p.setAchievements(achievements);
        p.setShield(3f);
        p.setHealingTimer(3f);
        p.update(1f);
        p.update(1f);
        verify(achievements, times(1)).comboTriggered();
    }

    @Test
    @DisplayName("Combining shield + healing without a counter set does not fail")
    void bothItemsWithoutCounter() {
        p.setShield(3f);
        p.setHealingTimer(3f);
        assertDoesNotThrow(() -> p.update(1f));
    }

    // ---------- QR_COLOUR (partial) ----------

    @Test
    @DisplayName("Draw always resets the batch colour to white afterwards")
    void drawResetsColour() {
        Batch batch = mock(Batch.class);
        p.draw(batch);
        verify(batch).setColor(Color.WHITE);
    }

    @Test
    @Tag("QR_COLOUR")
    @DisplayName("Player flashes red while recently hit (the tint is the only cue; see manual test for QR_COLOUR)")
    void hitFlashesRed() {
        p.hit(1f);
        p.update(0.05f);
        Batch batch = mock(Batch.class);
        p.draw(batch);
        verify(batch).setColor(1f, 0.6f, 0.6f, 1f);
    }
}