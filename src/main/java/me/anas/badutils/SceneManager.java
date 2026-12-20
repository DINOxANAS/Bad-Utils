package me.anas.badutils;

import org.bukkit.Bukkit;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class SceneManager {

    private final BadUtilsPlugin plugin;
    private final File file;
    private final Map<String, Scene> scenes = new LinkedHashMap<>();

    public SceneManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "scenes.yml");
    }

    public void load() {
        scenes.clear();
        if (!file.exists()) {
            plugin.saveResource("scenes.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("scenes");
        if (root == null) {
            return;
        }
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            Scene scene = readScene(id, s);
            scenes.put(id, scene);
            plugin.registerPermission(scene.permissionNode(),
                    "Run the scene " + TextUtil.plain(scene.name));
        }
        plugin.getLogger().info("Loaded " + scenes.size() + " scene(s).");
    }

    // Serialization helpers, separated from the plugin instance so they
    // can be unit-tested without a server.
    static Scene readScene(String id, ConfigurationSection s) {
        Scene scene = new Scene(id);
        scene.name = s.getString("name", id);
        scene.icon = s.getString("icon", "NETHER_STAR");
        scene.permission = s.getString("permission", "");
        scene.itemName = s.getString("item-name", "");
        scene.itemLore = new ArrayList<>(s.getStringList("item-lore"));
        scene.itemGlow = s.getBoolean("item-glow", false);
        scene.itemModelData = s.getInt("item-model-data", 2300);
        for (Map<?, ?> raw : s.getMapList("steps")) {
            Object preset = raw.get("preset");
            if (preset == null) {
                continue;
            }
            Object delay = raw.get("delay-seconds");
            int seconds = delay instanceof Number n ? n.intValue() : 0;
            scene.steps.add(new Scene.Step(String.valueOf(preset),
                    Math.max(0, seconds)));
        }
        return scene;
    }

    static void writeScene(YamlConfiguration yaml, Scene scene) {
        String base = "scenes." + scene.id + ".";
        yaml.set(base + "name", scene.name);
        yaml.set(base + "icon", scene.icon);
        if (!scene.permission.isBlank()) yaml.set(base + "permission", scene.permission);
        if (!scene.itemName.isBlank()) yaml.set(base + "item-name", scene.itemName);
        if (!scene.itemLore.isEmpty()) yaml.set(base + "item-lore", scene.itemLore);
        if (scene.itemGlow) yaml.set(base + "item-glow", true);
        if (scene.itemModelData != 2300) yaml.set(base + "item-model-data", scene.itemModelData);
        List<Map<String, Object>> steps = new ArrayList<>();
        for (Scene.Step step : scene.steps) {
            Map<String, Object> map = new LinkedHashMap<>();
            map.put("preset", step.presetId);
            map.put("delay-seconds", step.delaySeconds);
            steps.add(map);
        }
        yaml.set(base + "steps", steps);
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "BAD Utils scenes - chains of director presets with delays.",
                "Edit these in-game: Director Remote -> Scenes, shift+left-click."));
        for (Scene scene : scenes.values()) {
            writeScene(yaml, scene);
        }
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save scenes.yml: " + ex.getMessage());
        }
    }

    public Scene get(String id) {
        return id == null ? null : scenes.get(id);
    }

    public List<Scene> all() {
        return new ArrayList<>(scenes.values());
    }

    public void put(Scene scene) {
        scenes.put(scene.id, scene);
        plugin.registerPermission(scene.permissionNode(),
                "Run the scene " + TextUtil.plain(scene.name));
    }

    public void remove(String id) {
        scenes.remove(id);
    }

    public String uniqueId(String name) {
        String base = TextUtil.plain(name).toLowerCase()
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (base.isEmpty()) {
            base = "scene";
        }
        String id = base;
        int counter = 2;
        while (scenes.containsKey(id)) {
            id = base + "-" + counter++;
        }
        return id;
    }

    // Steps run cumulatively: each step's delay counts from the previous
    // step. Targets are resolved again at each step so players who join
    // mid-scene still get later steps when running for "everyone" - the
    // caller passes a live collection for that; a fixed list stays fixed.
    public void run(Player executor, Scene scene, Collection<Player> targets) {
        if (scene.steps.isEmpty()) {
            TextUtil.actionBar(executor, "<red>That scene has no steps yet.");
            return;
        }
        TextUtil.actionBar(executor, "<gold>Scene: <white>"
                + TextUtil.plain(scene.name) + "</white> <gray>("
                + scene.steps.size() + " step(s), " + scene.totalSeconds() + "s)");
        long cumulativeTicks = 0;
        for (Scene.Step step : scene.steps) {
            cumulativeTicks += step.delaySeconds * 20L;
            Runnable task = () -> {
                if (!executor.isOnline()) {
                    return;
                }
                Preset preset = plugin.presets().get(step.presetId);
                if (preset == null) {
                    TextUtil.msg(executor, "<red>[BAD Utils] Scene step skipped - "
                            + "preset '" + step.presetId + "' no longer exists.");
                    return;
                }
                List<Player> live = new ArrayList<>();
                for (Player target : targets) {
                    if (target.isOnline()) {
                        live.add(target);
                    }
                }
                if (!live.isEmpty()) {
                    plugin.presets().execute(executor, preset, live);
                }
            };
            if (cumulativeTicks <= 0) {
                task.run();
            } else {
                Bukkit.getScheduler().runTaskLater(plugin, task, cumulativeTicks);
            }
        }
    }
}
