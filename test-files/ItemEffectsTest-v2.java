package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.mockito.Mockito.*;

class ItemEffectsTest {

    private Player player;
    private Texture texture;
    private GameCounter counter;

    @BeforeEach
    void setUp() {
        player = mock(Player.class);
        texture = mock(Texture.class);
        counter = mock(GameCounter.class);
    }

    // ---------- HealItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: HealItem sets the player's healing potency and timer")
    void healItemAppliesHealing() {
        HealItem heal = new HealItem(texture, 0, 0, 10, 10, 5f, player, counter);
        heal.update(0.1f, true);

        verify(player).setHealingPotency(0.6f);
        verify(player).setHealingTimer(3f);
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using HealItem increments the items used counter once")
    void healItemIncrementsCounter() {
        HealItem heal = new HealItem(texture, 0, 0, 10, 10, 5f, player, counter);
        heal.update(0.1f, true);

        verify(counter, times(1)).itemUsed();
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: HealItem does not count when not used or on cooldown")
    void healItemDoesNotCountWhenNotUsed() {
        HealItem heal = new HealItem(texture, 0, 0, 10, 10, 5f, player, counter);
        heal.update(0.1f, false);
        heal.update(0.1f, true);
        heal.update(0.1f, true);

        verify(counter, times(1)).itemUsed();
    }

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: using an item never counts as an event")
    void healItemDoesNotCountAsEvent() {
        HealItem heal = new HealItem(texture, 0, 0, 10, 10, 5f, player, counter);
        heal.update(0.1f, true);

        verify(counter, never()).eventTriggered();
    }

    // ---------- ShieldItem ----------

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: ShieldItem gives the player a 3 second shield")
    void shieldItemAppliesShield() {
        ShieldItem shield = new ShieldItem(texture, 0, 0, 10, 10, 5f, player, counter);
        shield.update(0.1f, true);

        verify(player).setShield(3f);
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: using ShieldItem increments the items used counter once")
    void shieldItemIncrementsCounter() {
        ShieldItem shield = new ShieldItem(texture, 0, 0, 10, 10, 5f, player, counter);
        shield.update(0.1f, true);

        verify(counter, times(1)).itemUsed();
    }

    @Test
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: ShieldItem respects its cooldown")
    void shieldItemRespectsCooldown() {
        ShieldItem shield = new ShieldItem(texture, 0, 0, 10, 10, 5f, player, counter);
        shield.update(0.1f, true);
        shield.update(0.1f, true);

        verify(player, times(1)).setShield(3f);
    }
}
