package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

/**
 * Tests for the three inventory items added in assessment 2:
 * PremiumSeedsItem (key 2), MultiShotItem (key 4) and SpeedBoostItem (key 5).
 * The player and the counter are Mockito mocks, so each test only checks what the item asks them to do.
 */
@Tag("UR_INVENTORY")
class NewItemsTest {

    private Player player;
    private Texture texture;
    private GameCounter counter;

    @BeforeEach
    void setUp() {
        player = mock(Player.class);
        texture = mock(Texture.class);
        counter = mock(GameCounter.class);
    }

    // ---------- PremiumSeedsItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: PremiumSeedsItem doubles seed damage for 5 seconds")
    void premiumSeedsDoublesDamage() {
        PremiumSeedsItem item = new PremiumSeedsItem(texture, 0, 0, 10, 10, 9f, player, counter);
        item.update(0.1f, true);

        verify(player).increaseDamage(5f, 2f);
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using PremiumSeedsItem increments the items used counter once")
    void premiumSeedsIncrementsCounter() {
        PremiumSeedsItem item = new PremiumSeedsItem(texture, 0, 0, 10, 10, 9f, player, counter);
        item.update(0.1f, true);

        verify(counter, times(1)).itemUsed();
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: PremiumSeedsItem respects its cooldown")
    void premiumSeedsRespectsCooldown() {
        PremiumSeedsItem item = new PremiumSeedsItem(texture, 0, 0, 10, 10, 9f, player, counter);
        item.update(0.1f, true);
        item.update(5f, true);
        item.update(4f, false);
        item.update(0.1f, true);

        verify(player, times(2)).increaseDamage(5f, 2f);
    }

    // ---------- MultiShotItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: MultiShotItem turns on multi-shot for 3 seconds")
    void multiShotEnablesMultiShot() {
        MultiShotItem item = new MultiShotItem(texture, 0, 0, 10, 10, 15f, player, counter);
        item.update(0.1f, true);

        verify(player).setMultiShot(3f);
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using MultiShotItem increments the items used counter once")
    void multiShotIncrementsCounter() {
        MultiShotItem item = new MultiShotItem(texture, 0, 0, 10, 10, 15f, player, counter);
        item.update(0.1f, true);

        verify(counter, times(1)).itemUsed();
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: MultiShotItem does nothing when not activated")
    void multiShotNotActivated() {
        MultiShotItem item = new MultiShotItem(texture, 0, 0, 10, 10, 15f, player, counter);
        item.update(0.1f, false);

        verify(player, never()).setMultiShot(anyFloat());
        verify(counter, never()).itemUsed();
    }

    // ---------- SpeedBoostItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: SpeedBoostItem gives a x1.5 speed boost for 4 seconds")
    void speedBoostAppliesBoost() {
        SpeedBoostItem item = new SpeedBoostItem(texture, 0, 0, 10, 10, 15f, player, counter);
        item.update(0.1f, true);

        verify(player).addSpeedBoost(4f, 1.5f);
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using SpeedBoostItem increments the items used counter once")
    void speedBoostIncrementsCounter() {
        SpeedBoostItem item = new SpeedBoostItem(texture, 0, 0, 10, 10, 15f, player, counter);
        item.update(0.1f, true);

        verify(counter, times(1)).itemUsed();
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: SpeedBoostItem respects its cooldown")
    void speedBoostRespectsCooldown() {
        SpeedBoostItem item = new SpeedBoostItem(texture, 0, 0, 10, 10, 15f, player, counter);
        item.update(0.1f, true);
        item.update(0.1f, true);

        verify(player, times(1)).addSpeedBoost(4f, 1.5f);
    }
}
