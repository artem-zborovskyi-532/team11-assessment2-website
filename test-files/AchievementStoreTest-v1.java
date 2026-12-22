package io.github.goose_patrol;

import com.badlogic.gdx.Preferences;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.EnumSet;
import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests for AchievementStore, which saves each player's achievements and win streak
 * so they are kept when the game is closed, and for the Achievement list itself.
 */
@Tag("UR_ACHIEVEMENTS")
class AchievementStoreTest {

    // ---------- Reading and writing ----------

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "  "})
    @DisplayName("UR_ACHIEVEMENTS: a player with nothing saved has no achievements")
    void nothingSaved(String saved) {
        assertTrue(AchievementStore.parse(saved).isEmpty());
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: saved achievements are read back")
    void parsesSaved() {
        assertEquals(EnumSet.of(Achievement.DOUBLE_UP, Achievement.COLLECTOR),
                AchievementStore.parse("DOUBLE_UP,COLLECTOR"));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: unknown saved names are ignored instead of stopping the game")
    void ignoresUnknown() {
        assertEquals(EnumSet.of(Achievement.HANDS_OFF), AchievementStore.parse("HANDS_OFF,FLYING_DUCK"));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: achievements are saved in a fixed order and read back unchanged")
    void formatRoundTrip() {
        EnumSet<Achievement> earned = EnumSet.of(Achievement.COLLECTOR, Achievement.BACK_TO_BACK);
        assertEquals("BACK_TO_BACK,COLLECTOR", AchievementStore.format(earned));
        assertEquals(earned, AchievementStore.parse(AchievementStore.format(earned)));
    }

    // ---------- Preferences ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: achievements and win streak are loaded from the player's saved entry")
    void loadsFromPreferences() {
        Preferences preferences = mock(Preferences.class);
        when(preferences.getString("amy", "")).thenReturn("DOUBLE_UP");
        when(preferences.getInteger("amy#streak", 0)).thenReturn(1);
        AchievementTracker tracker = AchievementStore.load(preferences, "amy");
        assertTrue(tracker.isEarned(Achievement.DOUBLE_UP));
        assertEquals(1, tracker.getWinStreak());
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: achievements and win streak are saved under the player's name and flushed to disk")
    void savesToPreferences() {
        Preferences preferences = mock(Preferences.class);
        AchievementTracker tracker = new AchievementTracker(EnumSet.of(Achievement.COLLECTOR), 0);
        tracker.startGame();
        tracker.gooseHit();
        tracker.gameEnded(true);
        AchievementStore.save(preferences, "amy", tracker);
        verify(preferences).putString("amy", "COLLECTOR");
        verify(preferences).putInteger("amy#streak", 1);
        verify(preferences).flush();
    }

    // ---------- Achievement list ----------

    @Test
    @DisplayName("UR_ACHIEVEMENTS: there are five achievements, each with a title, description, colour and icon path")
    void fiveComplete() {
        assertEquals(5, Achievement.values().length);
        for (Achievement achievement : Achievement.values()) {
            assertFalse(achievement.getTitle().isBlank());
            assertFalse(achievement.getDescription().isBlank());
            assertNotNull(achievement.getPlaceholderColour());
            assertTrue(achievement.getIconPath().endsWith(".png"));
        }
    }

    @Test
    @Tag("QR_COLOUR")
    @DisplayName("QR_COLOUR: each achievement has its own title and placeholder colour")
    void distinctTitlesAndColours() {
        Set<String> titles = new HashSet<>();
        Set<String> colours = new HashSet<>();
        for (Achievement achievement : Achievement.values()) {
            titles.add(achievement.getTitle());
            colours.add(achievement.getPlaceholderColour().toString());
        }
        assertEquals(5, titles.size());
        assertEquals(5, colours.size());
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: the notification shows the achievement's title")
    void notificationText() {
        assertEquals("Achievement unlocked: Double Up", AchievementNotifications.text(Achievement.DOUBLE_UP));
    }

    @Test
    @DisplayName("UR_ACHIEVEMENTS: a notification stays for 4 seconds, then disappears")
    void notificationExpires() {
        AchievementNotifications notifications = new AchievementNotifications(null, mock(AchievementIcons.class));
        notifications.show(Achievement.COLLECTOR);
        notifications.update(3.9f);
        assertEquals(1, notifications.getShown().size);
        notifications.update(0.2f);
        assertEquals(0, notifications.getShown().size);
    }
}
