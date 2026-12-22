package io.github.goose_patrol;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;
import java.util.prefs.InvalidPreferencesFormatException;

import static org.junit.jupiter.api.Assertions.*;

/**
 * Tests for PlayerScores, which keeps the five best scores of one player
 * and stores them in the leaderboard as comma-separated text.
 */
@Tag("UR_LEADERBOARD")
class PlayerScoresTest {

    // ---------- Reading saved scores ----------

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    @DisplayName("UR_LEADERBOARD: a player with nothing saved has no scores")
    void nothingSavedIsEmpty(String saved) throws Exception {
        assertTrue(PlayerScores.parse(saved).isEmpty());
    }

    @Test
    @DisplayName("UR_LEADERBOARD: saved scores are read highest first")
    void parsesHighestFirst() throws Exception {
        assertEquals(List.of(120, 90, 40), PlayerScores.parse("40,120,90"));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: a single score saved in the old format is still read")
    void parsesOldSingleScore() throws Exception {
        assertEquals(List.of(120), PlayerScores.parse("120"));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: a non-numeric saved score is rejected with InvalidPreferencesFormatException")
    void rejectsNonNumeric() {
        assertThrows(InvalidPreferencesFormatException.class, () -> PlayerScores.parse("120,thirty"));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: scores are saved as comma-separated text and read back unchanged")
    void formatRoundTrip() throws Exception {
        List<Integer> scores = List.of(120, 90, 40);
        assertEquals("120,90,40", PlayerScores.format(scores));
        assertEquals(scores, PlayerScores.parse(PlayerScores.format(scores)));
    }

    // ---------- Adding a new score ----------

    @Test
    @DisplayName("UR_LEADERBOARD: the first score of a player is saved")
    void firstScoreSaved() {
        assertEquals(List.of(50), PlayerScores.addScore(List.of(), 50));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: a new score is placed in order among the best scores")
    void newScoreInOrder() {
        assertEquals(List.of(120, 70, 40), PlayerScores.addScore(List.of(120, 40), 70));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: only the five best scores are kept")
    void keepsFiveBest() {
        List<Integer> best = PlayerScores.addScore(List.of(100, 80, 60, 40, 20), 70);
        assertEquals(List.of(100, 80, 70, 60, 40), best);
    }

    @Test
    @DisplayName("UR_LEADERBOARD: a score lower than all five best scores is not kept")
    void lowScoreNotKept() {
        List<Integer> full = List.of(100, 80, 60, 40, 20);
        assertEquals(full, PlayerScores.addScore(full, 10));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: a new score equal to a saved one is placed above it")
    void tieGoesAbove() {
        assertEquals(1, PlayerScores.insertionIndex(List.of(100, 60, 40), 60));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: adding a score does not change the list it was given")
    void addScoreDoesNotModifyInput() {
        List<Integer> best = new java.util.ArrayList<>(List.of(100, 80, 60, 40, 20));
        PlayerScores.addScore(best, 90);
        assertEquals(List.of(100, 80, 60, 40, 20), best);
    }

    // ---------- Finding the newest score ----------

    @Test
    @DisplayName("UR_LEADERBOARD: the newest score is found at its place in the top five")
    void newestRanked() {
        List<Integer> best = PlayerScores.addScore(List.of(100, 80, 60), 70);
        assertEquals(2, PlayerScores.rankOf(best, 70));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: a newest score that did not make the top five has no place")
    void newestNotRanked() {
        List<Integer> best = PlayerScores.addScore(List.of(100, 80, 60, 40, 20), 10);
        assertEquals(-1, PlayerScores.rankOf(best, 10));
    }

    @Test
    @DisplayName("UR_LEADERBOARD: a newest score tied with a saved one is shown at the higher place")
    void newestTiedRankedHigher() {
        List<Integer> best = PlayerScores.addScore(List.of(100, 60, 60, 40, 20), 60);
        assertEquals(1, PlayerScores.rankOf(best, 60));
        assertEquals(List.of(100, 60, 60, 60, 40), best);
    }
}
