package me.anas.badutils;

import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SerializationTest {

    @Test
    void presetRoundTrip() {
        Preset p = new Preset("boss-fight");
        p.name = "<red>Boss Fight</red>";
        p.icon = "WITHER_SKELETON_SKULL";
        p.title = "<bold>BOSS</bold>";
        p.sound = "entity.warden.roar";
        p.soundVolume = 1.0f;
        p.soundPitch = 0.8f;
        p.time = 13000;
        p.weather = "thunder";
        p.lightning = true;
        p.command = "say hi %player%";
        p.permission = "custom.node";
        p.itemLore = List.of("<gray>line one", "<gray>line two");
        p.itemGlow = true;
        p.itemModelData = 2101;
        p.effects.add(new Preset.EffectData("strength", 60, 0));
        p.effects.add(new Preset.EffectData("speed", 30, 1));

        YamlConfiguration yaml = new YamlConfiguration();
        PresetManager.writePreset(yaml, p);
        Preset back = PresetManager.readPreset("boss-fight",
                yaml.getConfigurationSection("presets.boss-fight"));

        assertEquals(p.name, back.name);
        assertEquals(p.icon, back.icon);
        assertEquals(p.title, back.title);
        assertEquals(p.sound, back.sound);
        assertEquals(p.soundPitch, back.soundPitch, 0.001f);
        assertEquals(p.time, back.time);
        assertEquals(p.weather, back.weather);
        assertTrue(back.lightning);
        assertEquals(p.command, back.command);
        assertEquals("custom.node", back.permissionNode());
        assertEquals(p.itemLore, back.itemLore);
        assertTrue(back.itemGlow);
        assertEquals(2101, back.itemModelData);
        assertEquals(2, back.effects.size());
        assertEquals("speed", back.effects.get(1).type);
        assertEquals(1, back.effects.get(1).amplifier);
    }

    @Test
    void explosionPresetRoundTrip() {
        ExplosionPreset p = new ExplosionPreset("nuke");
        p.name = "Nuke";
        p.radius = 20.0;
        p.fire = true;
        p.fuseSeconds = 5;
        p.particles = false;

        YamlConfiguration yaml = new YamlConfiguration();
        ExplosionManager.writePreset(yaml, p);
        ExplosionPreset back = ExplosionManager.readPreset("nuke",
                yaml.getConfigurationSection("presets.nuke"));

        assertEquals("Nuke", back.name);
        assertEquals(20.0, back.radius, 0.001);
        assertTrue(back.fire);
        assertEquals(5, back.fuseSeconds);
        assertEquals(false, back.particles);
        assertEquals("badutils.explosion.nuke", back.permissionNode());
    }

    @Test
    void sceneRoundTrip() {
        Scene scene = new Scene("boss-intro");
        scene.name = "Boss Intro";
        scene.steps.add(new Scene.Step("dramatic-pause", 0));
        scene.steps.add(new Scene.Step("boss-fight", 3));
        scene.steps.add(new Scene.Step("victory", 10));

        YamlConfiguration yaml = new YamlConfiguration();
        SceneManager.writeScene(yaml, scene);
        Scene back = SceneManager.readScene("boss-intro",
                yaml.getConfigurationSection("scenes.boss-intro"));

        assertEquals("Boss Intro", back.name);
        assertEquals(3, back.steps.size());
        assertEquals("boss-fight", back.steps.get(1).presetId);
        assertEquals(3, back.steps.get(1).delaySeconds);
        assertEquals(13, back.totalSeconds());
        assertEquals("badutils.scene.boss-intro", back.permissionNode());
    }

    @Test
    void copyIsIndependent() {
        Scene scene = new Scene("x");
        scene.steps.add(new Scene.Step("a", 1));
        Scene copy = scene.copy();
        copy.steps.get(0).delaySeconds = 99;
        copy.steps.add(new Scene.Step("b", 2));
        assertEquals(1, scene.steps.size());
        assertEquals(1, scene.steps.get(0).delaySeconds);
    }
}
