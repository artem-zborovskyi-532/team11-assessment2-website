package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class EntityTest {

    private static class TestEntity extends Entity {
        TestEntity(float x, float y, float w, float h, Texture t, float scale) {
            super(x, y, w, h, t, scale);
        }
        @Override
        void update(float delta) { }
    }

    private Texture texture;
    private TestEntity e;

    @BeforeEach
    void setUp() {
        texture = mock(Texture.class);
        e = new TestEntity(0, 0, 20, 10, texture, 0.5f); // centre (10,5), radius 10
    }

    @Test
    @Tag("UR_MOVEMENT")
    @DisplayName("UR_MOVEMENT (supporting): bottom-left and centre positions are consistent")
    void positionGetters() {
        assertEquals(10f, e.getCenterX());
        assertEquals(5f, e.getCenterY());
        assertEquals(0f, e.getX());
        assertEquals(0f, e.getY());
        assertEquals(20f, e.getWidth());
        assertEquals(10f, e.getHeight());
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT (supporting): hitbox radius is width x scale")
    void hitboxRadius() {
        assertEquals(10f, e.hitbox.radius);
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: overlapping entities are detected")
    void overlappingEntitiesDetected() {
        TestEntity a = new TestEntity(0, 0, 10, 10, texture, 0.5f); // centre (5,5) r5
        TestEntity b = new TestEntity(8, 0, 10, 10, texture, 0.5f); // centre (13,5) r5
        assertTrue(a.overlaps(b));
        assertTrue(b.overlaps(a));
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: distant entities do not overlap")
    void distantEntitiesDoNotOverlap() {
        TestEntity a = new TestEntity(0, 0, 10, 10, texture, 0.5f);
        TestEntity b = new TestEntity(50, 50, 10, 10, texture, 0.5f);
        assertFalse(a.overlaps(b));
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: entities exactly touching do not count as overlapping")
    void touchingEntitiesDoNotOverlap() {
        TestEntity a = new TestEntity(0, 0, 10, 10, texture, 0.5f); // centre (5,5) r5
        TestEntity b = new TestEntity(10, 0, 10, 10, texture, 0.5f); // centre (15,5) r5
        assertFalse(a.overlaps(b));
    }

    @Test
    @Tag("FR_TOP_DOWN_VIEW")
    @DisplayName("Draw renders the texture at the entity's bottom-left with its size")
    void drawUsesTexture() {
        Batch batch = mock(Batch.class);
        e.draw(batch);
        verify(batch).draw(texture, 0f, 0f, 20f, 10f);
    }

    @Test
    @DisplayName("Draw with no texture does nothing")
    void drawWithoutTextureDoesNothing() {
        TestEntity noTex = new TestEntity(0, 0, 20, 10, null, 0.5f);
        Batch batch = mock(Batch.class);
        noTex.draw(batch);
        verifyNoInteractions(batch);
    }

    @Test
    @DisplayName("setTexture changes the texture that is drawn")
    void setTextureChangesDrawnTexture() {
        Texture other = mock(Texture.class);
        e.setTexture(other);
        Batch batch = mock(Batch.class);
        e.draw(batch);
        verify(batch).draw(other, 0f, 0f, 20f, 10f);
    }

    @Test
    @DisplayName("Debug hitbox is drawn as a purple circle at the centre")
    void drawHitbox() {
        ShapeRenderer sr = mock(ShapeRenderer.class);
        e.drawHitbox(sr);
        verify(sr).setColor(Color.PURPLE);
        verify(sr).circle(10f, 5f, 10f, 60);
    }
}