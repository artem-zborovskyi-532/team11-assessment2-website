package io.github.goose_patrol;

import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.math.Vector2;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.Arrays;
import java.util.HashMap;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Tests the real GameScreen with its graphics mocked. Pickup spawning is held back in each test,
 * except where it is what is being tested, so that no pickup lands on the player by chance.
 */
class GameScreenTest extends ScreenTestSupport {

    private static final float STEP = 0.01f;
    private static final float WHOLE_GAME = 301f;

    private GameScreen screen;

    @BeforeEach
    void setUp() {
        screen = open();
    }

    private GameScreen open() {
        GameScreen opened = new GameScreen(game);
        game.setScreen(opened);
        setField(opened, "timeSinceItemSpawn", 1000f);
        return opened;
    }

    private void play(float delta) {
        drawn.clear();
        screen.render(delta);
    }

    private void unpause() {
        screen.GamePause();
    }

    private void lose() {
        screen.player.hit(1000f);
        play(STEP);
    }

    private void addPickup(String name) {
        GameScreen.floorItems.add(new PickUpItem(screen.player.getCenterX() - 12.5f, screen.player.getCenterY() - 12.5f,
                name, mock(Texture.class), screen.player));
    }

    private Goose addGoose(float x, float y) {
        Goose goose = new Goose(x, y, 10f, 10f, mock(Texture.class), mock(Texture.class), screen.player, 0.5f, 10);
        GameScreen.geese.add(goose);
        return goose;
    }

    private void addSeed(float x, float y) {
        GameScreen.seeds.add(new SeedProjectile(x, y, 10f, 10f, mock(Texture.class), 0.5f, new Vector2(1, 0), screen.player));
    }

    private void breakStatue() {
        smash(screen.statue);
    }

    private void smash(Statue object) {
        for (int i = 0; i < 3; i++) {
            object.hit();
            play(0.6f);
        }
    }

    private Statue trigger(String name) {
        switch (name) {
            case "snowflake": return screen.snowflake;
            case "nest": return screen.nest;
            case "horn": return screen.horn;
            default: return screen.berries;
        }
    }

    private Event eventOf(String name) {
        switch (name) {
            case "snowflake": return screen.migration;
            case "nest": return screen.goslings;
            case "horn": return screen.honk;
            default: return screen.frenzy;
        }
    }

    // ---------- Pausing ----------

    @Test
    @Tag("FR_START_PAUSED")
    @DisplayName("FR_START_PAUSED: the game opens paused with the timer at 5:00")
    void opensPaused() {
        play(1f);
        assertTrue(isDrawn("PAUSED"));
        assertTrue(isDrawn("5:00"));
        assertEquals(0, screen.elapsed_T);
    }

    @ParameterizedTest
    @ValueSource(ints = {Input.Keys.ESCAPE, Input.Keys.Q})
    @Tag("FR_PAUSE_TOGGLE")
    @DisplayName("FR_PAUSE_TOGGLE: Esc and Q resume and pause the game")
    void pauseKeys(int key) {
        press(key, screen, 1f);
        assertEquals(1, screen.elapsed_T);
        play(STEP);
        assertFalse(isDrawn("PAUSED"));
        press(key, screen, 1f);
        play(1f);
        assertTrue(isDrawn("PAUSED"));
        assertEquals(1, screen.elapsed_T);
    }

    @Test
    @Tag("FR_PAUSE_FREEZE")
    @DisplayName("FR_PAUSE_FREEZE: geese, seeds, items and the timer all stop while paused")
    void pauseFreezesEverything() {
        unpause();
        Goose goose = addGoose(100f, 100f);
        addSeed(screen.player.getX() + 40f, screen.player.getY());
        press(Input.Keys.NUM_1, screen, STEP);
        unpause();
        float gooseX = goose.getX();
        float seedX = GameScreen.seeds.first().getX();
        float cooldown = screen.shield.cooldownLeft;
        play(1f);
        assertEquals(gooseX, goose.getX());
        assertEquals(seedX, GameScreen.seeds.first().getX());
        assertEquals(cooldown, screen.shield.cooldownLeft);
        assertTrue(isDrawn("5:00"));
        unpause();
        play(STEP);
        assertNotEquals(gooseX, goose.getX());
    }

