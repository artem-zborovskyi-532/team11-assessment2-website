package io.github.goose_patrol;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;

class GameRulesTest {

    // ---------- UR_TIMER / FR_TIMER_START ----------

    @Test
    @Tag("UR_TIMER")
    @Tag("FR_TIMER_START")
    @DisplayName("FR_TIMER_START: the timer starts at 5:00")
    void timerStartsAtFiveMinutes() {
        assertEquals(300, GameRules.MAX_TIME);
        assertEquals("5:00", GameRules.formatTime(GameRules.timeLeft(0f)));
    }

    @Test
    @Tag("UR_TIMER")
    @Tag("FR_TIMER_START")
    @DisplayName("FR_TIMER_START: time left falls by one second per second played")
    void timeLeftDecreasesWithPlayTime() {
        assertEquals(240f, GameRules.timeLeft(60f), 1e-3f);
    }

    @Test
    @Tag("UR_TIMER")
    @Tag("FR_TIMER_START")
    @DisplayName("FR_TIMER_START: time left reaches zero after five minutes of play")
    void timeLeftIsZeroAfterFiveMinutes() {
        assertEquals(0f, GameRules.timeLeft(300f), 1e-3f);
    }

    // ---------- FR_TIMER_DISPLAY ----------

    @ParameterizedTest
    @CsvSource({"300,5:00", "299.5,5:00", "299,4:59", "61,1:01", "60,1:00", "9,0:09", "0.2,0:01", "0,0:00"})
    @Tag("UR_TIMER")
    @Tag("FR_TIMER_DISPLAY")
    @DisplayName("FR_TIMER_DISPLAY: remaining time is shown as m:ss, rounded up to the next second")
    void formatsTimeAsMinutesAndSeconds(float timeLeft, String expected) {
        assertEquals(expected, GameRules.formatTime(timeLeft));
    }

    // ---------- FR_PAUSE_FREEZE ----------

    @Test
    @Tag("UR_PAUSE")
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: the game updates when it is neither paused nor over")
    void updatesWhenRunning() {
        assertTrue(GameRules.shouldUpdate(false, false));
    }

    @Test
    @Tag("UR_PAUSE")
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: nothing is updated while the game is paused")
    void doesNotUpdateWhenPaused() {
        assertFalse(GameRules.shouldUpdate(true, false));
    }

    @Test
    @Tag("UR_PAUSE")
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: nothing is updated once the game is over")
    void doesNotUpdateWhenGameOver() {
        assertFalse(GameRules.shouldUpdate(false, true));
    }

    @Test
    @Tag("UR_PAUSE")
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: nothing is updated when paused and over")
    void doesNotUpdateWhenPausedAndOver() {
        assertFalse(GameRules.shouldUpdate(true, true));
    }

    // ---------- UR_WIN_CONDITION / FR_WIN ----------

    @Test
    @Tag("UR_WIN_CONDITION")
    @Tag("FR_WIN")
    @DisplayName("FR_WIN: the player wins when the timer reaches zero with health remaining")
    void winsAtZeroTime() {
        assertEquals(GameRules.Outcome.WON, GameRules.outcome(5f, 0f));
    }

    @Test
    @Tag("UR_WIN_CONDITION")
    @Tag("FR_WIN")
    @DisplayName("FR_WIN: the player also wins if the timer has gone below zero")
    void winsBelowZeroTime() {
        assertEquals(GameRules.Outcome.WON, GameRules.outcome(5f, -0.5f));
    }

    @Test
    @Tag("UR_WIN_CONDITION")
    @Tag("FR_WIN")
    @DisplayName("FR_WIN: the game continues while time remains and health is above zero")
    void keepsPlayingWhileTimeRemains() {
        assertEquals(GameRules.Outcome.PLAYING, GameRules.outcome(5f, 0.1f));
    }

    @Test
    @Tag("UR_WIN_CONDITION")
    @Tag("FR_WIN")
    @DisplayName("FR_WIN: a player with no health loses even if the timer has also reached zero")
    void lossTakesPriorityOverWin() {
        assertEquals(GameRules.Outcome.LOST, GameRules.outcome(0f, 0f));
    }

    // ---------- UR_LOSE / FR_COLLISION_LIMIT ----------

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_LIMIT")
    @DisplayName("FR_COLLISION_LIMIT: the player loses when health reaches zero")
    void losesAtZeroHealth() {
        assertEquals(GameRules.Outcome.LOST, GameRules.outcome(0f, 100f));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_LIMIT")
    @DisplayName("FR_COLLISION_LIMIT: the player loses when health is below zero")
    void losesBelowZeroHealth() {
        assertEquals(GameRules.Outcome.LOST, GameRules.outcome(-1f, 100f));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_LIMIT")
    @DisplayName("FR_COLLISION_LIMIT: the player does not lose while health is above zero")
    void doesNotLoseWithHealthRemaining() {
        assertEquals(GameRules.Outcome.PLAYING, GameRules.outcome(0.1f, 100f));
    }

    // ---------- FR_GEESE_APPROACH ----------

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: no geese spawn during the 5 second grace period")
    void noSpawnDuringGrace() {
        assertFalse(GameRules.spawnDue(4, 10f, 0));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: geese can spawn once the grace period has ended")
    void spawnsAtEndOfGrace() {
        assertTrue(GameRules.spawnDue(5, 4f, 0));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: geese spawn no more often than every 4 seconds")
    void noSpawnBeforeSpawnPeriod() {
        assertFalse(GameRules.spawnDue(10, 3.9f, 0));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: no more geese spawn once 30 exist")
    void noSpawnAtGooseCap() {
        assertFalse(GameRules.spawnDue(10, 4f, 30));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: a goose can still spawn with 29 present")
    void spawnsJustBelowCap() {
        assertTrue(GameRules.spawnDue(10, 4f, 29));
    }

    @ParameterizedTest
    @CsvSource({"0.0,1", "0.49,1", "0.5,2", "0.999,2"})
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: each spawn is a cluster of one or two geese")
    void clusterIsOneOrTwo(double random, int expected) {
        assertEquals(expected, GameRules.clusterSize(random));
    }
}