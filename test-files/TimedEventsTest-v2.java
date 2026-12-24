package io.github.goose_patrol;

import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.utils.Array;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.RepeatedTest;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Tests the migration, gosling, frenzy and honk events. Each event has a 2 second cooldown.
 * Texture construction is mocked, so no GL context is needed, and each mock is kept by file name.
 * The player's centre is at (505,5).
 */
@Tag("UR_EVENTS")
class TimedEventsTest {

    private static final float COOLDOWN = 2f;
    private static final float INTERVAL = 1f;
    private static final float DAMAGE_BUFF = 2f;
    private static final float BASE_DAMAGE = 1.1f;

    private final Map<String, Texture> textures = new HashMap<>();
    private MockedConstruction<Texture> textureConstruction;
    private Texture normal;
    private Texture flipped;
    private Player player;
    private Array<Goose> geese;
    private Array<GooseProjectile> flyingGeese;

    @BeforeEach
    void setUp() {
        normal = mock(Texture.class);
        flipped = mock(Texture.class);
        player = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        player.reset(505, 5);
        GameScreen.geese.clear();
        geese = new Array<>();
        flyingGeese = new Array<>();
        textureConstruction = mockConstruction(Texture.class, (texture, context) -> {
            when(texture.getWidth()).thenReturn(20);
            when(texture.getHeight()).thenReturn(10);
            textures.put((String) context.arguments().get(0), texture);
        });
    }

    @AfterEach
    void tearDown() {
        textureConstruction.close();
    }

    private MigrationEvent migration(float duration) {
        return new MigrationEvent(player, flyingGeese, COOLDOWN, duration, INTERVAL);
    }

    private FrenzyEvent frenzy(float duration) {
        return new FrenzyEvent(COOLDOWN, duration, INTERVAL, DAMAGE_BUFF, geese);
    }

    private Goose goose(String label) {
        return goose(label, 0);
    }

    private Goose goose(String label, float x) {
        Goose goose = new Goose(x, 0, 10f, 10f, normal, flipped, player, 0.5f, 10);
        goose.setLabel(label);
        geese.add(goose);
        return goose;
    }

    private void start(Event event) {
        event.tick(COOLDOWN);
        event.tick(0.1f);
    }

    private void end(Event event, float duration) {
        event.tick(duration);
        event.tick(0.1f);
    }

    private void assertDrawnWith(Texture expected, Goose goose) {
        Batch batch = mock(Batch.class);
        goose.draw(batch);
        verify(batch).draw(same(expected), anyFloat(), anyFloat(), anyFloat(), anyFloat());
    }

    // ---------- MigrationEvent ----------

    @Test
    @DisplayName("UR_EVENTS: no flying geese appear before the migration starts")
    void migrationWaitsForCooldown() {
        MigrationEvent event = migration(5f);
        event.tick(COOLDOWN);
        assertFalse(event.eventActive());
        assertEquals(0, flyingGeese.size);
    }

    @Test
    @DisplayName("UR_EVENTS: a migration adds one flying goose each time its interval passes")
    void migrationAddsGooseEachInterval() {
        MigrationEvent event = migration(5f);
        start(event);
        assertEquals(0, flyingGeese.size);
        event.tick(1f);
        assertEquals(1, flyingGeese.size);
        event.tick(0.5f);
        assertEquals(1, flyingGeese.size);
        event.tick(0.6f);
        assertEquals(2, flyingGeese.size);
    }

    @Test
    @DisplayName("UR_EVENTS: no flying geese are added after the migration ends")
    void migrationStopsAddingGeese() {
        MigrationEvent event = migration(1.5f);
        start(event);
        end(event, 1.5f);
        assertFalse(event.eventActive());
        int added = flyingGeese.size;
        event.tick(1.5f);
        assertEquals(added, flyingGeese.size);
    }

    @RepeatedTest(20)
    @DisplayName("UR_EVENTS: flying geese start 240 to 320 units from the player on each axis")
    void migrationSpawnDistance() {
        MigrationEvent event = migration(5f);
        start(event);
        event.tick(1f);
        GooseProjectile goose = flyingGeese.first();
        float distanceX = Math.abs(goose.getCenterX() - goose.getWidth() / 2f - player.getCenterX());
        float distanceY = Math.abs(goose.getCenterY() - goose.getHeight() / 2f - player.getCenterY());
        assertTrue(distanceX >= 239.9f && distanceX <= 320.1f, "x distance " + distanceX);
        assertTrue(distanceY >= 239.9f && distanceY <= 320.1f, "y distance " + distanceY);
    }

    // ---------- GoslingEvent ----------

    @Test
    @DisplayName("UR_EVENTS: the gosling swarm is active only between its cooldown and the end of its duration")
    void goslingSwarmActivePeriod() {
        GoslingEvent event = new GoslingEvent(COOLDOWN, 3f);
        event.tick(COOLDOWN);
        assertFalse(event.eventActive());
        event.tick(0.1f);
        assertTrue(event.eventActive());
        event.tick(2.5f);
        assertTrue(event.eventActive());
        end(event, 0.5f);
        assertFalse(event.eventActive());
    }

