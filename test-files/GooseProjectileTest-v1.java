package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for GooseProjectile, the flying goose spawned by the migration event.
 * Projectiles are 10x10 with hitbox scale 0.5, so one created at (0,0) has its centre at (5,5).
 * The despawn distance is 500 along either axis.
 */
@Tag("UR_EVENTS")
class GooseProjectileTest {

    private Texture normal;
    private Texture flipped;
    private Player player;

    @BeforeEach
    void setUp() {
        normal = mock(Texture.class);
        flipped = mock(Texture.class);
        player = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        player.reset(205, 5);
    }

    private GooseProjectile projectile() {
        return new GooseProjectile(0, 0, 10, 10, player, normal, flipped, 0.5f);
    }

    // ---------- Movement ----------

    @Test
    @DisplayName("A flying goose moves towards where the player was when it spawned")
    void movesTowardsPlayer() {
        GooseProjectile goose = projectile();
        goose.update(0.1f);
        assertEquals(35f, goose.getCenterX(), 1e-3f);
        assertEquals(5f, goose.getCenterY(), 1e-3f);
    }

    @Test
    @DisplayName("A flying goose keeps its direction when the player moves")
    void keepsDirection() {
        GooseProjectile goose = projectile();
        player.reset(5, 205);
        goose.update(0.1f);
        assertEquals(35f, goose.getCenterX(), 1e-3f);
        assertEquals(5f, goose.getCenterY(), 1e-3f);
    }

    @Test
    @Tag("QR_APPEARANCE")
    @DisplayName("A flying goose heading right uses the flipped texture")
    void headingRightUsesFlippedTexture() {
        assertSame(flipped, projectile().texture);
    }

    // ---------- Collision ----------

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: a flying goose that reaches the player hits for 1.1 damage")
    void hitsPlayer() {
        player.reset(10, 5);
        GooseProjectile goose = projectile();
        goose.update(0f);
        assertEquals(player.MAX_HEALTH - 1.1f, player.getHealth(), 1e-4f);
        assertEquals(1, player.getHits());
    }

    @Test
    @DisplayName("A flying goose away from the player does no damage")
    void noHitWhenApart() {
        GooseProjectile goose = projectile();
        goose.update(0f);
        assertEquals(player.MAX_HEALTH, player.getHealth(), 1e-4f);
    }

    // ---------- Despawn ----------

    @Test
    @DisplayName("A flying goose within 500 of the player does not despawn")
    void staysWhenNear() {
        GooseProjectile goose = projectile();
        goose.update(0f);
        assertFalse(goose.shouldDespawn);
    }

    @ParameterizedTest(name = "player centre at ({0}, {1})")
    @CsvSource({
            "505, 5",
            "-495, 5",
            "5, 505",
            "5, -495"
    })
    @DisplayName("A flying goose 500 or more from the player despawns in every direction")
    void despawnsInEveryDirection(float playerX, float playerY) {
        GooseProjectile goose = projectile();
        player.reset(playerX, playerY);
        goose.update(0f);
        assertTrue(goose.shouldDespawn);
    }

    @Test
    @DisplayName("despawn() marks the flying goose for removal")
    void despawnMarks() {
        GooseProjectile goose = projectile();
        goose.despawn();
        assertTrue(goose.shouldDespawn);
    }
}