    @Test
    @Tag("FR_PAUSE_TOGGLE")
    @DisplayName("FR_PAUSE_TOGGLE: minimising the window pauses the game")
    void minimisingPauses() {
        unpause();
        screen.pause();
        play(1f);
        assertEquals(0, screen.elapsed_T);
    }

    // ---------- Timer and end of game ----------

    @Test
    @Tag("FR_TIMER_DISPLAY")
    @DisplayName("FR_TIMER_DISPLAY: the timer on screen counts down as the game is played")
    void timerCountsDown() {
        unpause();
        play(1f);
        assertTrue(isDrawn("4:59"));
        play(1f);
        assertTrue(isDrawn("4:58"));
    }

    @Test
    @Tag("FR_WIN")
    @DisplayName("FR_WIN: surviving until the timer runs out shows the win screen")
    void winScreen() {
        unpause();
        play(WHOLE_GAME);
        assertTrue(isDrawn("YOU WIN!"));
        assertTrue(isDrawn("0:00"));
        assertFalse(isDrawn("GAME OVER"));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("UR_LOSE: losing all health shows the lose screen with the number of hits")
    void loseScreen() {
        unpause();
        lose();
        assertTrue(isDrawn("GAME OVER"));
        assertTrue(isDrawn("caught you 1 times"));
        assertFalse(isDrawn("YOU WIN!"));
    }

    @Test
    @Tag("UR_LOSE")
    @DisplayName("UR_LOSE: nothing moves after the game has ended")
    void endedGameStops() {
        unpause();
        lose();
        long time = screen.elapsed_T;
        play(5f);
        assertEquals(time, screen.elapsed_T);
    }

    @Test
    @DisplayName("R starts a new game after the game has ended")
    void restartKey() {
        unpause();
        lose();
        press(Input.Keys.R, screen, STEP);
        assertInstanceOf(GameScreen.class, game.getScreen());
        assertNotSame(screen, game.getScreen());
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: L opens the leaderboard after the game has ended")
    void leaderboardKey() {
        unpause();
        lose();
        press(Input.Keys.L, screen, STEP);
        assertInstanceOf(LeaderboardScreen.class, game.getScreen());
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: A opens the achievements after the game has ended")
    void achievementsKey() {
        unpause();
        lose();
        press(Input.Keys.A, screen, STEP);
        assertInstanceOf(AchievementScreen.class, game.getScreen());
    }

    private void openAndGoBack(int key) {
        press(key, screen, STEP);
        assertNotSame(screen, game.getScreen());
        press(Input.Keys.SPACE, game.getScreen(), STEP);
        assertSame(screen, game.getScreen());
        play(STEP);
    }

    @ParameterizedTest
    @ValueSource(ints = {Input.Keys.L, Input.Keys.A})
    @DisplayName("SPACE on the leaderboard and achievements goes back to the lose screen, with the score and counts kept")
    void backToLoseScreen(int key) {
        unpause();
        press(Input.Keys.NUM_2, screen, STEP);
        lose();
        int score = game.getScore();
        assertTrue(score > 0);
        openAndGoBack(key);
        assertTrue(isDrawn("GAME OVER"));
        assertTrue(isDrawn("Press R to play again"));
        assertTrue(isDrawn("Items used: 1"));
        assertEquals(score, game.getScore());
    }

    @ParameterizedTest
    @ValueSource(ints = {Input.Keys.L, Input.Keys.A})
    @DisplayName("SPACE on the leaderboard and achievements goes back to the win screen")
    void backToWinScreen(int key) {
        unpause();
        play(WHOLE_GAME);
        openAndGoBack(key);
        assertTrue(isDrawn("YOU WIN!"));
        assertTrue(isDrawn("0:00"));
    }

    @Test
    @DisplayName("The leaderboard and achievements can be opened one after the other, and the score is saved once")
    void bothOpenedThenRestart() {
        unpause();
        press(Input.Keys.NUM_2, screen, STEP);
        lose();
        String scores = (String) saved.get("Leaderboard").get(NAME);
        openAndGoBack(Input.Keys.L);
        openAndGoBack(Input.Keys.A);
        openAndGoBack(Input.Keys.L);
        assertEquals(scores, saved.get("Leaderboard").get(NAME));
        press(Input.Keys.R, screen, STEP);
        assertInstanceOf(GameScreen.class, game.getScreen());
        assertNotSame(screen, game.getScreen());
        assertEquals(0, game.getScore());
    }

    @ParameterizedTest
    @ValueSource(ints = {Input.Keys.R, Input.Keys.L, Input.Keys.A})
    @DisplayName("R, L and A do not leave the game while it is being played")
    void endKeysIgnoredDuringGame(int key) {
        unpause();
        press(key, screen, STEP);
        assertSame(screen, game.getScreen());
    }

    // ---------- New game ----------

    @Test
    @DisplayName("A new game starts with no geese, pickups, seeds, score or counts from the last one")
    void newGameIsClean() {
        unpause();
        addGoose(100f, 100f);
        addPickup("Heal");
        play(STEP);
        press(Input.Keys.NUM_1, screen, STEP);
        addPickup("Heal");
        addSeed(100f, 100f);
        assertTrue(game.getScore() > 0);
        screen = open();
        play(STEP);
        assertEquals(0, GameScreen.geese.size);
        assertEquals(0, GameScreen.floorItems.size);
        assertEquals(0, GameScreen.seeds.size);
        assertEquals(0, game.getScore());
        assertTrue(isDrawn("Items used: 0 Events found: 0"));
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: a revive can appear again in a new game")
    void reviveReturnsInNewGame() {
        PickUpItem.possibleItems = new String[]{"Heal"};
        screen = open();
        assertTrue(Arrays.asList(PickUpItem.possibleItems).contains("Revive"));
    }

    // ---------- Items and score ----------

    @Test
    @Tag("FR_ITEM_USE")
    @Tag("FR_ITEM_COUNTER")
    @Tag("FR_SCORE")
    @DisplayName("FR_ITEM_USE: keys 1 to 5 each use an item, which is counted and scored on screen")
    void itemKeys() {
        unpause();
        for (int key = Input.Keys.NUM_1; key <= Input.Keys.NUM_5; key++) press(key, screen, STEP);
        play(STEP);
        assertTrue(isDrawn("Items used: 5"));
        assertEquals(5 * InitialItem.USE_POINTS, game.getScore());
        assertTrue(isDrawn("Score: 50"));
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: using the shield on low health scores the smart use bonus and shows it")
    void smartUse() {
        unpause();
        screen.player.hit(8f);
        press(Input.Keys.NUM_1, screen, STEP);
        assertEquals(InitialItem.USE_POINTS + InitialItem.SMART_USE_POINTS, game.getScore());
        play(STEP);
        assertTrue(isDrawn("+" + InitialItem.USE_POINTS));
        assertTrue(isDrawn("+" + InitialItem.SMART_USE_POINTS));
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: filling a goose adds its points once")
    void fedGooseScores() {
        unpause();
        Goose goose = addGoose(100f, 100f);
        goose.increaseFullness(goose.getMaxFullness());
        play(STEP);
        play(STEP);
        assertEquals(10, game.getScore());
        assertTrue(goose.Full);
    }

    // ---------- Pickups ----------

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @DisplayName("UR_FLOOR_ITEMS: a pickup appears on the map once play begins")
    void pickupAppears() {
        setField(screen, "timeSinceItemSpawn", 0f);
        assertEquals(0, GameScreen.floorItems.size);
        unpause();
        play(STEP);
        int collected = isDrawn("Items used: 1") ? 1 : 0;
        assertEquals(1, GameScreen.floorItems.size + collected);
    }

    @Test
    @Tag("UR_FLOOR_ITEMS")
    @Tag("FR_ITEM_COUNTER")
    @Tag("QR_APPEARANCE")
    @DisplayName("UR_FLOOR_ITEMS: walking over a pickup removes it, counts it and shows the change")
    void pickupCollected() {
        unpause();
        addPickup("BonusDmg");
        play(STEP);
        assertEquals(0, GameScreen.floorItems.size);
        assertEquals(1.1f, screen.player.getDamageBoost(), 1e-4f);
        assertTrue(isDrawn("Items used: 1"));
        assertTrue(isDrawn("Bonus damage: +0.1 damage"));
    }

    // ---------- Shooting ----------

    @Test
    @DisplayName("Holding the left button shoots one seed per cooldown")
    void shootingCooldown() {
        unpause();
        when(input.isButtonPressed(Input.Buttons.LEFT)).thenReturn(true);
        play(STEP);
        play(STEP);
        assertEquals(1, GameScreen.seeds.size);
        play(0.2f);
        assertEquals(2, GameScreen.seeds.size);
    }

    @Test
    @Tag("FR_ITEM_EFFECT")
    @DisplayName("FR_ITEM_EFFECT: multi-shot shoots three seeds at once")
    void multiShot() {
        unpause();
        screen.player.setMultiShot(3f);
        when(input.isButtonPressed(Input.Buttons.LEFT)).thenReturn(true);
        play(STEP);
        assertEquals(3, GameScreen.seeds.size);
    }

    @Test
    @DisplayName("Seeds more than 200 units from the player are removed")
    void distantSeedsRemoved() {
        unpause();
        addSeed(screen.player.getX() + 300f, screen.player.getY());
        play(STEP);
        assertEquals(0, GameScreen.seeds.size);
    }

    // ---------- Geese and the map ----------

    @Test
    @Tag("FR_GEESE_APPROACH")
    @DisplayName("FR_GEESE_APPROACH: geese appear only after the 5 second grace period")
    void geeseAfterGrace() {
        unpause();
        play(4.9f);
        assertEquals(0, GameScreen.geese.size);
        play(0.2f);
        assertTrue(GameScreen.geese.size == 1 || GameScreen.geese.size == 2);
    }

    @Test
    @Tag("FR_COLLISION_COUNT")
    @DisplayName("FR_COLLISION_COUNT: a goose touching the player takes health")
    void gooseHitsPlayer() {
        unpause();
        addGoose(screen.player.getCenterX() - 5f, screen.player.getCenterY() - 5f);
        play(STEP);
        assertEquals(1, screen.player.getHits());
        assertTrue(screen.player.getHealth() < screen.player.MAX_HEALTH);
    }

    @Test
    @Tag("FR_MAP_LIMITS")
    @DisplayName("FR_MAP_LIMITS: the player cannot leave the map")
    void staysOnMap() {
        unpause();
        when(input.isKeyPressed(Input.Keys.LEFT)).thenReturn(true);
        play(4f);
        play(STEP);
        assertTrue(screen.player.getCenterX() >= 0f);
        when(input.isKeyPressed(Input.Keys.LEFT)).thenReturn(false);
        when(input.isKeyPressed(Input.Keys.RIGHT)).thenReturn(true);
        play(30f);
        assertTrue(screen.player.getCenterX() <= GameScreen.SCREEN_WIDTH);
    }

    @Test
    @Tag("FR_MAP_LIMITS")
    @DisplayName("FR_MAP_LIMITS: the player cannot walk through the statue")
    void cannotWalkThroughStatue() {
        unpause();
        screen.player.reset(screen.statue.getCenterX() - 60f, screen.statue.getCenterY());
        when(input.isKeyPressed(Input.Keys.RIGHT)).thenReturn(true);
        for (int i = 0; i < 240; i++) screen.render(1 / 60f);
        assertTrue(screen.player.getCenterX() < screen.statue.getCenterX());
    }

    // ---------- Events ----------

    @Test
    @Tag("UR_EVENTS")
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("UR_EVENTS: breaking the statue is counted once and releases a long boi")
    void statueReleasesLongBoi() {
        unpause();
        breakStatue();
        play(STEP);
        play(STEP);
        assertTrue(screen.statue.isBroken());
        assertEquals(1, GameScreen.geese.size);
        assertEquals(2f, GameScreen.geese.first().getDamage());
        assertTrue(isDrawn("Events found: 1"));
    }

    @Test
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: a seed landing on the statue damages it")
    void seedHitsStatue() {
        unpause();
        screen.player.reset(screen.statue.getCenterX() - 150f, screen.statue.getCenterY());
        for (int i = 0; i < 3; i++) {
            GameScreen.seeds.clear();
            addSeed(screen.statue.getCenterX() - 5f, screen.statue.getCenterY() - 5f);
            play(0.6f);
        }
        GameScreen.seeds.clear();
        play(STEP);
        assertTrue(screen.statue.isBroken());
    }

    @Test
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: goslings arrive in a group of nine or ten during the gosling swarm")
    void goslingsArrive() {
        unpause();
        smash(screen.nest);
        play(5f);
        assertTrue(GameScreen.geese.size == 9 || GameScreen.geese.size == 10, "size " + GameScreen.geese.size);
        for (Goose gosling : GameScreen.geese) assertEquals("gosling", gosling.getLabel());
        assertTrue(isDrawn("shoal of goslings"));
    }

    @Test
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: goslings fill up at 4 and a long boi at 20, while other geese still fill up at 7")
    void eachKindHasItsOwnFullness() {
        unpause();
        Goose before = addGoose(100f, 100f);
        breakStatue();
        play(STEP);
        smash(screen.nest);
        play(5f);
        Goose after = addGoose(100f, 600f);
        assertEquals(7f, before.getMaxFullness());
        assertEquals(7f, after.getMaxFullness());
        assertEquals(20f, GameScreen.geese.get(1).getMaxFullness());
        int goslings = 0;
        for (Goose goose : GameScreen.geese) {
            if (!goose.getLabel().equals("gosling")) continue;
            goslings++;
            assertEquals(4f, goose.getMaxFullness());
        }
        assertTrue(goslings >= 9);
    }

    @Test
    @Tag("FR_SCORE")
    @DisplayName("FR_SCORE: after a long boi has appeared, an ordinary goose still scores once it is fed to 7")
    void gooseScoresAfterLongBoi() {
        unpause();
        breakStatue();
        play(STEP);
        Goose goose = addGoose(100f, 100f);
        goose.increaseFullness(7f);
        play(STEP);
        assertTrue(goose.Full);
        assertFalse(GameScreen.geese.first().Full);
        assertEquals(10, game.getScore());
    }

    @Test
    @Tag("UR_EVENTS")
    @Tag("QR_APPEARANCE")
    @DisplayName("UR_EVENTS: each event is announced on screen with a description of what it does")
    void eventsAnnounced() {
        unpause();
        play(STEP);
        assertFalse(isDrawn("migrating"));
        assertFalse(isDrawn("FRENZY"));
        smash(screen.snowflake);
        smash(screen.berries);
        play(STEP);
        assertTrue(isDrawn("The geese are migrating"));
        assertTrue(isDrawn("Seeds can't stop them"));
        assertTrue(isDrawn("FRENZY!!!"));
        assertTrue(isDrawn("extra damage until the frenzy ends"));
        assertTrue(isDrawn("Events found: 2"));
    }

    @Test
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: flying geese that have left the area are removed")
    void distantFlyingGeeseRemoved() {
        unpause();
        GameScreen.migratingGeese.add(new GooseProjectile(screen.player.getX() + 600f, 0f, 10f, 10f, screen.player,
                mock(Texture.class), mock(Texture.class), 0.3f));
        play(STEP);
        play(STEP);
        assertEquals(0, GameScreen.migratingGeese.size);
    }

    // ---------- Event triggers ----------

    @Test
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: no event starts while the snowflake, nest, berry pile and horn are unbroken")
    void eventsWaitForTriggers() {
        unpause();
        for (int i = 0; i < 100; i++) {
            play(1f);
            GameScreen.geese.clear();
        }
        assertEquals(100, screen.elapsed_T);
        assertFalse(screen.migration.eventActive());
        assertFalse(screen.goslings.eventActive());
        assertFalse(screen.frenzy.eventActive());
        assertFalse(screen.honk.eventActive());
        assertTrue(isDrawn("Events found: 0"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"snowflake", "nest", "berries", "horn"})
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: breaking the snowflake, nest, berry pile or horn starts only its own event")
    void triggerStartsItsEvent(String name) {
        unpause();
        smash(trigger(name));
        play(STEP);
        for (String other : new String[]{"snowflake", "nest", "berries", "horn"}) {
            assertEquals(other.equals(name), trigger(other).isBroken());
            assertEquals(other.equals(name), eventOf(other).eventActive());
        }
    }

    @ParameterizedTest
    @ValueSource(strings = {"snowflake", "nest", "berries", "horn"})
    @Tag("UR_EVENTS")
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("FR_EVENT_COUNTER: each trigger is counted once, and only the horn event does not come back")
    void triggerCountedOnce(String name) {
        unpause();
        smash(trigger(name));
        play(STEP);
        play(STEP);
        assertTrue(isDrawn("Events found: 1"));
        Event event = eventOf(name);
        event.tick(1000f);
        event.tick(STEP);
        assertFalse(event.eventActive());
        event.tick(1000f);
        event.tick(STEP);
        assertEquals(!name.equals("horn"), event.eventActive());
        play(STEP);
        assertTrue(isDrawn("Events found: 1"));
    }

    @ParameterizedTest
    @ValueSource(strings = {"snowflake", "nest", "berries", "horn"})
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: three seeds break the snowflake, nest, berry pile or horn, and two do not")
    void seedsBreakTrigger(String name) {
        unpause();
        Statue target = trigger(name);
        screen.player.reset(target.getCenterX() - 80f, target.getCenterY() + 100f);
        for (int i = 0; i < 3; i++) {
            assertFalse(target.isBroken());
            GameScreen.seeds.clear();
            addSeed(target.getCenterX() - 5f, target.getCenterY() - 5f);
            play(0.6f);
        }
        GameScreen.seeds.clear();
        play(STEP);
        assertTrue(target.isBroken());
    }

    @ParameterizedTest
    @ValueSource(strings = {"snowflake", "nest", "berries", "horn"})
    @Tag("FR_MAP_LIMITS")
    @DisplayName("FR_MAP_LIMITS: the player cannot walk through the snowflake, nest, berry pile or horn")
    void cannotWalkThroughTrigger(String name) {
        unpause();
        Statue target = trigger(name);
        screen.player.reset(target.getCenterX() - 60f, target.getCenterY());
        when(input.isKeyPressed(Input.Keys.RIGHT)).thenReturn(true);
        for (int i = 0; i < 240; i++) screen.render(1 / 60f);
        assertTrue(screen.player.getCenterX() < target.getCenterX());
    }

    @ParameterizedTest
    @ValueSource(strings = {"snowflake", "nest", "berries", "horn"})
    @Tag("FR_MAP_LIMITS")
    @DisplayName("FR_MAP_LIMITS: geese cannot walk through the snowflake, nest, berry pile or horn")
    void geeseCannotWalkThroughTrigger(String name) {
        unpause();
        Statue target = trigger(name);
        screen.player.reset(target.getCenterX() - 100f, target.getCenterY());
        Goose goose = addGoose(target.getCenterX() + 60f, target.getCenterY() - 5f);
        for (int i = 0; i < 240; i++) screen.render(1 / 60f);
        assertTrue(goose.getCenterX() > target.getCenterX());
    }

    @Test
    @Tag("UR_EVENTS")
    @DisplayName("UR_EVENTS: the horn stops geese for 15 seconds and is announced while it lasts")
    void hornStunsGeese() {
        unpause();
        screen.player.reset(1000f, 600f);
        smash(screen.horn);
        GameScreen.geese.clear();
        Goose goose = addGoose(700f, 600f);
        play(0.25f);
        assertTrue(goose.stunned);
        assertTrue(isDrawn("The Geese are stunned!"));
        float x = goose.getCenterX();
        for (int i = 0; i < 14; i++) play(1f);
        assertEquals(x, goose.getCenterX(), 0.01f);
        for (int i = 0; i < 2; i++) play(1f);
        assertFalse(goose.stunned);
        assertFalse(isDrawn("The Geese are stunned!"));
        assertTrue(goose.getCenterX() > x);
    }

    @Test
    @DisplayName("R starts a new game with unbroken triggers after a game with a frenzy")
    void restartAfterFrenzy() {
        unpause();
        smash(screen.berries);
        play(STEP);
        assertTrue(screen.frenzy.eventActive());
        lose();
        press(Input.Keys.R, screen, STEP);
        assertNotSame(screen, game.getScreen());
        screen = (GameScreen) game.getScreen();
        assertFalse(screen.berries.isBroken());
        assertFalse(screen.frenzy.eventActive());
    }

    // ---------- Leaderboard ----------

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: the score is added to the player's saved scores when the game ends")
    void scoreSaved() {
        saved.computeIfAbsent("Leaderboard", key -> new HashMap<>()).put(NAME, "120,40");
        unpause();
        game.changeScore(90);
        lose();
        assertEquals("120,90,40", saved.get("Leaderboard").get(NAME));
    }

    @Test
    @Tag("UR_LEADERBOARD")
    @DisplayName("UR_LEADERBOARD: unreadable saved scores are replaced instead of stopping the game")
    void unreadableScoresReplaced() {
        saved.computeIfAbsent("Leaderboard", key -> new HashMap<>()).put(NAME, "abc");
        unpause();
        game.changeScore(30);
        lose();
        assertEquals("30", saved.get("Leaderboard").get(NAME));
    }

    // ---------- Achievements ----------

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: Collector is announced and saved at the 20th pickup, not the 19th")
    void collector() {
        unpause();
        for (int i = 0; i < 19; i++) {
            addPickup("Heal");
            play(STEP);
        }
        assertFalse(isDrawn("Achievement unlocked"));
        addPickup("Heal");
        play(STEP);
        assertTrue(isDrawn("Achievement unlocked: Collector"));
        assertEquals("COLLECTOR", saved.get("Achievements").get(NAME));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: Rush Hour is announced after filling 15 geese together")
    void rushHour() {
        unpause();
        for (int i = 0; i < 15; i++) addGoose(20f + 40f * i, 20f).increaseFullness(7f);
        play(STEP);
        assertTrue(isDrawn("Achievement unlocked: Rush Hour"));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @Tag("FR_EVENT_COUNTER")
    @DisplayName("UR_ACHIEVEMENTS: using the shield and heal together is counted as an event and unlocks Double Up")
    void doubleUp() {
        unpause();
        press(Input.Keys.NUM_1, screen, STEP);
        press(Input.Keys.NUM_3, screen, STEP);
        play(STEP);
        assertTrue(isDrawn("Achievement unlocked: Double Up"));
        assertTrue(isDrawn("Events found: 1"));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: Hands Off is unlocked by winning without hitting a goose")
    void handsOff() {
        unpause();
        play(WHOLE_GAME);
        assertTrue(isDrawn("Achievement unlocked: Hands Off"));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: Hands Off is not unlocked once a seed has hit a goose")
    void handsOffLost() {
        unpause();
        Goose goose = addGoose(screen.player.getX() + 100f, screen.player.getY());
        addSeed(goose.getX(), goose.getY());
        play(STEP);
        assertTrue(goose.getFullness() > 0);
        GameScreen.geese.clear();
        play(WHOLE_GAME);
        assertTrue(isDrawn("YOU WIN!"));
        assertFalse(isDrawn("Hands Off"));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: Back to Back is unlocked by a second win in a row")
    void backToBack() {
        unpause();
        play(WHOLE_GAME);
        assertFalse(isDrawn("Back to Back"));
        screen = open();
        unpause();
        play(WHOLE_GAME);
        assertTrue(isDrawn("Achievement unlocked: Back to Back"));
    }

    @Test
    @Tag("UR_ACHIEVEMENTS")
    @DisplayName("UR_ACHIEVEMENTS: a loss between two wins does not unlock Back to Back")
    void streakBrokenByLoss() {
        unpause();
        play(WHOLE_GAME);
        screen = open();
        unpause();
        lose();
        screen = open();
        unpause();
        play(WHOLE_GAME);
        assertFalse(isDrawn("Back to Back"));
    }
}
