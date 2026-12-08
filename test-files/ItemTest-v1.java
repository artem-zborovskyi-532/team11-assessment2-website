package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ItemTest {

    /** Minimal concrete Item, because Item is abstract. */
    private static class TestItem extends Item {
        TestItem(Texture t, float x, float y, float w, float h, float cooldown, Player p) {
            super(t, x, y, w, h, cooldown, p);
        }
        @Override
        public void update(float delta, boolean activated) { }
    }

    private Texture texture;
    private Player player;
    private TestItem item;

    @BeforeEach
    void setUp() {
        texture = mock(Texture.class);
        player = mock(Player.class);
        item = new TestItem(texture, 10f, 20f, 30f, 40f, 5f, player);
    }

    // ---------- UR_ITEMS ----------

    @Test
    @Tag("UR_ITEMS")
    @DisplayName("UR_ITEMS: item is placed at the given position")
    void positionIsSetFromConstructor() {
        assertEquals(10f, item.getX());
        assertEquals(20f, item.getY());
    }

    @Test
    @Tag("UR_ITEMS")
    @DisplayName("UR_ITEMS: item reports the size it was given")
    void sizeIsSetFromConstructor() {
        assertEquals(30f, item.getWidth());
        assertEquals(40f, item.getHeight());
    }

    @Test
    @Tag("UR_ITEMS")
    @DisplayName("UR_ITEMS: hitbox matches position and size")
    void hitboxMatchesPositionAndSize() {
        assertEquals(10f, item.rect.x);
        assertEquals(20f, item.rect.y);
        assertEquals(30f, item.rect.width);
        assertEquals(40f, item.rect.height);
    }

    @Test
    @Tag("UR_ITEMS")
    @DisplayName("UR_ITEMS: negative coordinates are accepted unchanged")
    void negativePositionIsPreserved() {
        TestItem offScreen = new TestItem(texture, -5f, -15f, 30f, 40f, 5f, player);
        assertEquals(-5f, offScreen.getX());
        assertEquals(-15f, offScreen.getY());
    }

    @Test
    @Tag("UR_ITEMS")
    @DisplayName("UR_ITEMS: draw follows the hitbox if it moves (documents getWidth/rect behaviour)")
    void drawAndGettersFollowRectangle() {
        item.rect.x = 100f;
        Batch batch = mock(Batch.class);
        item.draw(batch);
        assertEquals(100f, item.getX());
        verify(batch).draw(texture, 100f, 20f, 30f, 40f);
    }

    // ---------- FR_ITEM_USE ----------

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: cooldown length is stored and item starts ready (0 left)")
    void cooldownStartsAtZero() {
        assertEquals(5f, item.COOLDOWN);
        assertEquals(0f, item.cooldownLeft);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: zero cooldown is accepted")
    void zeroCooldownAccepted() {
        TestItem noCooldown = new TestItem(texture, 0, 0, 10, 10, 0f, player);
        assertEquals(0f, noCooldown.COOLDOWN);
        assertEquals(0f, noCooldown.cooldownLeft);
    }

    // ---------- FR_PAUSE_FREEZE ----------

    @Test
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: drawing repeatedly does not change item state")
    void drawDoesNotChangeState() {
        Batch batch = mock(Batch.class);
        for (int i = 0; i < 10; i++) item.draw(batch);

        assertEquals(10f, item.getX());
        assertEquals(20f, item.getY());
        assertEquals(30f, item.getWidth());
        assertEquals(40f, item.getHeight());
        assertEquals(0f, item.cooldownLeft);
    }

    // ---------- QR_COLOUR ----------

    @Test
    @Tag("QR_COLOUR")
    @DisplayName("QR_COLOUR: draw renders the item's own texture (icon) with no colour tint")
    void drawUsesTextureWithoutTint() {
        Batch batch = mock(Batch.class);
        item.draw(batch);
        verify(batch).draw(texture, 10f, 20f, 30f, 40f);
        verifyNoMoreInteractions(batch);   // no setColor() etc.
    }
}