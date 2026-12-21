package io.github.goose_patrol;

import com.badlogic.gdx.Gdx;
import com.badlogic.gdx.Input;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

/**
 * Keys 3, 4 and 5 were added in assessment 2 for the new inventory items.
 * Keys 1 and 2 are already covered in GooseUtilTest.
 */
@Tag("UR_INVENTORY")
class ItemKeysTest {

    private Input input;

    @BeforeEach
    void setUp() {
        input = mock(Input.class);
        Gdx.input = input;
    }

    @AfterEach
    void tearDown() {
        Gdx.input = null;
    }

    @ParameterizedTest(name = "key {0} selects item {1}")
    @CsvSource({
            "NUM_3, 3",
            "NUM_4, 4",
            "NUM_5, 5"
    })
    @Tag("FR_ITEM_USE")
    @DisplayName("FR_ITEM_USE: keys 3 to 5 select the new items")
    void newKeysSelectItems(String key, int expected) throws Exception {
        int keycode = Input.Keys.class.getField(key).getInt(null);
        when(input.isKeyJustPressed(keycode)).thenReturn(true);
        assertEquals(expected, GooseUtil.getItemUsed());
    }
}