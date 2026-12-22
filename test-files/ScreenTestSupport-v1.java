package io.github.goose_patrol;

import com.badlogic.gdx.Application;
import com.badlogic.gdx.Files;
import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Graphics;
import com.badlogic.gdx.Input;
import com.badlogic.gdx.Preferences;
import com.badlogic.gdx.Screen;
import com.badlogic.gdx.backends.headless.HeadlessFiles;
import com.badlogic.gdx.graphics.Color;
import com.badlogic.gdx.graphics.GL20;
import com.badlogic.gdx.graphics.Pixmap;
import com.badlogic.gdx.graphics.Texture;
import com.badlogic.gdx.graphics.g2d.Batch;
import com.badlogic.gdx.graphics.g2d.BitmapFont;
import com.badlogic.gdx.graphics.g2d.GlyphLayout;
import com.badlogic.gdx.graphics.g2d.SpriteBatch;
import com.badlogic.gdx.graphics.glutils.ShapeRenderer;
import com.badlogic.gdx.math.Matrix4;
import com.badlogic.gdx.scenes.scene2d.Actor;
import com.badlogic.gdx.scenes.scene2d.Group;
import com.badlogic.gdx.scenes.scene2d.Stage;
import com.badlogic.gdx.scenes.scene2d.ui.Label;
import com.badlogic.gdx.utils.GdxNativesLoader;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

/**
 * Runs the real screens without a window. Only the graphics classes are mocked: textures, shapes, batches and OpenGL.
 * Text is laid out with a real font that records what is drawn, and preferences are kept in memory.
 */
abstract class ScreenTestSupport {

    protected static final int WIDTH = 1920;
    protected static final int HEIGHT = 1080;
    protected static final String NAME = "Sam";

    protected final List<String> drawn = new ArrayList<>();
    protected final Map<String, Map<String, Object>> saved = new HashMap<>();
    protected Input input;
    protected Batch batch;
    protected MainGame game;

    private final List<AutoCloseable> mocks = new ArrayList<>();
    private Application previousApp;
    private Graphics previousGraphics;
    private Input previousInput;
    private Files previousFiles;
    private GL20 previousGl;
    private GL20 previousGl20;

    private class RecordingFont extends BitmapFont {
        @Override
        public void draw(Batch batch, GlyphLayout layout, float x, float y) {
            StringBuilder text = new StringBuilder();
            for (GlyphLayout.GlyphRun run : layout.runs) {
                if (text.length() > 0) text.append(' ');
                for (Glyph glyph : run.glyphs) text.append((char) glyph.id);
            }
            drawn.add(text.toString());
        }

        @Override
        public GlyphLayout draw(Batch batch, CharSequence text, float x, float y) {
            drawn.add(text.toString());
            return null;
        }
    }

    // ---------- Set-up ----------

    @BeforeEach
    void setUpScreens() {
        GdxNativesLoader.load();
        previousApp = Gdx.app;
        previousGraphics = Gdx.graphics;
        previousInput = Gdx.input;
        previousFiles = Gdx.files;
        previousGl = Gdx.gl;
        previousGl20 = Gdx.gl20;

        input = mock(Input.class);
        Gdx.input = input;
        Gdx.gl = Gdx.gl20 = mock(GL20.class);
        Gdx.files = new HeadlessFiles();
        Gdx.graphics = mock(Graphics.class);
        when(Gdx.graphics.getWidth()).thenReturn(WIDTH);
        when(Gdx.graphics.getHeight()).thenReturn(HEIGHT);
        when(Gdx.graphics.getBackBufferWidth()).thenReturn(WIDTH);
        when(Gdx.graphics.getBackBufferHeight()).thenReturn(HEIGHT);
        Gdx.app = mock(Application.class);
        when(Gdx.app.getPreferences(anyString())).thenAnswer(call -> preferences(call.getArgument(0)));

        mocks.add(mockConstruction(Texture.class, (texture, context) -> {
            when(texture.getWidth()).thenReturn(100);
            when(texture.getHeight()).thenReturn(100);
        }));
        mocks.add(mockConstruction(Pixmap.class));
        mocks.add(mockConstruction(ShapeRenderer.class));
        mocks.add(mockConstruction(SpriteBatch.class, (spriteBatch, context) -> stubMatrices(spriteBatch)));
        MockedStatic<GooseUtil> util = mockStatic(GooseUtil.class, CALLS_REAL_METHODS);
        util.when(() -> GooseUtil.getFont(any(), anyInt())).thenAnswer(call -> new RecordingFont());
        mocks.add(util);

        batch = mock(Batch.class);
        stubMatrices(batch);
        game = new MainGame();
        setField(game, "batch", batch);
        setField(game, "skin", UISkin.create());
        game.setPlayer(NAME);
    }

    @AfterEach
    void tearDownScreens() throws Exception {
        for (AutoCloseable mock : mocks) mock.close();
        GameScreen.geese.clear();
        GameScreen.migratingGeese.clear();
        GameScreen.floorItems.clear();
        GameScreen.seeds.clear();
        GameScreen.inventory.clear();
        PickUpItem.resetPossibleItems();
        Gdx.app = previousApp;
        Gdx.graphics = previousGraphics;
        Gdx.input = previousInput;
        Gdx.files = previousFiles;
        Gdx.gl = previousGl;
        Gdx.gl20 = previousGl20;
    }

    private static void stubMatrices(Batch target) {
        when(target.getProjectionMatrix()).thenReturn(new Matrix4());
        when(target.getTransformMatrix()).thenReturn(new Matrix4());
        when(target.getColor()).thenReturn(new Color());
    }

    private Preferences preferences(String name) {
        Map<String, Object> values = saved.computeIfAbsent(name, key -> new HashMap<>());
        Preferences preferences = mock(Preferences.class);
        when(preferences.getString(anyString(), anyString()))
                .thenAnswer(call -> values.getOrDefault(call.<String>getArgument(0), call.getArgument(1)));
        when(preferences.getInteger(anyString(), anyInt()))
                .thenAnswer(call -> values.getOrDefault(call.<String>getArgument(0), call.getArgument(1)));
        when(preferences.putString(anyString(), anyString())).thenAnswer(call -> {
            values.put(call.getArgument(0), call.getArgument(1));
            return preferences;
        });
        when(preferences.putInteger(anyString(), anyInt())).thenAnswer(call -> {
            values.put(call.getArgument(0), call.getArgument(1));
            return preferences;
        });
        return preferences;
    }

    // ---------- Helpers ----------

    protected void press(int key, Screen screen, float delta) {
        when(input.isKeyJustPressed(key)).thenReturn(true);
        screen.render(delta);
        when(input.isKeyJustPressed(key)).thenReturn(false);
    }

    protected boolean isDrawn(String text) {
        return drawn.stream().anyMatch(line -> line.contains(text));
    }

    protected static void setField(Object target, String name, Object value) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            field.set(target, value);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    protected static Object getField(Object target, String name) {
        try {
            Field field = target.getClass().getDeclaredField(name);
            field.setAccessible(true);
            return field.get(target);
        } catch (ReflectiveOperationException e) {
            throw new AssertionError(e);
        }
    }

    protected static List<Label> labels(Object screen, String stageField) {
        List<Label> labels = new ArrayList<>();
        collect(((Stage) getField(screen, stageField)).getRoot(), labels);
        return labels;
    }

    private static void collect(Actor actor, List<Label> labels) {
        if (actor instanceof Label) labels.add((Label) actor);
        if (actor instanceof Group) {
            for (Actor child : ((Group) actor).getChildren()) collect(child, labels);
        }
    }
}
