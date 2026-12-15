package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

class SeedProjectileTest {

    private Texture texture;

    @BeforeEach
    void setUp() {
        texture = mock(Texture.class);
        when(texture.getWidth()).thenReturn(32);
        when(texture.getHeight()).thenReturn(16);
    }

    private SeedProjectile seed(Vector2 dir) {
        return new SeedProjectile(0, 0, 10, 10, texture, 0.5f, dir);
    }

    @Test
    @DisplayName("Seed travels at 300 units per second along its direction")
    void movesAtSeedSpeed() {
        SeedProjectile s = seed(new Vector2(1, 0));
        s.update(1f);
        assertEquals(305f, s.getCenterX(), 1e-3f);
        assertEquals(5f, s.getCenterY(), 1e-3f);
    }

    @Test
    @DisplayName("Direction is normalised, so a long vector is not faster")
    void directionIsNormalised() {
        SeedProjectile s = seed(new Vector2(3, 4));
        s.update(1f);
        assertEquals(5f + 180f, s.getCenterX(), 1e-2f);
        assertEquals(5f + 240f, s.getCenterY(), 1e-2f);
    }

    @Test
    @DisplayName("A zero direction defaults to straight up")
    void zeroDirectionGoesUp() {
        SeedProjectile s = seed(new Vector2(0, 0));
        s.update(1f);
        assertEquals(5f, s.getCenterX(), 1e-3f);
        assertEquals(305f, s.getCenterY(), 1e-3f);
    }

    @Test
    @DisplayName("Constructor changes a zero direction vector passed in (documents side effect)")
    void zeroDirectionIsMutated() {
        Vector2 dir = new Vector2(0, 0);
        seed(dir);
        assertEquals(0f, dir.x);
        assertEquals(1f, dir.y);
    }

    @Test
    @DisplayName("Distance moved scales with delta")
    void movementScalesWithDelta() {
        SeedProjectile s = seed(new Vector2(1, 0));
        s.update(0.5f);
        assertEquals(155f, s.getCenterX(), 1e-3f);
    }

    @Test
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE (partial): with delta 0 the seed does not move")
    void zeroDeltaFreezesSeed() {
        SeedProjectile s = seed(new Vector2(1, 1));
        s.update(0f);
        assertEquals(5f, s.getCenterX(), 1e-3f);
        assertEquals(5f, s.getCenterY(), 1e-3f);
    }

    @Test
    @DisplayName("A seed that travels into another entity overlaps it")
    void seedCanHitTarget() {
        SeedProjectile s = seed(new Vector2(1, 0));
        Player target = new Player(100, 0, 10, 10, texture, 0.5f);
        assertFalse(s.overlaps(target));
        s.update(0.32f);
        assertTrue(s.overlaps(target));
    }

    @Test
    @DisplayName("Seed carries 2 calories")
    void caloriesValue() {
        assertEquals(2f, seed(new Vector2(1, 0)).getCalories());
    }

    @Test
    @DisplayName("Draw uses the rotated draw call, with 0 degrees for a seed moving right")
    void drawRotationRight() {
        Batch batch = mock(Batch.class);
        seed(new Vector2(1, 0)).draw(batch);
        verify(batch).draw(texture, 0f, 0f, 5f, 5f, 10f, 10f, 1f, 1f, 0f,
                0, 0, 32, 16, false, false);
    }

    @Test
    @DisplayName("Draw rotates the seed to 90 degrees when it moves up")
    void drawRotationUp() {
        Batch batch = mock(Batch.class);
        seed(new Vector2(0, 1)).draw(batch);
        verify(batch).draw(eq(texture), anyFloat(), anyFloat(), anyFloat(), anyFloat(),
                anyFloat(), anyFloat(), anyFloat(), anyFloat(),
                floatThat(r -> Math.abs(r - 90f) < 1e-3f),
                anyInt(), anyInt(), anyInt(), anyInt(), anyBoolean(), anyBoolean());
    }

    @Test
    @DisplayName("Draw with no texture does nothing")
    void drawWithoutTexture() {
        SeedProjectile s = new SeedProjectile(0, 0, 10, 10, null, 0.5f, new Vector2(1, 0));
        Batch batch = mock(Batch.class);
        s.draw(batch);
        verifyNoInteractions(batch);
    }
}