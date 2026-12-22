package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import java.util.HashMap;
import java.util.prefs.InvalidPreferencesFormatException;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for scoring and the leaderboard data added in assessment 2.
 * MainGame can be constructed without a GL context as long as create() is not called.
 */
class ScoreTest {

    private MainGame game;
    private Player player;

    @BeforeEach
    void setUp() {
        game = new MainGame();
        player = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        player.reset(505, 5);
        GameScreen.geese.clear();
    }

    @AfterEach
    void tearDown() {
        GameScreen.geese.clear();
    }

    private SeedProjectile seed() {
        return new SeedProjectile(0, 0, 10, 10, mock(Texture.class), 0.5f, new Vector2(1, 0));
    }

    // ---------- MainGame score ----------

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: score starts at zero")
    void scoreStartsAtZero() {
        assertEquals(0, game.getScore());
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: positive changes add to the score")
    void scoreAdds() {
        game.changeScore(10);
        game.changeScore(50);
        assertEquals(60, game.getScore());
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: negative changes subtract from the score")
    void scoreSubtracts() {
        game.changeScore(10);
        game.changeScore(-3);
        assertEquals(7, game.getScore());
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: score never goes below zero")
    void scoreNeverNegative() {
        game.changeScore(10);
        game.changeScore(-20);
        assertEquals(0, game.getScore());
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: a change that lands exactly on zero gives zero")
    void scoreExactlyZero() {
        game.changeScore(10);
        game.changeScore(-10);
        assertEquals(0, game.getScore());
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: resetScore() sets the score back to zero for a new game")
    void resetScoreClears() {
        game.changeScore(40);
        game.resetScore();
        assertEquals(0, game.getScore());
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: the player's name is stored and returned")
    void playerNameStored() {
        assertNull(game.getPlayer());
        game.setPlayer("Goose");
        assertEquals("Goose", game.getPlayer());
    }

    // ---------- Goose points and damage boost ----------

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: a goose reports the points it was created with")
    void goosePoints() {
        Goose g = new Goose(0, 0, 10, 10, mock(Texture.class), mock(Texture.class), player, 0.5f, 10);
        Goose boi = new Goose(0, 0, 10, 10, mock(Texture.class), mock(Texture.class), player, 0.5f, 50);
        assertEquals(10, g.getPointsOnFeed());
        assertEquals(50, boi.getPointsOnFeed());
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: a seed feeds a goose by its calories times the damage multiplier")
    void damageBoostFeedsGooseFaster() {
        Goose normal = new Goose(0, 0, 10, 10, mock(Texture.class), mock(Texture.class), player, 0.5f, 10);
        normal.hit(seed());
        assertEquals(2f, normal.getFullness(), 1e-4f);

        player.increaseDamage(5f, 2f);
        Goose boosted = new Goose(0, 0, 10, 10, mock(Texture.class), mock(Texture.class), player, 0.5f, 10);
        boosted.hit(seed());
        assertEquals(4f, boosted.getFullness(), 1e-4f);
    }

    // ---------- GooseUtil.safeExtractScore (leaderboard data) ----------

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: saved string scores are converted to integers")
    void extractsIntegerScores() throws Exception {
        HashMap<String, Object> saved = new HashMap<>();
        saved.put("amy", "30");
        saved.put("bob", "5");

        HashMap<String, Integer> scores = GooseUtil.safeExtractScore(saved);

        assertEquals(2, scores.size());
        assertEquals(30, scores.get("amy"));
        assertEquals(5, scores.get("bob"));
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: an empty leaderboard gives an empty map")
    void emptyLeaderboard() throws Exception {
        assertTrue(GooseUtil.safeExtractScore(new HashMap<String, Object>()).isEmpty());
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: a non-string value is rejected with InvalidPreferencesFormatException")
    void nonStringRejected() {
        HashMap<String, Object> saved = new HashMap<>();
        saved.put("amy", 30);
        assertThrows(InvalidPreferencesFormatException.class, () -> GooseUtil.safeExtractScore(saved));
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: a non-numeric string is rejected with InvalidPreferencesFormatException")
    void nonNumericStringRejected() {
        HashMap<String, Object> saved = new HashMap<>();
        saved.put("amy", "thirty");
        assertThrows(InvalidPreferencesFormatException.class, () -> GooseUtil.safeExtractScore(saved));
    }
}