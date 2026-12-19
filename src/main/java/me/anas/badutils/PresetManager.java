package me.anas.badutils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.World;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.io.File;
import java.io.IOException;
import java.time.Duration;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class PresetManager {

    private final BadUtilsPlugin plugin;
    private final File file;
    private final Map<String, Preset> presets = new LinkedHashMap<>();

    public PresetManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "presets.yml");
    }

    public void load() {
        presets.clear();
        if (!file.exists()) {
            plugin.saveResource("presets.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("presets");
        if (root == null) {
            return;
        }
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            Preset p = new Preset(id);
            p.name = s.getString("name", id);
            p.icon = s.getString("icon", "PAPER");
            p.title = s.getString("title", "");
            p.subtitle = s.getString("subtitle", "");
            p.actionbar = s.getString("actionbar", "");
            p.message = s.getString("message", "");
            p.sound = s.getString("sound", "");
            p.soundVolume = (float) s.getDouble("sound-volume", 1.0);
            p.soundPitch = (float) s.getDouble("sound-pitch", 1.0);
            p.time = s.getLong("time", -1);
            p.weather = s.getString("weather", "");
            p.gamemode = s.getString("gamemode", "");
            p.heal = s.getBoolean("heal", false);
            p.feed = s.getBoolean("feed", false);
            p.clearEffects = s.getBoolean("clear-effects", false);
            p.lightning = s.getBoolean("lightning", false);
            p.particles = s.getString("particles", "");
            p.teleportToExecutor = s.getBoolean("teleport-to-me", false);
            p.command = s.getString("command", "");
            p.permission = s.getString("permission", "");
            p.itemName = s.getString("item-name", "");
            p.itemLore = new ArrayList<>(s.getStringList("item-lore"));
            p.itemGlow = s.getBoolean("item-glow", false);
            p.itemModelData = s.getInt("item-model-data", 2100);
            for (Map<?, ?> raw : s.getMapList("effects")) {
                Object type = raw.get("type");
                if (type == null) {
                    continue;
                }
                int seconds = raw.get("seconds") instanceof Number n ? n.intValue() : 30;
                int amplifier = raw.get("amplifier") instanceof Number n ? n.intValue() : 0;
                p.effects.add(new Preset.EffectData(type.toString(), seconds, amplifier));
            }
            presets.put(id, p);
            plugin.registerPermission(p.permissionNode(),
                    "Use the director preset " + TextUtil.plain(p.name));
        }
        plugin.getLogger().info("Loaded " + presets.size() + " director preset(s).");
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "BAD Utils director presets.",
                "You normally edit these in-game: right-click the Director Remote,",
                "shift+left-click a preset to edit it. This file is just where they save.",
                "Every field is optional except name - a preset only needs ONE action set.",
                "Text supports MiniMessage: <gold><bold>Text</bold></gold>"));
        for (Preset p : presets.values()) {
            String base = "presets." + p.id + ".";
            yaml.set(base + "name", p.name);
            yaml.set(base + "icon", p.icon);
            setIfSet(yaml, base + "title", p.title);
            setIfSet(yaml, base + "subtitle", p.subtitle);
            setIfSet(yaml, base + "actionbar", p.actionbar);
            setIfSet(yaml, base + "message", p.message);
            if (!p.sound.isEmpty()) {
                yaml.set(base + "sound", p.sound);
                yaml.set(base + "sound-volume", (double) p.soundVolume);
                yaml.set(base + "sound-pitch", (double) p.soundPitch);
            }
            if (!p.effects.isEmpty()) {
                List<Map<String, Object>> list = new ArrayList<>();
                for (Preset.EffectData e : p.effects) {
                    Map<String, Object> map = new LinkedHashMap<>();
                    map.put("type", e.type);
                    map.put("seconds", e.seconds);
                    map.put("amplifier", e.amplifier);
                    list.add(map);
                }
                yaml.set(base + "effects", list);
            }
            if (p.time >= 0) {
                yaml.set(base + "time", p.time);
            }
            setIfSet(yaml, base + "weather", p.weather);
            setIfSet(yaml, base + "gamemode", p.gamemode);
            if (p.heal) yaml.set(base + "heal", true);
            if (p.feed) yaml.set(base + "feed", true);
            if (p.clearEffects) yaml.set(base + "clear-effects", true);
            if (p.lightning) yaml.set(base + "lightning", true);
            setIfSet(yaml, base + "particles", p.particles);
            if (p.teleportToExecutor) yaml.set(base + "teleport-to-me", true);
            setIfSet(yaml, base + "command", p.command);
            setIfSet(yaml, base + "permission", p.permission);
            setIfSet(yaml, base + "item-name", p.itemName);
            if (!p.itemLore.isEmpty()) {
                yaml.set(base + "item-lore", p.itemLore);
            }
            if (p.itemGlow) yaml.set(base + "item-glow", true);
            if (p.itemModelData != 2100) {
                yaml.set(base + "item-model-data", p.itemModelData);
            }
        }
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save presets.yml: " + ex.getMessage());
        }
    }

    private void setIfSet(YamlConfiguration yaml, String path, String value) {
        if (value != null && !value.isEmpty()) {
            yaml.set(path, value);
        }
    }

    public Preset get(String id) {
        return id == null ? null : presets.get(id);
    }

    public List<Preset> all() {
        return new ArrayList<>(presets.values());
    }

    public void put(Preset preset) {
        presets.put(preset.id, preset);
        plugin.registerPermission(preset.permissionNode(),
                "Use the director preset " + TextUtil.plain(preset.name));
    }

    public void remove(String id) {
        presets.remove(id);
    }

    public String uniqueId(String name) {
        String base = TextUtil.plain(name).toLowerCase()
                .replaceAll("[^a-z0-9]+", "-")
                .replaceAll("^-+|-+$", "");
        if (base.isEmpty()) {
            base = "preset";
        }
        String id = base;
        int counter = 2;
        while (presets.containsKey(id)) {
            id = base + "-" + counter++;
        }
        return id;
    }

    public void execute(Player executor, Preset preset, Collection<Player> targets) {
        if (targets.isEmpty()) {
            TextUtil.actionBar(executor, "<red>No players selected.");
            return;
        }
        applyTimeAndWeather(executor, preset);
        for (Player target : targets) {
            applyToTarget(executor, preset, target);
        }
        // Don't overwrite the preset's own action bar on the executor's screen.
        if (!targets.contains(executor) || preset.actionbar.isEmpty()) {
            TextUtil.actionBar(executor, "<gold>Ran preset <white>" + TextUtil.plain(preset.name)
                    + "</white> for <white>" + targets.size() + "</white> player(s).");
        }
    }

    private void applyTimeAndWeather(Player executor, Preset preset) {
        if (preset.time < 0 && preset.weather.isEmpty()) {
            return;
        }
        List<World> worlds = new ArrayList<>();
        if ("all-worlds".equalsIgnoreCase(
                plugin.getConfig().getString("director.apply-time-weather-to", "executor-world"))) {
            worlds.addAll(Bukkit.getWorlds());
        } else {
            worlds.add(executor.getWorld());
        }
        int weatherTicks = plugin.getConfig().getInt("director.weather-duration-seconds", 300) * 20;
        for (World world : worlds) {
            if (preset.time >= 0) {
                world.setTime(preset.time);
            }
            switch (preset.weather) {
                case "clear" -> {
                    world.setStorm(false);
                    world.setThundering(false);
                }
                case "rain" -> {
                    world.setStorm(true);
                    world.setThundering(false);
                    world.setWeatherDuration(weatherTicks);
                }
                case "thunder" -> {
                    world.setStorm(true);
                    world.setThundering(true);
                    world.setWeatherDuration(weatherTicks);
                    world.setThunderDuration(weatherTicks);
                }
                default -> {
                }
            }
        }
    }

    private void applyToTarget(Player executor, Preset preset, Player target) {
        String targetName = target.getName();
        String executorName = executor.getName();

        if (!preset.title.isEmpty() || !preset.subtitle.isEmpty()) {
            Title.Times times = Title.Times.times(
                    Duration.ofMillis(plugin.getConfig().getInt("director.title-fade-in-ticks", 10) * 50L),
                    Duration.ofMillis(plugin.getConfig().getInt("director.title-stay-ticks", 60) * 50L),
                    Duration.ofMillis(plugin.getConfig().getInt("director.title-fade-out-ticks", 20) * 50L));
            Component title = TextUtil.parse(preset.title, targetName, executorName);
            Component subtitle = TextUtil.parse(preset.subtitle, targetName, executorName);
            target.showTitle(Title.title(title, subtitle, times));
        }
        if (!preset.actionbar.isEmpty()) {
            target.sendActionBar(TextUtil.parse(preset.actionbar, targetName, executorName));
        }
        if (!preset.message.isEmpty()) {
            target.sendMessage(TextUtil.parse(preset.message, targetName, executorName));
        }
        if (!preset.sound.isEmpty() && plugin.presetSounds()) {
            target.playSound(target.getLocation(), preset.sound, preset.soundVolume, preset.soundPitch);
        }
        if (preset.clearEffects) {
            for (PotionEffect effect : new ArrayList<>(target.getActivePotionEffects())) {
                target.removePotionEffect(effect.getType());
            }
        }
        for (Preset.EffectData data : preset.effects) {
            PotionEffectType type = Registry.POTION_EFFECT_TYPE.get(NamespacedKey.minecraft(data.type));
            if (type != null) {
                target.addPotionEffect(new PotionEffect(
                        type, Math.max(1, data.seconds) * 20, Math.max(0, data.amplifier),
                        false, true, true));
            }
        }
        if (!preset.gamemode.isEmpty()) {
            try {
                target.setGameMode(GameMode.valueOf(preset.gamemode));
            } catch (IllegalArgumentException ignored) {
            }
        }
        if (preset.heal && !target.isDead()) {
            // Healing a player on the death screen can resurrect them
            // without a proper respawn.
            target.setHealth(maxHealth(target));
        }
        if (preset.feed) {
            target.setFoodLevel(20);
            target.setSaturation(20f);
        }
        if (preset.lightning) {
            Location loc = target.getLocation();
            if (plugin.getConfig().getBoolean("director.lightning-damages", false)) {
                loc.getWorld().strikeLightning(loc);
            } else {
                loc.getWorld().strikeLightningEffect(loc);
            }
        }
        if (!preset.particles.isEmpty() && plugin.presetParticles()) {
            spawnParticles(target, preset.particles);
        }
        if (preset.teleportToExecutor && !target.equals(executor) && !target.isDead()) {
            target.teleport(executor.getLocation());
        }
        if (!preset.command.isEmpty()) {
            String command = preset.command
                    .replace("%player%", targetName)
                    .replace("%executor%", executorName);
            if (command.startsWith("/")) {
                command = command.substring(1);
            }
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), command);
        }
    }

    private double maxHealth(Player player) {
        // Attribute keys lost their "generic." prefix in newer versions; try both.
        for (String key : new String[]{"max_health", "generic.max_health"}) {
            Attribute attribute = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key));
            if (attribute != null) {
                AttributeInstance instance = player.getAttribute(attribute);
                if (instance != null) {
                    return instance.getValue();
                }
            }
        }
        return 20.0;
    }

    private void spawnParticles(Player target, String name) {
        Particle particle = resolveParticle(name);
        if (particle == null) {
            return;
        }
        int count = plugin.getConfig().getInt("director.particle-count", 40);
        Location loc = target.getLocation().add(0, 1, 0);
        try {
            target.getWorld().spawnParticle(particle, loc, count, 0.5, 0.8, 0.5, 0.05);
        } catch (Exception ignored) {
            // Some particles need extra data; never let that break a preset.
        }
    }

    static Particle resolveParticle(String name) {
        try {
            return Particle.valueOf(name);
        } catch (IllegalArgumentException ex) {
            Map<String, String> aliases = Map.of(
                    "ENCHANT", "ENCHANTMENT_TABLE",
                    "ENCHANTMENT_TABLE", "ENCHANT",
                    "SMOKE", "SMOKE_NORMAL",
                    "SMOKE_NORMAL", "SMOKE",
                    "EXPLOSION", "EXPLOSION_LARGE",
                    "EXPLOSION_LARGE", "EXPLOSION",
                    "EXPLOSION_EMITTER", "EXPLOSION_HUGE",
                    "EXPLOSION_HUGE", "EXPLOSION_EMITTER",
                    "BLOCK", "BLOCK_CRACK",
                    "BLOCK_CRACK", "BLOCK");
            String alias = aliases.get(name);
            if (alias != null) {
                try {
                    return Particle.valueOf(alias);
                } catch (IllegalArgumentException ignored) {
                }
            }
            return null;
        }
    }
}
