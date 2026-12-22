package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests that using an item adds points to the score with a notification, that the shield
 * and heal give a bonus when used on low health, and that notifications expire.
 * Low health is 30% of the player's maximum health of 10, so 3 or less.
 */
@Tag("FR_SCORE")
class ItemScoringTest {

    private Texture texture;
    private Player player;
    private GameCounter counter;
    private ScoreNotifications scoring;

    @BeforeEach
    void setUp() {
        texture = mock(Texture.class);
        player = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        player.reset(0, 0);
        counter = mock(GameCounter.class);
        scoring = new ScoreNotifications(null);
    }

    private InitialItem item(String name) {
        InitialItem item = switch (name) {
            case "Shield" -> new ShieldItem(texture, 0, 0, 10, 10, 5f, player, counter);
            case "Heal" -> new HealItem(texture, 0, 0, 10, 10, 5f, player, counter);
            case "Premium seeds" -> new PremiumSeedsItem(texture, 0, 0, 10, 10, 5f, player, counter);
            case "Multi-shot" -> new MultiShotItem(texture, 0, 0, 10, 10, 5f, player, counter);
            default -> new SpeedBoostItem(texture, 0, 0, 10, 10, 5f, player, counter);
        };
        item.setScoring(scoring);
        return item;
    }

    private void lowerHealthTo(float health) {
        player.hit(player.MAX_HEALTH - health);
    }

    // ---------- Points for using items ----------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"Shield", "Heal", "Premium seeds", "Multi-shot", "Speed boost"})
    @DisplayName("FR_SCORE: using an item adds 10 points with a notification naming the item")
    void usingItemScores(String name) {
        item(name).update(0.1f, true);
        assertEquals(10, scoring.takePoints());
        assertEquals(1, scoring.getMessages().size);
        assertEquals(name + " used: +10", scoring.getMessages().first());
    }

    @Test
    @DisplayName("FR_SCORE: an item that is not used adds no points")
    void unusedItemNoPoints() {
        item("Multi-shot").update(0.1f, false);
        assertEquals(0, scoring.takePoints());
        assertEquals(0, scoring.getMessages().size);
    }

    @Test
    @DisplayName("FR_SCORE: pressing an item again during its cooldown adds no more points")
    void cooldownNoPoints() {
        InitialItem multiShot = item("Multi-shot");
        multiShot.update(0.1f, true);
        multiShot.update(0.1f, true);
        assertEquals(10, scoring.takePoints());
    }

    @Test
    @DisplayName("An item without scoring set is still used without failing")
    void worksWithoutScoring() {
        ShieldItem shield = new ShieldItem(texture, 0, 0, 10, 10, 5f, player, counter);
        assertDoesNotThrow(() -> shield.update(0.1f, true));
        assertTrue(player.isShielded());
    }

    // ---------- Smart use of shield and heal ----------

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"Shield", "Heal"})
    @DisplayName("FR_SCORE: using the shield or heal on low health adds a 25 point smart use bonus")
    void smartUseBonus(String name) {
        lowerHealthTo(2.5f);
        item(name).update(0.1f, true);
        assertEquals(35, scoring.takePoints());
        Array<String> messages = scoring.getMessages();
        assertEquals(2, messages.size);
        assertEquals("Smart " + name.toLowerCase() + " at low health: +25", messages.get(1));
    }

    @Test
    @DisplayName("FR_SCORE: health of exactly 30% counts as low health")
    void boundaryCountsAsLow() {
        lowerHealthTo(3f);
        item("Heal").update(0.1f, true);
        assertEquals(35, scoring.takePoints());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"Shield", "Heal"})
    @DisplayName("FR_SCORE: using the shield or heal above low health gives no bonus")
    void noBonusAboveLowHealth(String name) {
        lowerHealthTo(3.5f);
        item(name).update(0.1f, true);
        assertEquals(10, scoring.takePoints());
    }

    @ParameterizedTest(name = "{0}")
    @ValueSource(strings = {"Premium seeds", "Multi-shot", "Speed boost"})
    @DisplayName("FR_SCORE: other items give no smart use bonus on low health")
    void otherItemsNoBonus(String name) {
        lowerHealthTo(2f);
        item(name).update(0.1f, true);
        assertEquals(10, scoring.takePoints());
    }

    @Test
    @Tag("FR_ITEM_COUNTER")
    @DisplayName("FR_ITEM_COUNTER: a smart use still counts as one item used")
    void smartUseCountsOnce() {
        lowerHealthTo(2f);
        item("Heal").update(0.1f, true);
        verify(counter, times(1)).itemUsed();
    }

    // ---------- Notifications ----------

    @Test
    @DisplayName("FR_SCORE: points are only added to the score once")
    void pointsTakenOnce() {
        scoring.award("Shield used", 10);
        assertEquals(10, scoring.takePoints());
        assertEquals(0, scoring.takePoints());
    }

    @Test
    @DisplayName("QR_APPEARANCE: a notification stays until 3 seconds have passed, then disappears")
    void notificationExpires() {
        scoring.award("Shield used", 10);
        scoring.update(2.9f);
        assertEquals(1, scoring.getMessages().size);
        scoring.update(0.2f);
        assertEquals(0, scoring.getMessages().size);
    }

    @Test
    @DisplayName("QR_APPEARANCE: notifications are listed in the order they were earned")
    void notificationsInOrder() {
        scoring.award("Shield used", 10);
        scoring.update(1f);
        scoring.award("Heal used", 10);
        assertEquals("Shield used: +10", scoring.getMessages().get(0));
        assertEquals("Heal used: +10", scoring.getMessages().get(1));
        scoring.update(2f);
        assertEquals(1, scoring.getMessages().size);
        assertEquals("Heal used: +10", scoring.getMessages().first());
    }

    @Test
    @DisplayName("FR_SCORE: clear() removes notifications and points not yet added, for a new game")
    void clearForNewGame() {
        scoring.award("Shield used", 10);
        scoring.clear();
        assertEquals(0, scoring.getMessages().size);
        assertEquals(0, scoring.takePoints());
    }
}
