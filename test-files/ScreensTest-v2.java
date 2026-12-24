package io.github.goose_patrol;

import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.files.FileHandle;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.scenes.scene2d.ui.TextField;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import org.mockito.ArgumentCaptor;

import java.util.HashMap;
import java.util.List;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests the controls, name, leaderboard and achievement screens, and the drawing of the notifications,
 * with their graphics mocked.
 */
class ScreensTest extends ScreenTestSupport {

    private static final float STEP = 0.01f;

    private void saveScores(String scores) {
        saved.computeIfAbsent("Leaderboard", key -> new HashMap<>()).put(NAME, scores);
    }

    private void saveAchievements(String achievements) {
        saved.computeIfAbsent("Achievements", key -> new HashMap<>()).put(NAME, achievements);
    }

    private List<String> texts(List<Label> labels) {
        return labels.stream().map(label -> label.getText().toString()).collect(Collectors.toList());
    }

    private List<String> highlighted(List<Label> labels) {
        return labels.stream().filter(label -> label.getColor().equals(Color.GOLD))
                .map(label -> label.getText().toString()).collect(Collectors.toList());
    }

    // ---------- ControlScreen ----------

    @Test
    @Tag("FR_CONTROLS_HELP")
    @DisplayName("FR_CONTROLS_HELP: the controls screen opens first when the game is launched")
    void controlsScreenFirst() {
        MainGame launched = new MainGame();
        launched.create();
        assertInstanceOf(ControlScreen.class, launched.getScreen());
    }

    @ParameterizedTest
    @ValueSource(strings = {"GOOSE PATROL", "W / UP", "A / LEFT", "S / DOWN", "D / RIGHT", "Left click", "1 - Shield",
            "2 - Premium seeds", "3 - Heal", "4 - Multi-shot", "5 - Speed boost", "Esc / Q", "R - Play again",
            "L - Leaderboard", "A - Achievements", "Press SPACE"})
    @Tag("FR_CONTROLS_HELP")
    @DisplayName("FR_CONTROLS_HELP: the controls screen lists every control")
    void controlsListed(String text) {
        ControlScreen screen = new ControlScreen(game);
        game.setScreen(screen);
        screen.render(STEP);
        assertTrue(isDrawn(text));
    }

    @Test
    @DisplayName("SPACE on the controls screen opens the name screen")
    void controlsToName() {
        game.setScreen(new ControlScreen(game));
        press(Input.Keys.SPACE, game.getScreen(), STEP);
        assertInstanceOf(PlayerScreen.class, game.getScreen());
    }

    // ---------- PlayerScreen ----------

    private PlayerScreen nameScreen(String name) {
        PlayerScreen screen = new PlayerScreen(game);
        game.setScreen(screen);
        ((TextField) getField(screen, "nameBox")).setText(name);
        return screen;
    }

    @ParameterizedTest
    @ValueSource(strings = {"A", "Alexandria"})
    @DisplayName("Enter starts the game under a name of 1 to 10 characters")
    void nameAccepted(String name) {
        press(Input.Keys.ENTER, nameScreen(name), STEP);
        assertInstanceOf(GameScreen.class, game.getScreen());
        assertEquals(name, game.getPlayer());
    }

    @ParameterizedTest
    @ValueSource(strings = {"", "Alexandria1"})
    @DisplayName("An empty name and a name of 11 characters are not accepted")
    void nameRejected(String name) {
        PlayerScreen screen = nameScreen(name);
        press(Input.Keys.ENTER, screen, STEP);
        assertSame(screen, game.getScreen());
        assertEquals(NAME, game.getPlayer());
    }

