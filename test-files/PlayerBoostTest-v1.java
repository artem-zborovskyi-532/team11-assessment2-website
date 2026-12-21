package io.github.goose_patrol;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for the Player behaviour added in assessment 2: temporary and permanent
 * damage and speed boosts, regeneration, health kits and revive.
 * Gdx.input is a Mockito mock (no keys pressed unless stubbed), so no headless app is needed.
 */
class PlayerBoostTest {

    private static final float EPS = 1e-4f;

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

    // ---------- damage boost ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: damage multiplier starts at 1 after reset")
    void damageStartsAtOne() {
        assertEquals(1f, p.getDamageBoost(), EPS);
        assertFalse(p.isDamageBoosted());
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: temporary damage boost doubles damage, then wears off")
    void temporaryDamageBoostExpires() {
        p.increaseDamage(5f, 2f);
        assertEquals(2f, p.getDamageBoost(), EPS);
        assertTrue(p.isDamageBoosted());

        p.update(4.9f);
        assertTrue(p.isDamageBoosted());

        p.update(0.2f);
        assertFalse(p.isDamageBoosted());
        assertEquals(1f, p.getDamageBoost(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: permanent damage pickup adds 0.1 to the multiplier")
    void permanentDamageAdds() {
        p.increaseDamagePerm(0.1f);
        assertEquals(1.1f, p.getDamageBoost(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: permanent damage picked up during a boost is kept after the boost ends")
    void permanentDamageSurvivesTemporaryBoost() {
        p.increaseDamage(5f, 2f);
        p.increaseDamagePerm(0.1f);
        p.update(6f);
        assertEquals(1.1f, p.getDamageBoost(), EPS);
    }

    // ---------- speed boost ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: speed boost makes the avatar move 1.5x faster")
    void speedBoostMovesFaster() {
        when(input.isKeyPressed(Input.Keys.D)).thenReturn(true);
        float startX = p.getCenterX();

        p.addSpeedBoost(4f, 1.5f);
        p.update(1f);

        assertEquals(startX + 180f, p.getCenterX(), EPS);
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: speed boost wears off after its timer")
    void speedBoostExpires() {
        p.addSpeedBoost(4f, 1.5f);
        assertTrue(p.isSpeedBoosted());

        p.update(4.1f);

        assertFalse(p.isSpeedBoosted());
        assertEquals(1f, p.getSpeedBoost(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: permanent speed picked up during a boost is kept after the boost ends")
    void permanentSpeedSurvivesTemporaryBoost() {
        p.addSpeedBoost(4f, 1.5f);
        p.addSpeedBoostPerm(0.1f);
        p.update(5f);
        assertEquals(1.1f, p.getSpeedBoost(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: permanent speed pickup adds 0.1 to the multiplier")
    void permanentSpeedAdds() {
        p.addSpeedBoostPerm(0.1f);
        assertEquals(1.1f, p.getSpeedBoost(), EPS);
    }

    // ---------- multi-shot ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: multi-shot is active for its timer, then ends")
    void multiShotExpires() {
        assertFalse(p.isMultiShot());
        p.setMultiShot(3f);
        assertTrue(p.isMultiShot());
        p.update(3.1f);
        assertFalse(p.isMultiShot());
    }

    // ---------- health kit and regen ----------

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: health kit restores health")
    void addHealthRestores() {
        p.hit(5f);
        p.addHealth(2f);
        assertEquals(7f, p.getHealth(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: health kit never takes health above the maximum")
    void addHealthClamped() {
        p.hit(5f);
        p.addHealth(50f);
        assertEquals(p.MAX_HEALTH, p.getHealth(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: regeneration restores health over time")
    void regenRestoresOverTime() {
        p.hit(5f);
        p.addRegen(0.1f);
        p.update(1f);
        assertEquals(5.1f, p.getHealth(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: regeneration stacks")
    void regenStacks() {
        p.addRegen(0.1f);
        p.addRegen(0.1f);
        assertEquals(0.2f, p.regen, EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: regeneration never takes health above the maximum")
    void regenClamped() {
        p.hit(0.05f);
        p.addRegen(0.1f);
        p.update(1f);
        assertEquals(p.MAX_HEALTH, p.getHealth(), EPS);
    }

    // ---------- revive ----------

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @Tag("UR_LOSE")
    @DisplayName("UR_FLOOR_ITEMS: a revive brings the avatar back to full health once")
    void reviveRestoresFullHealth() {
        p.addRevive();
        p.hit(10f);
        assertEquals(p.MAX_HEALTH, p.getHealth(), EPS);
        assertFalse(p.Revieve);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @Tag("UR_LOSE")
    @DisplayName("UR_FLOOR_ITEMS: a revive is used up, so the next fatal hit ends the game")
    void reviveOnlyWorksOnce() {
        p.addRevive();
        p.hit(10f);
        p.update(1f);
        p.hit(10f);
        assertEquals(0f, p.getHealth(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: a non-fatal hit does not use the revive")
    void reviveKeptOnNonFatalHit() {
        p.addRevive();
        p.hit(3f);
        assertTrue(p.Revieve);
        assertEquals(7f, p.getHealth(), EPS);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: a second revive pickup in the same game has no effect")
    void secondReviveIgnored() {
        p.addRevive();
        p.hit(10f);
        p.addRevive();
        assertFalse(p.Revieve);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: reset clears all boosts and the revive")
    void resetClearsBoosts() {
        p.increaseDamagePerm(0.5f);
        p.addSpeedBoostPerm(0.5f);
        p.addRegen(0.3f);
        p.addRevive();
        p.setMultiShot(3f);

        p.reset(50, 50);

        assertEquals(1f, p.getDamageBoost(), EPS);
        assertEquals(1f, p.getSpeedBoost(), EPS);
        assertEquals(0f, p.regen, EPS);
        assertFalse(p.Revieve);
        assertFalse(p.isMultiShot());
    }
}