    // ---------- FrenzyEvent ----------

    @Test
    @DisplayName("UR_EVENTS: geese are unchanged before the frenzy starts")
    void frenzyWaitsForCooldown() {
        Goose goose = goose("goose");
        FrenzyEvent event = frenzy(5f);
        event.tick(COOLDOWN);
        assertEquals("goose", goose.getLabel());
        assertEquals(BASE_DAMAGE, goose.getDamage(), 1e-4f);
    }

    @Test
    @DisplayName("UR_EVENTS: a frenzy gives geese and goslings extra damage")
    void frenzyRaisesDamage() {
        Goose goose = goose("goose");
        Goose gosling = goose("gosling");
        FrenzyEvent event = frenzy(5f);
        start(event);
        event.tick(1f);
        assertEquals("buffGoose", goose.getLabel());
        assertEquals("buffGosling", gosling.getLabel());
        assertEquals(BASE_DAMAGE + DAMAGE_BUFF, goose.getDamage(), 1e-4f);
        assertEquals(BASE_DAMAGE + DAMAGE_BUFF, gosling.getDamage(), 1e-4f);
    }

    @Test
    @DisplayName("UR_EVENTS: a goose is given the extra damage only once in a frenzy")
    void frenzyDoesNotStack() {
        Goose goose = goose("goose");
        FrenzyEvent event = frenzy(5f);
        start(event);
        event.tick(1f);
        event.tick(1.1f);
        event.tick(1.1f);
        assertEquals(BASE_DAMAGE + DAMAGE_BUFF, goose.getDamage(), 1e-4f);
    }

    @Test
    @DisplayName("UR_EVENTS: a goose that arrives during a frenzy is affected at the next interval")
    void frenzyAffectsNewGeese() {
        FrenzyEvent event = frenzy(5f);
        start(event);
        event.tick(1f);
        Goose late = goose("goose");
        event.tick(1.1f);
        assertEquals(BASE_DAMAGE + DAMAGE_BUFF, late.getDamage(), 1e-4f);
    }

    @Test
    @DisplayName("UR_EVENTS: damage and labels return to normal when the frenzy ends")
    void frenzyRestoresGeese() {
        Goose goose = goose("goose");
        Goose gosling = goose("gosling");
        FrenzyEvent event = frenzy(3f);
        start(event);
        event.tick(1f);
        end(event, 2f);
        assertFalse(event.eventActive());
        assertEquals("goose", goose.getLabel());
        assertEquals("gosling", gosling.getLabel());
        assertEquals(BASE_DAMAGE, goose.getDamage(), 1e-4f);
        assertEquals(BASE_DAMAGE, gosling.getDamage(), 1e-4f);
    }

    @Test
    @DisplayName("UR_EVENTS: other kinds of goose are not affected by a frenzy")
    void frenzyIgnoresOtherLabels() {
        Goose other = goose("other");
        FrenzyEvent event = frenzy(3f);
        start(event);
        event.tick(1f);
        assertEquals("other", other.getLabel());
        assertEquals(BASE_DAMAGE, other.getDamage(), 1e-4f);
        end(event, 2f);
        assertEquals(BASE_DAMAGE, other.getDamage(), 1e-4f);
    }

    @Test
    @Tag("QR_APPEARANCE")
    @DisplayName("QR_APPEARANCE: geese moving right use frenzy textures during a frenzy and normal ones after it")
    void frenzyTexturesMovingRight() {
        Goose goose = goose("goose", 0);
        Goose gosling = goose("gosling", 0);
        goose.update(0.01f);
        gosling.update(0.01f);
        FrenzyEvent event = frenzy(3f);
        start(event);
        event.tick(1f);
        goose.update(0.01f);
        gosling.update(0.01f);
        assertDrawnWith(textures.get("goose_frenzy_flipped.png"), goose);
        assertDrawnWith(textures.get("gosling_frenzy_flipped.png"), gosling);
        end(event, 2f);
        goose.update(0.01f);
        gosling.update(0.01f);
        assertDrawnWith(textures.get("flipped_Goose.png"), goose);
        assertDrawnWith(textures.get("gosling_flipped.png"), gosling);
    }

    @Test
    @Tag("QR_APPEARANCE")
    @DisplayName("QR_APPEARANCE: geese moving left use frenzy textures during a frenzy and normal ones after it")
    void frenzyTexturesMovingLeft() {
        Goose goose = goose("goose", 1000);
        Goose gosling = goose("gosling", 1000);
        goose.update(0.01f);
        gosling.update(0.01f);
        FrenzyEvent event = frenzy(3f);
        start(event);
        event.tick(1f);
        goose.update(0.01f);
        gosling.update(0.01f);
        assertDrawnWith(textures.get("goose_frenzy.png"), goose);
        assertDrawnWith(textures.get("gosling_frenzy.png"), gosling);
        end(event, 2f);
        goose.update(0.01f);
        gosling.update(0.01f);
        assertDrawnWith(textures.get("Goose.png"), goose);
        assertDrawnWith(textures.get("gosling.png"), gosling);
    }

