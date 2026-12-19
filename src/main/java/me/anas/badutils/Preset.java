package me.anas.badutils;

import java.util.ArrayList;
import java.util.List;

public class Preset {

    public static class EffectData {
        public String type;      // vanilla effect key, e.g. "speed"
        public int seconds;
        public int amplifier;    // 0 = level I

        public EffectData(String type, int seconds, int amplifier) {
            this.type = type;
            this.seconds = seconds;
            this.amplifier = amplifier;
        }

        public EffectData copy() {
            return new EffectData(type, seconds, amplifier);
        }
    }

    public String id;
    public String name = "";
    public String icon = "PAPER";

    // Who may use this preset / its item. Blank = badutils.preset.<id>
    public String permission = "";
    // How the preset item looks. Blank name = preset name, blank lore =
    // the default flavor line.
    public String itemName = "";
    public List<String> itemLore = new ArrayList<>();
    public boolean itemGlow;
    public int itemModelData = 2100;

    public String title = "";
    public String subtitle = "";
    public String actionbar = "";
    public String message = "";

    public String sound = "";        // vanilla sound key, e.g. entity.player.levelup
    public float soundVolume = 1.0f;
    public float soundPitch = 1.0f;

    public List<EffectData> effects = new ArrayList<>();

    public long time = -1;           // -1 = don't change time
    public String weather = "";      // "", clear, rain, thunder
    public String gamemode = "";     // "", SURVIVAL, CREATIVE, ADVENTURE, SPECTATOR
    public boolean heal;
    public boolean feed;
    public boolean clearEffects;
    public boolean lightning;
    public String particles = "";    // Particle enum name, e.g. FLAME
    public boolean teleportToExecutor;
    public String command = "";      // run as console, %player% = target

    public Preset(String id) {
        this.id = id;
    }

    public boolean hasAnyAction() {
        return !title.isEmpty() || !subtitle.isEmpty() || !actionbar.isEmpty()
                || !message.isEmpty() || !sound.isEmpty() || !effects.isEmpty()
                || time >= 0 || !weather.isEmpty() || !gamemode.isEmpty()
                || heal || feed || clearEffects || lightning
                || !particles.isEmpty() || teleportToExecutor || !command.isEmpty();
    }

    public String permissionNode() {
        return permission.isBlank() ? "badutils.preset." + id : permission;
    }

    public EffectData findEffect(String type) {
        for (EffectData effect : effects) {
            if (effect.type.equals(type)) {
                return effect;
            }
        }
        return null;
    }

    public Preset copy() {
        Preset p = new Preset(id);
        p.name = name;
        p.icon = icon;
        p.title = title;
        p.subtitle = subtitle;
        p.actionbar = actionbar;
        p.message = message;
        p.sound = sound;
        p.soundVolume = soundVolume;
        p.soundPitch = soundPitch;
        for (EffectData effect : effects) {
            p.effects.add(effect.copy());
        }
        p.time = time;
        p.weather = weather;
        p.gamemode = gamemode;
        p.heal = heal;
        p.feed = feed;
        p.clearEffects = clearEffects;
        p.lightning = lightning;
        p.particles = particles;
        p.teleportToExecutor = teleportToExecutor;
        p.command = command;
        p.permission = permission;
        p.itemName = itemName;
        p.itemLore = new ArrayList<>(itemLore);
        p.itemGlow = itemGlow;
        p.itemModelData = itemModelData;
        return p;
    }
}
