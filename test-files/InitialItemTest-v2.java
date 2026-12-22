package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class InitialItemTest {

    /** Concrete InitialItem that just counts how often use() is called. */
    private static class CountingItem extends InitialItem {
        int uses = 0;
        CountingItem(Texture t, float cooldown, Player p, GameCounter c) {
            super(t, 0, 0, 10, 10, cooldown, p, c);
        }
        @Override
        public void use() { uses++; }
        @Override
        public String getName() { return "Counting"; }
    }

    private CountingItem item;
    private GameCounter counter;

    @BeforeEach
    void setUp() {
        counter = mock(GameCounter.class);
        item = new CountingItem(mock(Texture.class), 5f, mock(Player.class), counter);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: activating a ready item uses it once")
    void activatedReadyItemIsUsed() {
        item.update(0.1f, true);
        assertEquals(1, item.uses);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: item is not used when not activated")
    void notActivatedItemIsNotUsed() {
        item.update(0.1f, false);
        assertEquals(0, item.uses);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: using an item starts its cooldown")
    void useStartsCooldown() {
        item.update(1f, true);
        // cooldown set to 5, then reduced by delta in the same frame
        assertEquals(4f, item.cooldownLeft, 1e-6f);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: item cannot be reused during cooldown")
    void cannotReuseDuringCooldown() {
        item.update(1f, true);
        item.update(1f, true);
        item.update(1f, true);
        assertEquals(1, item.uses);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: item can be reused once cooldown has elapsed")
    void reusableAfterCooldown() {
        item.update(1f, true);
        item.update(2f, false);
        item.update(3f, false);
        item.update(0.1f, true);
        assertEquals(2, item.uses);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: cooldown decreases by delta each update")
    void cooldownDecreasesByDelta() {
        item.update(1f, true);
        item.update(1.5f, false);
        assertEquals(2.5f, item.cooldownLeft, 1e-6f);
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: zero-cooldown item can be used every update")
    void zeroCooldownUsableEveryFrame() {
        CountingItem fast = new CountingItem(mock(Texture.class), 0f, mock(Player.class), mock(GameCounter.class));
        fast.update(0.1f, true);
        fast.update(0.1f, true);
        assertEquals(2, fast.uses);
    }

    @Test
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: with delta 0 (paused) cooldown does not change")
    void pausedCooldownIsFrozen() {
        item.update(1f, true);
        item.update(0f, false);
        item.update(0f, false);
        assertEquals(4f, item.cooldownLeft, 1e-6f);
    }

    @Test
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: with delta 0 a ready item can still be triggered (documents behaviour)")
    void pausedStillAllowsUseIfUpdateCalled() {
        item.update(0f, true);
        assertEquals(1, item.uses);
    }

    // ---------- FR_ITEM_COUNTER ----------

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: every item counts itself once when used")
    void usedItemIsCounted() {
        item.update(0.1f, true);
        verify(counter, times(1)).itemUsed();
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: an item that is not activated is not counted")
    void unusedItemIsNotCounted() {
        item.update(0.1f, false);
        verify(counter, never()).itemUsed();
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: presses during the cooldown are not counted")
    void cooldownPressesAreNotCounted() {
        item.update(1f, true);
        item.update(1f, true);
        item.update(1f, true);
        verify(counter, times(1)).itemUsed();
    }
}