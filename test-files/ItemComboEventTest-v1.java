package io.github.goose_patrol;

import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for ItemComboEvent, the beneficial event triggered by having the shield and healing active together.
 */
@Tag("UR_EVENTS")
class ItemComboEventTest {

    private ItemComboEvent combo;
    private Player player;
    private Array<SeedProjectile> seeds;

    @BeforeEach
    void setUp() {
        combo = new ItemComboEvent();
        player = mock(Player.class);
        seeds = new Array<>();
    }

    private void activeEffects(boolean shield, boolean healing) {
        when(player.isShielded()).thenReturn(shield);
        when(player.isHealing()).thenReturn(healing);
    }

    // ---------- Trigger ----------

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: shield alone does not trigger the combo")
    void shieldAloneDoesNotTrigger() {
        activeEffects(true, false);
        assertFalse(combo.checkTrigger(player, seeds));
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: healing alone does not trigger the combo")
    void healingAloneDoesNotTrigger() {
        activeEffects(false, true);
        assertFalse(combo.checkTrigger(player, seeds));
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: shield and healing together trigger the combo")
    void bothTrigger() {
        activeEffects(true, true);
        assertTrue(combo.checkTrigger(player, seeds));
    }

    // ---------- Event properties ----------

    @Test
    @Tag("FR_EVENT_BALANCE")
    @DisplayName("FR_EVENT_BALANCE: the combo is a beneficial event")
    void comboIsBeneficial() {
        assertTrue(combo.isBeneficial());
    }

    @Test
    @Tag("FR_HIDDEN_EVENTS")
    @DisplayName("FR_HIDDEN_EVENTS: the combo has nothing to draw, before or after triggering")
    void comboIsNeverVisible() {
        assertFalse(combo.isVisible());
        combo.trigger(player);
        assertFalse(combo.isVisible());
    }

    // ---------- FR_EVENT_COUNTER ----------

    @Test
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: the combo is counted once even if it stays active")
    void comboCountedOnce() {
        GameCounter counter = new GameCounter();
        EventManager events = new EventManager(counter);
        events.add(combo);
        activeEffects(true, true);
        for (int i = 0; i < 10; i++) events.update(0.1f, player, seeds, new Array<>());
        assertEquals(1, counter.getEventsTriggered());
    }
}
