package io.github.goose_patrol;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.EnumSet;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for AchievementTracker: when each of the five achievements is earned,
 * that each is only earned once, and what carries over from one game to the next.
 */
@Tag("UR_ACHIEVEMENTS")
class AchievementTrackerTest {

    private AchievementTracker tracker;

    @BeforeEach
    void setUp() {
        tracker = new AchievementTracker(EnumSet.noneOf(Achievement.class), 0);
        tracker.startGame();
    }

    // ---------- Back to Back ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: winning two games in a row earns Back to Back")
    void twoWinsEarnsBackToBack() {
        tracker.gameEnded(true);
        assertFalse(tracker.isEarned(Achievement.BACK_TO_BACK));
        tracker.startGame();
        tracker.gameEnded(true);
        assertTrue(tracker.isEarned(Achievement.BACK_TO_BACK));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: losing a game resets the win streak")
    void lossResetsStreak() {
        tracker.gameEnded(true);
        tracker.startGame();
        tracker.gameEnded(false);
        assertEquals(0, tracker.getWinStreak());
        tracker.startGame();
        tracker.gameEnded(true);
        assertFalse(tracker.isEarned(Achievement.BACK_TO_BACK));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: a win streak saved from an earlier game carries over")
    void savedStreakCarriesOver() {
        AchievementTracker resumed = new AchievementTracker(EnumSet.noneOf(Achievement.class), 1);
        resumed.startGame();
        resumed.gameEnded(true);
        assertTrue(resumed.isEarned(Achievement.BACK_TO_BACK));
    }

    // ---------- Rush Hour ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: dispersing 15 geese within 5 seconds earns Rush Hour")
    void fifteenInFiveSeconds() {
        for (int i = 0; i < 15; i++) tracker.gooseDispersed(10f + i * (5f / 14f));
        assertTrue(tracker.isEarned(Achievement.RUSH_HOUR));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: 14 geese within 5 seconds does not earn Rush Hour")
    void fourteenNotEnough() {
        for (int i = 0; i < 14; i++) tracker.gooseDispersed(10f + i * 0.1f);
        assertFalse(tracker.isEarned(Achievement.RUSH_HOUR));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: 15 geese spread over more than 5 seconds does not earn Rush Hour")
    void tooSpreadOut() {
        for (int i = 0; i < 15; i++) tracker.gooseDispersed(10f + i * 0.4f);
        assertFalse(tracker.isEarned(Achievement.RUSH_HOUR));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: geese dispersed in an earlier game do not count towards Rush Hour")
    void dispersalsResetEachGame() {
        for (int i = 0; i < 10; i++) tracker.gooseDispersed(1f);
        tracker.startGame();
        for (int i = 0; i < 5; i++) tracker.gooseDispersed(1f);
        assertFalse(tracker.isEarned(Achievement.RUSH_HOUR));
    }

    // ---------- Hands Off ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: winning without hitting a goose with seeds earns Hands Off")
    void winWithoutHittingEarnsHandsOff() {
        tracker.gameEnded(true);
        assertTrue(tracker.isEarned(Achievement.HANDS_OFF));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: hitting a goose with seeds prevents Hands Off")
    void hittingPreventsHandsOff() {
        tracker.gooseHit();
        tracker.gameEnded(true);
        assertFalse(tracker.isEarned(Achievement.HANDS_OFF));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: losing without hitting a goose does not earn Hands Off")
    void losingDoesNotEarnHandsOff() {
        tracker.gameEnded(false);
        assertFalse(tracker.isEarned(Achievement.HANDS_OFF));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: a goose hit in an earlier game does not prevent Hands Off")
    void hitResetsEachGame() {
        tracker.gooseHit();
        tracker.gameEnded(false);
        tracker.startGame();
        tracker.gameEnded(true);
        assertTrue(tracker.isEarned(Achievement.HANDS_OFF));
    }

    // ---------- Double Up ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: triggering the shield and heal combo earns Double Up")
    void comboEarnsDoubleUp() {
        tracker.comboTriggered();
        assertTrue(tracker.isEarned(Achievement.DOUBLE_UP));
    }

    // ---------- Collector ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: collecting 20 pickups in one game earns Collector")
    void twentyPickupsEarnsCollector() {
        for (int i = 0; i < 19; i++) tracker.pickupCollected();
        assertFalse(tracker.isEarned(Achievement.COLLECTOR));
        tracker.pickupCollected();
        assertTrue(tracker.isEarned(Achievement.COLLECTOR));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: pickups from an earlier game do not count towards Collector")
    void pickupsResetEachGame() {
        for (int i = 0; i < 15; i++) tracker.pickupCollected();
        tracker.startGame();
        for (int i = 0; i < 5; i++) tracker.pickupCollected();
        assertEquals(5, tracker.getPickups());
        assertFalse(tracker.isEarned(Achievement.COLLECTOR));
    }

    // ---------- Earning and notifications ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: a newly earned achievement is reported once for its notification")
    void newlyEarnedReportedOnce() {
        tracker.comboTriggered();
        assertEquals(List.of(Achievement.DOUBLE_UP), tracker.takeNewlyEarned());
        assertTrue(tracker.takeNewlyEarned().isEmpty());
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: an achievement is only earned once, even if its goal is met again")
    void earnedOnlyOnce() {
        tracker.comboTriggered();
        tracker.takeNewlyEarned();
        tracker.comboTriggered();
        assertTrue(tracker.takeNewlyEarned().isEmpty());
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: an achievement saved from an earlier game is not earned again")
    void savedAchievementNotEarnedAgain() {
        AchievementTracker resumed = new AchievementTracker(EnumSet.of(Achievement.DOUBLE_UP), 0);
        resumed.comboTriggered();
        assertTrue(resumed.isEarned(Achievement.DOUBLE_UP));
        assertTrue(resumed.takeNewlyEarned().isEmpty());
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: two achievements earned at once are both reported, in order")
    void twoAtOnce() {
        tracker.gameEnded(true);
        tracker.startGame();
        tracker.gameEnded(true);
        assertEquals(List.of(Achievement.HANDS_OFF, Achievement.BACK_TO_BACK), tracker.takeNewlyEarned());
    }
}