    @Test
    @DisplayName("Frenzy textures are loaded once, however many times the frenzy returns")
    void frenzyLoadsTexturesOnce() {
        FrenzyEvent event = frenzy(3f);
        start(event);
        int loaded = textureConstruction.constructed().size();
        end(event, 3f);
        start(event);
        assertTrue(event.eventActive());
        assertEquals(12, loaded);
        assertEquals(loaded, textureConstruction.constructed().size());
    }

    @Test
    @DisplayName("UR_EVENTS: a long boi deals extra damage during a frenzy and returns to normal after it")
    void frenzyAffectsLongBoi() {
        Goose longBoi = goose("longboi");
        FrenzyEvent event = frenzy(3f);
        start(event);
        event.tick(1f);
        assertEquals("longestboi", longBoi.getLabel());
        assertEquals(BASE_DAMAGE + DAMAGE_BUFF, longBoi.getDamage(), 1e-4f);
        end(event, 2f);
        assertEquals("longboi", longBoi.getLabel());
        assertEquals(BASE_DAMAGE, longBoi.getDamage(), 1e-4f);
    }

    @Test
    @Tag("QR_APPEARANCE")
    @DisplayName("QR_APPEARANCE: a long boi uses its frenzy textures during a frenzy and normal ones after it")
    void frenzyTexturesLongBoi() {
        Goose right = goose("longboi", 0);
        Goose left = goose("longboi", 1000);
        right.update(0.01f);
        left.update(0.01f);
        FrenzyEvent event = frenzy(3f);
        start(event);
        event.tick(1f);
        assertDrawnWith(textures.get("Long_Boi_Frenzy_Flipped.png"), right);
        assertDrawnWith(textures.get("Long_Boi_Frenzy.png"), left);
        end(event, 2f);
        assertDrawnWith(textures.get("flipped_Long_Boi.png"), right);
        assertDrawnWith(textures.get("Long_Boi.png"), left);
    }

    // ---------- Disposing of frenzy textures ----------

    @Test
    @DisplayName("A frenzy that never started can be disposed of")
    void disposeBeforeFrenzy() {
        assertDoesNotThrow(() -> frenzy(3f).dispose());
    }

    @Test
    @DisplayName("Every frenzy texture is disposed of after a frenzy")
    void disposeAfterFrenzy() {
        FrenzyEvent event = frenzy(3f);
        start(event);
        event.dispose();
        assertEquals(12, textures.size());
        for (Texture texture : textures.values()) verify(texture).dispose();
    }

    // ---------- HonkEvent ----------

    private HonkEvent honk(float duration) {
        return new HonkEvent(COOLDOWN, duration, INTERVAL, mock(Statue.class), geese);
    }

    @Test
    @DisplayName("UR_EVENTS: geese are not stunned before the horn sounds")
    void honkWaitsForCooldown() {
        Goose goose = goose("goose");
        HonkEvent event = honk(5f);
        event.tick(COOLDOWN);
        assertFalse(event.eventActive());
        assertFalse(goose.stunned);
    }

    @Test
    @DisplayName("UR_EVENTS: every goose is stunned by the horn, including one that arrives later")
    void honkStunsGeese() {
        Goose goose = goose("goose");
        Goose gosling = goose("gosling");
        HonkEvent event = honk(5f);
        start(event);
        event.tick(1f);
        assertTrue(event.eventActive());
        assertTrue(goose.stunned);
        assertTrue(gosling.stunned);
        Goose late = goose("goose");
        event.tick(1.1f);
        assertTrue(late.stunned);
    }

    @Test
    @DisplayName("UR_EVENTS: a stunned goose stands still and moves again after the horn stops")
    void stunnedGooseStandsStill() {
        Goose goose = goose("goose", 0);
        HonkEvent event = honk(3f);
        start(event);
        event.tick(1f);
        float x = goose.getCenterX();
        goose.update(1f);
        assertEquals(x, goose.getCenterX(), 1e-4f);
        end(event, 2f);
        assertFalse(event.eventActive());
        assertFalse(goose.stunned);
        goose.update(0.1f);
        assertTrue(goose.getCenterX() > x);
    }

    @Test
    @DisplayName("UR_EVENTS: a full goose still runs away while the horn sounds")
    void fullGooseIgnoresHonk() {
        Goose goose = goose("goose", 0);
        goose.runawaySequence();
        HonkEvent event = honk(3f);
        start(event);
        event.tick(1f);
        float x = goose.getCenterX();
        goose.update(0.1f);
        assertTrue(goose.getCenterX() < x);
    }

    @Test
    @DisplayName("UR_EVENTS: the horn stuns geese only once in a game")
    void honkHappensOnce() {
        Goose goose = goose("goose");
        HonkEvent event = honk(3f);
        start(event);
        event.tick(1f);
        end(event, 2f);
        start(event);
        event.tick(1f);
        assertFalse(event.eventActive());
        assertFalse(goose.stunned);
    }
}
