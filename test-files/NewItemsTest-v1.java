package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.*;

/**
 * Tests for the three inventory items added in assessment 2:
 * PremiumSeedsItem (key 2), MultiShotItem (key 4) and SpeedBoostItem (key 5).
 * The player is a Mockito mock, so each test only checks what the item asks the player to do.
 */
@Tag("UR_INVENTORY")
class NewItemsTest {

    private Player player;
    private Texture texture;

    @BeforeEach
    void setUp() {
        player = mock(Player.class);
        texture = mock(Texture.class);
    }

    // ---------- PremiumSeedsItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: PremiumSeedsItem doubles seed damage for 5 seconds")
    void premiumSeedsDoublesDamage() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            PremiumSeedsItem item = new PremiumSeedsItem(texture, 0, 0, 10, 10, 9f, player);
            item.update(0.1f, true);

            verify(player).increaseDamage(5f, 2f);
        }
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using PremiumSeedsItem increments the triggered counter once")
    void premiumSeedsIncrementsCounter() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            PremiumSeedsItem item = new PremiumSeedsItem(texture, 0, 0, 10, 10, 9f, player);
            item.update(0.1f, true);

            gs.verify(GameScreen::incrementTriggered, times(1));
        }
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: PremiumSeedsItem respects its cooldown")
    void premiumSeedsRespectsCooldown() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            PremiumSeedsItem item = new PremiumSeedsItem(texture, 0, 0, 10, 10, 9f, player);
            item.update(0.1f, true);
            item.update(5f, true);
            item.update(4f, false);
            item.update(0.1f, true);

            verify(player, times(2)).increaseDamage(5f, 2f);
        }
    }

    // ---------- MultiShotItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: MultiShotItem turns on multi-shot for 3 seconds")
    void multiShotEnablesMultiShot() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            MultiShotItem item = new MultiShotItem(texture, 0, 0, 10, 10, 15f, player);
            item.update(0.1f, true);

            verify(player).setMultiShot(3f);
        }
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using MultiShotItem increments the triggered counter once")
    void multiShotIncrementsCounter() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            MultiShotItem item = new MultiShotItem(texture, 0, 0, 10, 10, 15f, player);
            item.update(0.1f, true);

            gs.verify(GameScreen::incrementTriggered, times(1));
        }
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: MultiShotItem does nothing when not activated")
    void multiShotNotActivated() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            MultiShotItem item = new MultiShotItem(texture, 0, 0, 10, 10, 15f, player);
            item.update(0.1f, false);

            verify(player, never()).setMultiShot(anyFloat());
        }
    }

    // ---------- SpeedBoostItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: SpeedBoostItem gives a x1.5 speed boost for 4 seconds")
    void speedBoostAppliesBoost() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            SpeedBoostItem item = new SpeedBoostItem(texture, 0, 0, 10, 10, 15f, player);
            item.update(0.1f, true);

            verify(player).addSpeedBoost(4f, 1.5f);
        }
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using SpeedBoostItem increments the triggered counter once")
    void speedBoostIncrementsCounter() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            SpeedBoostItem item = new SpeedBoostItem(texture, 0, 0, 10, 10, 15f, player);
            item.update(0.1f, true);

            gs.verify(GameScreen::incrementTriggered, times(1));
        }
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: SpeedBoostItem respects its cooldown")
    void speedBoostRespectsCooldown() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            SpeedBoostItem item = new SpeedBoostItem(texture, 0, 0, 10, 10, 15f, player);
            item.update(0.1f, true);
            item.update(0.1f, true);

            verify(player, times(1)).addSpeedBoost(4f, 1.5f);
        }
    }
}