package me.anas.badutils;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CommandParsingTest {

    @Test
    void splitsMultipleCommands() {
        assertEquals(List.of("say hi", "give %player% diamond"),
                PresetManager.splitCommands("say hi; give %player% diamond"));
        assertEquals(List.of("say a", "say b"),
                PresetManager.splitCommands("say a\nsay b"));
        assertTrue(PresetManager.splitCommands("").isEmpty());
        assertTrue(PresetManager.splitCommands(null).isEmpty());
        assertEquals(List.of("say hi"), PresetManager.splitCommands("  say hi ; "));
    }

    @Test
    void parsesCommandName() {
        assertEquals("give", PresetManager.commandName("give %player% diamond"));
        assertEquals("give", PresetManager.commandName("/give %player% diamond"));
        assertEquals("give", PresetManager.commandName("minecraft:give %player% diamond"));
        assertEquals("say", PresetManager.commandName("  /say hi"));
        assertEquals("tp", PresetManager.commandName("tp"));
        assertEquals("", PresetManager.commandName(""));
    }
}
