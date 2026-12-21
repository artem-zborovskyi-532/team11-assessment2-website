package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for the floor pickups added in assessment 2.
 * chooseItem() changes the static possibleItems array, so it is saved and restored around each test.
 */
class PickUpItemTest {

    private static final List<String> ALL_ITEMS =
            List.of("HealthKit", "Heal", "BonusDmg", "BonusSpeed", "Revive");

    private Player player;
    private String[] savedItems;

    @BeforeEach
    void setUp() {
        player = mock(Player.class);
        savedItems = PickUpItem.possibleItems.clone();
        PickUpItem.possibleItems = ALL_ITEMS.toArray(new String[0]);
    }

    @AfterEach
    void tearDown() {
        PickUpItem.possibleItems = savedItems;
    }

    private PickUpItem pickup(String name) {
        return new PickUpItem(0, 0, name, mock(Texture.class), player);
    }

    // ---------- Activate ----------

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: HealthKit restores 50 health (clamped by Player)")
    void healthKitHeals() {
        pickup("HealthKit").Activate();
        verify(player).addHealth(50f);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: Heal adds 0.1 regeneration")
    void healAddsRegen() {
        pickup("Heal").Activate();
        verify(player).addRegen(0.1f);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: BonusDmg permanently adds 0.1 damage")
    void bonusDamage() {
        pickup("BonusDmg").Activate();
        verify(player).increaseDamagePerm(0.1f);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: BonusSpeed permanently adds 0.1 speed")
    void bonusSpeed() {
        pickup("BonusSpeed").Activate();
        verify(player).addSpeedBoostPerm(0.1f);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: Revive gives the player a revive")
    void revive() {
        pickup("Revive").Activate();
        verify(player).addRevive();
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: an unknown item name does nothing")
    void unknownItemDoesNothing() {
        pickup("Nonsense").Activate();
        verifyNoInteractions(player);
    }

    @ParameterizedTest
    @ValueSource(strings = {"HealthKit", "Heal", "BonusDmg", "BonusSpeed", "Revive"})
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: each pickup calls exactly one Player method")
    void eachPickupHasOneEffect(String name) {
        pickup(name).Activate();
        assertEquals(1, mockingDetails(player).getInvocations().size());
    }

    @ParameterizedTest
    @CsvSource({
            "HealthKit, Health kit: health restored",
            "Heal, Heal: +0.1 regen/s",
            "BonusDmg, Bonus damage: +0.1 damage",
            "BonusSpeed, Bonus speed: +0.1 speed",
            "Revive, Revive: extra life gained"
    })
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: each pickup describes its change for the stats panel")
    void eachPickupDescribesChange(String name, String description) {
        assertEquals(description, pickup(name).Activate());
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: an unknown item gives an empty description")
    void unknownItemHasNoDescription() {
        assertEquals("", pickup("Nonsense").Activate());
    }

    // ---------- chooseItem ----------

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: chooseItem only returns known items")
    void chooseItemReturnsKnownItems() {
        for (int i = 0; i < 500; i++) {
            assertTrue(ALL_ITEMS.contains(PickUpItem.chooseItem()));
        }
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: chooseItem can return every item type")
    void chooseItemCoversAllTypes() {
        java.util.Set<String> seen = new java.util.HashSet<>();
        for (int i = 0; i < 2000; i++) {
            seen.add(PickUpItem.chooseItem());
        }
        assertEquals(ALL_ITEMS.size(), seen.size());
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: Revive is offered at most once and then removed from the pool")
    void reviveOfferedAtMostOnce() {
        int revives = 0;
        for (int i = 0; i < 1000; i++) {
            if (PickUpItem.chooseItem().equals("Revive")) revives++;
        }
        assertEquals(1, revives);
        assertFalse(Arrays.asList(PickUpItem.possibleItems).contains("Revive"));
        assertEquals(4, PickUpItem.possibleItems.length);
    }

    // ---------- resetPossibleItems ----------

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: resetting the pool puts Revive back after it was chosen")
    void resetRestoresRevive() {
        PickUpItem.possibleItems = new String[]{"HealthKit", "Heal", "BonusDmg", "BonusSpeed"};
        PickUpItem.resetPossibleItems();
        assertEquals(ALL_ITEMS, Arrays.asList(PickUpItem.possibleItems));
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: Revive can be offered again in a new game")
    void reviveOfferedAgainAfterReset() {
        for (int game = 0; game < 2; game++) {
            PickUpItem.resetPossibleItems();
            int revives = 0;
            for (int i = 0; i < 1000; i++) {
                if (PickUpItem.chooseItem().equals("Revive")) revives++;
            }
            assertEquals(1, revives);
        }
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: removing Revive from the pool does not change the full list used by reset")
    void removingReviveDoesNotChangeFullList() {
        while (Arrays.asList(PickUpItem.possibleItems).contains("Revive")) {
            PickUpItem.chooseItem();
        }
        PickUpItem.resetPossibleItems();
        assertTrue(Arrays.asList(PickUpItem.possibleItems).contains("Revive"));
        assertEquals(5, PickUpItem.possibleItems.length);
    }
}