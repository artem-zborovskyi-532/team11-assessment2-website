package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

import static org.mockito.Mockito.*;

class ItemEffectsTest {

    private Player player;
    private Texture texture;

    @BeforeEach
    void setUp() {
        player = mock(Player.class);
        texture = mock(Texture.class);
    }

    // ---------- HealItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: HealItem sets the player's healing potency and timer")
    void healItemAppliesHealing() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            HealItem heal = new HealItem(texture, 0, 0, 10, 10, 5f, player);
            heal.update(0.1f, true);

            verify(player).setHealingPotency(0.6f);
            verify(player).setHealingTimer(3f);
        }
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using HealItem increments the triggered counter once")
    void healItemIncrementsCounter() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            HealItem heal = new HealItem(texture, 0, 0, 10, 10, 5f, player);
            heal.update(0.1f, true);

            gs.verify(GameScreen::incrementTriggered, times(1));
        }
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: HealItem does not count when not used or on cooldown")
    void healItemDoesNotCountWhenNotUsed() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            HealItem heal = new HealItem(texture, 0, 0, 10, 10, 5f, player);
            heal.update(0.1f, false);      // not activated
            heal.update(0.1f, true);       // used
            heal.update(0.1f, true);       // cooldown, ignored

            gs.verify(GameScreen::incrementTriggered, times(1));
        }
    }

    // ---------- ShieldItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: ShieldItem gives the player a 3 second shield")
    void shieldItemAppliesShield() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            ShieldItem shield = new ShieldItem(texture, 0, 0, 10, 10, 5f, player);
            shield.update(0.1f, true);

            verify(player).setShield(3f);
        }
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using ShieldItem increments the triggered counter once")
    void shieldItemIncrementsCounter() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            ShieldItem shield = new ShieldItem(texture, 0, 0, 10, 10, 5f, player);
            shield.update(0.1f, true);

            gs.verify(GameScreen::incrementTriggered, times(1));
        }
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: ShieldItem respects its cooldown")
    void shieldItemRespectsCooldown() {
        try (MockedStatic<GameScreen> gs = mockStatic(GameScreen.class)) {
            ShieldItem shield = new ShieldItem(texture, 0, 0, 10, 10, 5f, player);
            shield.update(0.1f, true);
            shield.update(0.1f, true);

            verify(player, times(1)).setShield(3f);
        }
    }
}