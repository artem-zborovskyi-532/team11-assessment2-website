package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Geese are 10x10 with hitbox scale 0.5 (radius 5). A goose at (0,0) has its
 * centre at (5,5). The player starts with its centre at (505,5), far away.
 */
class GooseTest {

    private Texture normal;
    private Texture flipped;
    private Player player;

    @BeforeEach
    void setUp() {
        normal = mock(Texture.class);
        flipped = mock(Texture.class);
        player = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        player.reset(505, 5);
        GameScreen.geese.clear();
    }

    @AfterEach
    void tearDown() {
        GameScreen.geese.clear();
    }

    private Goose goose(float x, float y) {
        return new Goose(x, y, 10f, 10f, normal, flipped, player, 0.5f, 10);
    }

    private SeedProjectile seed() {
        return new SeedProjectile(0, 0, 10, 10, mock(Texture.class), 0.5f, new Vector2(1, 0));
    }

    // ---------- FR_GEESE_APPROACH ----------

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: a goose moves toward the player at 110 units per second")
    void approachesPlayerAtSpeed() {
        Goose g = goose(0, 0);
        g.update(1f);
        assertEquals(115f, g.getCenterX(), 1e-3f);
        assertEquals(5f, g.getCenterY(), 1e-3f);
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: distance moved scales with delta")
    void approachScalesWithDelta() {
        Goose g = goose(0, 0);
        g.update(0.5f);
        assertEquals(60f, g.getCenterX(), 1e-3f);
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: a goose heads straight at the player diagonally, at the same speed")
    void diagonalApproach() {
        player.reset(305, 405);
        Goose g = goose(0, 0);
        g.update(1f);
        assertEquals(71f, g.getCenterX(), 1e-2f);
        assertEquals(93f, g.getCenterY(), 1e-2f);
    }

    @Test
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: setSpeed changes the approach speed")
    void setSpeedChangesApproachSpeed() {
        Goose g = goose(0, 0);
        g.setSpeed(200f);
        g.update(1f);
        assertEquals(205f, g.getCenterX(), 1e-3f);
    }

    @Test
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE (partial): with delta 0 a goose does not move")
    void zeroDeltaFreezesGoose() {
        Goose g = goose(0, 0);
        g.update(0f);
        assertEquals(5f, g.getCenterX(), 1e-3f);
        assertEquals(5f, g.getCenterY(), 1e-3f);
    }

    @Test
    @DisplayName("Goose texture faces its direction of travel")
    void textureFacesDirectionOfTravel() {
        Goose movingRight = goose(0, 0);
        movingRight.update(0f);
        Batch b1 = mock(Batch.class);
        movingRight.draw(b1);
        verify(b1).draw(flipped, 0f, 0f, 10f, 10f);

        Goose movingLeft = goose(1000, 0);
        movingLeft.update(0f);
        Batch b2 = mock(Batch.class);
        movingLeft.draw(b2);
        verify(b2).draw(normal, 1000f, 0f, 10f, 10f);
    }

    // ---------- UR_LOSE / FR_COLLISION_COUNT ----------

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: a goose touching the player counts one collision and does 1.1 damage")
    void collisionHitsPlayer() {
        player.reset(8, 5);
        goose(0, 0).update(0f);
        assertEquals(1, player.getHits());
        assertEquals(8.9f, player.getHealth(), 1e-4f);
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("UR_LOSE: a shielded player is not hit by a goose")
    void shieldedPlayerNotHit() {
        player.reset(8, 5);
        player.setShield(3f);
        goose(0, 0).update(0f);
        assertEquals(0, player.getHits());
        assertEquals(player.MAX_HEALTH, player.getHealth());
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: continuous contact is counted once while the player's hit cooldown runs")
    void collisionRespectsPlayerHitCooldown() {
        player.reset(8, 5);
        Goose g = goose(0, 0);
        g.update(0f);
        g.update(0f);
        assertEquals(1, player.getHits());
    }

    @Test
    @Tag("UR_LOSE")
    @DisplayName("UR_LOSE: setDamage changes how much a collision hurts")
    void setDamageChangesDamage() {
        player.reset(8, 5);
        Goose g = goose(0, 0);
        g.setDamage(2f);
        g.update(0f);
        assertEquals(8f, player.getHealth(), 1e-4f);
    }

    @Test
    @DisplayName("After hitting the player the goose is pushed away; the player does not move")
    void collisionPushesGooseAwayFromPlayer() {
        player.reset(8, 5);
        Goose g = goose(0, 0);
        g.update(0f);
        assertEquals(-1f, g.getCenterX(), 1e-3f);
        assertEquals(8f, player.getCenterX(), 1e-3f);
    }

    @Test
    @DisplayName("Overlapping geese are pushed apart (the other goose moves half the overlap)")
    void overlappingGeeseAreSeparated() {
        Goose a = goose(0, 0);
        Goose b = goose(4, 0);
        GameScreen.geese.add(a);
        GameScreen.geese.add(b);
        a.update(0f);
        assertEquals(12f, b.getCenterX(), 1e-3f);
        assertEquals(5f, a.getCenterX(), 1e-3f);
    }

    // ---------- Seeds and fullness ----------

    @Test
    @DisplayName("A seed hit adds its calories to the goose's fullness")
    void seedFeedsGoose() {
        Goose g = goose(0, 0);
        g.hit(seed());
        assertEquals(2f, g.getFullness(), 1e-6f);
    }

    @Test
    @DisplayName("A second seed hit during the 0.6 s cooldown is ignored")
    void seedHitDuringCooldownIgnored() {
        Goose g = goose(0, 0);
        g.hit(seed());
        g.hit(seed());
        assertEquals(2f, g.getFullness(), 1e-6f);
    }

    @Test
    @DisplayName("A seed hit counts again after the cooldown has elapsed")
    void seedHitCountsAfterCooldown() {
        Goose g = goose(0, 0);
        g.hit(seed());
        g.update(0.7f);
        g.hit(seed());
        assertEquals(4f, g.getFullness(), 1e-6f);
    }

    @Test
    @DisplayName("runawaySequence marks the goose full and sets fullness to the maximum")
    void runawaySequenceMakesGooseFull() {
        Goose g = goose(0, 0);
        g.runawaySequence();
        assertTrue(g.Full);
        assertEquals(7f, g.getFullness(), 1e-6f);
    }

    @Test
    @DisplayName("A full goose runs away from the player at 50 units per second")
    void fullGooseRunsAwayAtRunawaySpeed() {
        player.reset(105, 5);
        Goose g = goose(0, 0);
        g.runawaySequence();
        g.update(1f);
        assertEquals(-45f, g.getCenterX(), 1e-3f);
        assertFalse(g.shouldDespawn);
    }

    @Test
    @DisplayName("A full goose far to the LEFT of the player despawns")
    void fullGooseDespawnsWhenFarLeft() {
        Goose g = goose(0, 0);
        g.runawaySequence();
        g.update(0f);
        assertTrue(g.shouldDespawn);
    }

    @Test
    @DisplayName("A full goose far to the RIGHT of the player despawns")
    void fullGooseDespawnsWhenFarRight() {
        Goose g = goose(1000, 0);
        g.runawaySequence();
        g.update(0f);
        assertTrue(g.shouldDespawn);
    }

    @Test
    @DisplayName("A goose that is not full never despawns")
    void notFullGooseNeverDespawns() {
        Goose g = goose(0, 0);
        g.update(0f);
        assertFalse(g.shouldDespawn);
    }

    // ---------- Drawing ----------

    @Test
    @DisplayName("A goose that was just fed flashes red (tint only; see manual tests for QR_COLOUR)")
    void drawFlashesWhenHit() {
        Goose g = goose(0, 0);
        g.hit(seed());
        Batch batch = mock(Batch.class);
        g.draw(batch);
        verify(batch).setColor(1f, 0.6f, 0.6f, 1f);
    }

    @Test
    @DisplayName("Draw resets the batch colour to white afterwards")
    void drawResetsColour() {
        Batch batch = mock(Batch.class);
        goose(0, 0).draw(batch);
        verify(batch).setColor(Color.WHITE);
    }

    @Test
    @DisplayName("Fullness bar fill is proportional to fullness (half full = half width)")
    void fullnessBarShowsRatio() {
        Goose g = goose(0, 0);
        g.increaseFullness(3.5f);
        ShapeRenderer sr = mock(ShapeRenderer.class);
        g.drawGooseFullnessBar(sr);
        verify(sr).rect(0f, -5f, 25f, 4f);
        verify(sr).rect(1f, -4f, 11.5f, 2f);
    }

    @Test
    @DisplayName("Drawing the fullness bar clamps fullness to the maximum (documents side effect in draw code)")
    void fullnessBarClampsFullness() {
        Goose g = goose(0, 0);
        g.increaseFullness(20f);
        g.drawGooseFullnessBar(mock(ShapeRenderer.class));
        assertEquals(7f, g.getFullness(), 1e-6f);
    }

    @Test
    @DisplayName("Changing the maximum fullness of one goose does not affect other geese")
    void maxFullnessIsPerGoose() {
        Goose a = goose(0, 0);
        Goose b = goose(50, 0);
        a.setMaxFullness(10f);
        Goose c = goose(100, 0);
        assertEquals(10f, a.getMaxFullness());
        assertEquals(7f, b.getMaxFullness());
        assertEquals(7f, c.getMaxFullness());
    }
}