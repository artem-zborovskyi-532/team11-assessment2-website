package io.github.goose_patrol;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.graphics.Texture;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class CollisionLimitTest {

    private Player player;

    @BeforeEach
    void setUp() {
        Gdx.input = mock(Input.class);
        player = new Player(0, 0, 20, 20, mock(Texture.class), 0.5f);
        player.reset(50, 50);
    }

    @AfterEach
    void tearDown() {
        Gdx.input = null;
    }

    private void collide(int times, float damage) {
        for (int i = 0; i < times; i++) {
            player.hit(damage);
            player.update(1f);
        }
    }

    // ---------- UR_LOSE / FR_COLLISION_LIMIT ----------

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_LIMIT")
    @DisplayName("FR_COLLISION_LIMIT: the player survives 9 goose collisions")
    void survivesNineGooseCollisions() {
        collide(9, 1.1f);
        assertEquals(9, player.getHits());
        assertEquals(GameRules.Outcome.PLAYING, GameRules.outcome(player.getHealth(), 100f));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_LIMIT")
    @DisplayName("FR_COLLISION_LIMIT: the 10th goose collision ends the game")
    void losesOnTenthGooseCollision() {
        collide(10, 1.1f);
        assertEquals(10, player.getHits());
        assertEquals(GameRules.Outcome.LOST, GameRules.outcome(player.getHealth(), 100f));
    }

    @Test
    @Tag("UR_LOSE")
    @Tag("FR_COLLISION_LIMIT")
    @DisplayName("FR_COLLISION_LIMIT: the player survives 4 long boi collisions and loses on the 5th")
    void losesOnFifthLongBoiCollision() {
        collide(4, 2f);
        assertEquals(GameRules.Outcome.PLAYING, GameRules.outcome(player.getHealth(), 100f));
        collide(1, 2f);
        assertEquals(GameRules.Outcome.LOST, GameRules.outcome(player.getHealth(), 100f));
    }
}