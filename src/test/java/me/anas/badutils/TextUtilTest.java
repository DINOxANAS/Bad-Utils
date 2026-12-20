package me.anas.badutils;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;

class TextUtilTest {

    @Test
    void plainStripsMiniMessage() {
        assertEquals("Boss Fight", TextUtil.plain("<red><bold>Boss Fight</bold></red>"));
        assertEquals("Episode Start",
                TextUtil.plain("<gradient:gold:yellow><bold>Episode Start</bold></gradient>"));
        assertEquals("plain already", TextUtil.plain("plain already"));
    }

    @Test
    void truncate() {
        assertEquals("short", TextUtil.truncate("short", 10));
        assertEquals("ab...", TextUtil.truncate("abcdefghij", 5));
    }
}
