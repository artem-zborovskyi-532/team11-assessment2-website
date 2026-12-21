package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.invocation.Invocation;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for the text shown by StatsPanel. Drawing the panel needs a GL context and is checked by a manual test.
 */
class StatsPanelTest {

    private Player player;
    private StatsPanel panel;

    @BeforeEach
    void setUp() {
        player = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        player.reset(50, 50);
        panel = new StatsPanel(null);
    }

    // ---------- Stats ----------

    @Test
    @Tag("QR_APPEARANCE")
    @DisplayName("QR_APPEARANCE: panel lists health, damage, speed, regen and revive for a new player")
    void listsBaseStats() {
        String text = StatsPanel.describe(player);
        assertTrue(text.contains("Health: 10.0 / 10"), text);
        assertTrue(text.contains("Damage: x1.00"), text);
        assertTrue(text.contains("Speed: x1.00"), text);
        assertTrue(text.contains("Regen: 0.0/s"), text);
        assertTrue(text.contains("Revive: None"), text);
    }

    @Test
    @Tag("QR_APPEARANCE")
    @DisplayName("QR_APPEARANCE: health shown follows damage taken")
    void healthFollowsDamage() {
        player.hit(2.5f);
        assertTrue(StatsPanel.describe(player).contains("Health: 7.5 / 10"));
    }

    @Test
    @Tag("QR_COLOUR")
    @DisplayName("QR_COLOUR: no timed effect is listed when none is active")
    void noEffectsWhenInactive() {
        String text = StatsPanel.describe(player);
        assertFalse(text.contains("Shield"), text);
        assertFalse(text.contains("Healing"), text);
        assertFalse(text.contains("boost"), text);
        assertFalse(text.contains("Multi-shot"), text);
    }

    @Test
    @Tag("QR_COLOUR")
    @DisplayName("QR_COLOUR: an active shield is shown as text with its time left")
    void shieldShownAsText() {
        player.setShield(3f);
        assertTrue(StatsPanel.describe(player).contains("Shield: 3.0s"));
    }

    @Test
    @Tag("QR_COLOUR")
    @DisplayName("QR_COLOUR: active healing is shown as text with its time left")
    void healingShownAsText() {
        player.setHealingTimer(2.5f);
        assertTrue(StatsPanel.describe(player).contains("Healing: 2.5s"));
    }

    @Test
    @Tag("QR_APPEARANCE")
    @DisplayName("QR_APPEARANCE: item boosts are shown with their time left")
    void boostsShownAsText() {
        player.increaseDamage(5f, 2f);
        player.setMultiShot(3f);
        player.addSpeedBoost(4f, 1.5f);
        String text = StatsPanel.describe(player);
        assertTrue(text.contains("Damage: x2.00"), text);
        assertTrue(text.contains("Damage boost: 5.0s"), text);
        assertTrue(text.contains("Multi-shot: 3.0s"), text);
        assertTrue(text.contains("Speed: x1.50"), text);
        assertTrue(text.contains("Speed boost: 4.0s"), text);
    }

    // ---------- UR_FLOOR_ITEMS ----------

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: stats shown change after floor pickups are collected")
    void statsFollowPickups() {
        Texture texture = mock(Texture.class);
        new PickUpItem(0, 0, "BonusDmg", texture, player).Activate();
        new PickUpItem(0, 0, "BonusSpeed", texture, player).Activate();
        new PickUpItem(0, 0, "Heal", texture, player).Activate();
        new PickUpItem(0, 0, "Revive", texture, player).Activate();
        String text = StatsPanel.describe(player);
        assertTrue(text.contains("Damage: x1.10"), text);
        assertTrue(text.contains("Speed: x1.10"), text);
        assertTrue(text.contains("Regen: 0.1/s"), text);
        assertTrue(text.contains("Revive: Ready"), text);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: a pickup change is listed under the stats")
    void changeListedUnderStats() {
        panel.showChange("Heal: +0.1 regen/s");
        String text = panel.getText(player);
        assertTrue(text.startsWith(StatsPanel.describe(player)));
        assertTrue(text.endsWith("\nHeal: +0.1 regen/s"));
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: several changes are listed in the order they happened")
    void changesListedInOrder() {
        panel.showChange("first");
        panel.showChange("second");
        assertTrue(panel.getText(player).endsWith("\nfirst\nsecond"));
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: a change stays listed until its display time runs out")
    void changeExpires() {
        panel.showChange("Bonus speed: +0.1 speed");
        panel.update(StatsPanel.CHANGE_DISPLAY_TIME - 0.1f);
        assertEquals(1, panel.getChanges().size);
        panel.update(0.2f);
        assertEquals(0, panel.getChanges().size);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: an empty description is not listed")
    void emptyChangeIgnored() {
        panel.showChange("");
        panel.showChange(null);
        assertEquals(0, panel.getChanges().size);
    }

    @Test
    @DisplayName("Clearing the panel removes all listed changes")
    void clearRemovesChanges() {
        panel.showChange("first");
        panel.clear();
        assertEquals(0, panel.getChanges().size);
    }

    // ---------- Read only ----------

    @Test
    @DisplayName("Building the panel text only reads from the player")
    void describeOnlyReadsPlayer() {
        Player mocked = mock(Player.class);
        StatsPanel.describe(mocked);
        for (Invocation invocation : mockingDetails(mocked).getInvocations()) {
            String name = invocation.getMethod().getName();
            assertTrue(name.startsWith("get") || name.startsWith("has"), name);
        }
    }
}