    // ---------- LeaderboardScreen ----------

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: the player's saved scores are listed from highest to lowest")
    void leaderboardOrder() throws Exception {
        saveScores("120,90,40");
        game.changeScore(90);
        List<String> texts = texts(labels(new LeaderboardScreen(game, null), "leaderboardScreenStage"));
        assertTrue(texts.contains("Best scores for " + NAME));
        assertTrue(texts.indexOf("120") < texts.indexOf("90  (new)"));
        assertTrue(texts.indexOf("90  (new)") < texts.indexOf("40"));
        assertTrue(texts.indexOf("120") >= 0);
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: only the newest score is highlighted")
    void newestScoreHighlighted() throws Exception {
        saveScores("120,90,40");
        game.changeScore(90);
        assertEquals(List.of("2.", "90  (new)"),
                highlighted(labels(new LeaderboardScreen(game, null), "leaderboardScreenStage")));
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: a newest score outside the best five is shown below them")
    void newestScoreOutsideBest() throws Exception {
        saveScores("120,110,100,90,80");
        game.changeScore(10);
        List<Label> labels = labels(new LeaderboardScreen(game, null), "leaderboardScreenStage");
        assertEquals(List.of("Latest:", "10  (new)"), highlighted(labels));
        assertTrue(texts(labels).contains("5."));
        assertFalse(texts(labels).contains("6."));
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: another player's scores are not shown")
    void otherPlayersHidden() throws Exception {
        saved.computeIfAbsent("Leaderboard", key -> new HashMap<>()).put("Other", "999");
        saveScores("40");
        assertFalse(texts(labels(new LeaderboardScreen(game, null), "leaderboardScreenStage")).contains("999"));
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: SPACE on the leaderboard goes back to the previous screen")
    void leaderboardGoesBack() throws Exception {
        Screen previous = mock(Screen.class);
        LeaderboardScreen screen = new LeaderboardScreen(game, previous);
        game.setScreen(screen);
        screen.render(STEP);
        assertSame(screen, game.getScreen());
        press(Input.Keys.SPACE, screen, STEP);
        assertSame(previous, game.getScreen());
    }

    // ---------- AchievementScreen ----------

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: all five achievements are listed with their descriptions")
    void allAchievementsListed() {
        List<String> texts = texts(labels(new AchievementScreen(game, null), "stage"));
        for (Achievement achievement : Achievement.values()) {
            assertTrue(texts.contains(achievement.getTitle() + " (locked)"));
            assertTrue(texts.contains(achievement.getDescription()));
        }
        assertTrue(texts.contains(NAME + ": 0 of 5 unlocked"));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: an earned achievement is not marked as locked")
    void earnedAchievementShown() {
        saveAchievements("COLLECTOR,DOUBLE_UP");
        List<String> texts = texts(labels(new AchievementScreen(game, null), "stage"));
        assertTrue(texts.contains("Collector"));
        assertTrue(texts.contains("Double Up"));
        assertTrue(texts.contains("Rush Hour (locked)"));
        assertTrue(texts.contains(NAME + ": 2 of 5 unlocked"));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: SPACE on the achievement screen goes back to the previous screen")
    void achievementsGoBack() {
        Screen previous = mock(Screen.class);
        AchievementScreen screen = new AchievementScreen(game, previous);
        game.setScreen(screen);
        screen.render(STEP);
        assertSame(screen, game.getScreen());
        press(Input.Keys.SPACE, screen, STEP);
        assertSame(previous, game.getScreen());
    }

    // ---------- AchievementIcons ----------

    @ParameterizedTest
    @ValueSource(booleans = {true, false})
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: an icon is loaded only if its image file exists")
    void iconLoadedIfPresent(boolean present) {
        FileHandle file = mock(FileHandle.class);
        when(file.exists()).thenReturn(present);
        Gdx.files = mock(Files.class);
        when(Gdx.files.internal(anyString())).thenReturn(file);
        AchievementIcons icons = new AchievementIcons();
        for (Achievement achievement : Achievement.values()) assertEquals(present, icons.get(achievement) != null);
    }

    // ---------- Notifications ----------

    @Test
    @Tag("FR_SCORE")
    @Tag("QR_APPEARANCE")
    @DisplayName("FR_SCORE: each score notification is drawn in its own box, stacked downwards")
    void scoreNotificationsStacked() {
        ScoreNotifications notifications = new ScoreNotifications(GooseUtil.getFont(Color.WHITE, 24));
        notifications.award("Shield used", 10);
        notifications.award("Heal used", 10);
        ShapeRenderer shapes = mock(ShapeRenderer.class);
        ArgumentCaptor<Float> bottoms = ArgumentCaptor.forClass(Float.class);
        notifications.drawBoxes(shapes, Color.BLACK, 1900f, 1000f);
        verify(shapes, times(2)).rect(anyFloat(), bottoms.capture(), anyFloat(), anyFloat());
        assertTrue(bottoms.getAllValues().get(1) < bottoms.getAllValues().get(0));
        notifications.drawText(batch, 1900f, 1000f);
        assertEquals(List.of("Shield used: +10", "Heal used: +10"), drawn);
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: a notification without an icon is drawn with its placeholder colour")
    void placeholderDrawn() {
        AchievementIcons icons = mock(AchievementIcons.class);
        BitmapFont font = GooseUtil.getFont(Color.WHITE, 24);
        AchievementNotifications notifications = new AchievementNotifications(font, icons);
        notifications.show(Achievement.COLLECTOR);
        ShapeRenderer shapes = mock(ShapeRenderer.class);
        notifications.drawBoxes(shapes, Color.BLACK, 1900f, 15f);
        notifications.drawText(batch, 1900f, 15f);
        verify(shapes).setColor(Achievement.COLLECTOR.getPlaceholderColour());
        assertEquals(List.of("Achievement unlocked: Collector"), drawn);
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: a notification with an icon draws the icon instead of the placeholder")
    void iconDrawn() {
        AchievementIcons icons = mock(AchievementIcons.class);
        Texture icon = mock(Texture.class);
        when(icons.get(Achievement.COLLECTOR)).thenReturn(icon);
        AchievementNotifications notifications = new AchievementNotifications(GooseUtil.getFont(Color.WHITE, 24), icons);
        notifications.show(Achievement.COLLECTOR);
        ShapeRenderer shapes = mock(ShapeRenderer.class);
        notifications.drawBoxes(shapes, Color.BLACK, 1900f, 15f);
        notifications.drawText(batch, 1900f, 15f);
        verify(shapes, never()).setColor(Achievement.COLLECTOR.getPlaceholderColour());
        verify(batch).draw(same(icon), anyFloat(), anyFloat(), anyFloat(), anyFloat());
    }
}
