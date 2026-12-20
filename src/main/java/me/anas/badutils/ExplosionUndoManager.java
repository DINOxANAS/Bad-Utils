package me.anas.badutils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.structure.Mirror;
import org.bukkit.block.structure.StructureRotation;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.structure.Structure;
import org.bukkit.structure.StructureManager;
import org.bukkit.util.BlockVector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;

// Same Structure-snapshot approach as ChunkUndoManager, but for the
// bounding box of an explosion, so a scene can be reset and re-shot.
// Only the latest snapshot's Structures are kept in RAM; older ones
// load from disk on restore. A snapshot stays in RAM until its async
// disk save has finished, so restoring right after a blast never hits
// missing files.
public class ExplosionUndoManager {

    public static class Entry {
        public String id;
        public String worldName;
        public int minX;
        public int minY;
        public int minZ;
        public int sizeX;
        public int sizeY;
        public int sizeZ;
        public int sections;
        public long timeMillis;
        public String explodedBy = "";
        public String presetName = "";
        public double radius;
    }

    private static final int SECTION = 32;

    private final BadUtilsPlugin plugin;
    private final File folder;
    private final File historyFile;
    private final List<Entry> history = new ArrayList<>(); // newest first
    private final Map<String, List<Structure>> inMemory = new HashMap<>();
    private final Set<String> savedToDisk = new HashSet<>();

    public ExplosionUndoManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "explosion-undo");
        this.historyFile = new File(plugin.getDataFolder(), "explosion-undo-history.yml");
        loadHistory();
    }

    public boolean enabled() {
        return plugin.getConfig().getBoolean("explosion-undo.enabled", true);
    }

    public List<Entry> history() {
        return new ArrayList<>(history);
    }

    public Entry latest() {
        return history.isEmpty() ? null : history.get(0);
    }

    // Snapshot the blast box before any block changes. Returns null when
    // undo is disabled or the snapshot failed - the caller aborts the
    // explosion in the second case.
    public Entry snapshot(Player player, Location center, double radius, String presetName) {
        if (!enabled()) {
            return null;
        }
        try {
            World world = center.getWorld();
            int margin = (int) Math.ceil(radius) + 2;
            Entry entry = new Entry();
            entry.id = System.currentTimeMillis() + "-"
                    + center.getBlockX() + "-" + center.getBlockZ();
            entry.worldName = world.getName();
            entry.minX = center.getBlockX() - margin;
            entry.minZ = center.getBlockZ() - margin;
            entry.minY = Math.max(world.getMinHeight(), center.getBlockY() - margin);
            int maxY = Math.min(world.getMaxHeight(), center.getBlockY() + margin + 1);
            entry.sizeX = margin * 2 + 1;
            entry.sizeZ = margin * 2 + 1;
            entry.sizeY = maxY - entry.minY;
            entry.timeMillis = System.currentTimeMillis();
            entry.explodedBy = player == null ? "" : player.getName();
            entry.presetName = presetName == null ? "" : presetName;
            entry.radius = radius;

            boolean entities = plugin.getConfig()
                    .getBoolean("explosion-undo.restore-entities", true);
            StructureManager manager = Bukkit.getStructureManager();
            List<Structure> sections = new ArrayList<>();
            for (int x = 0; x < entry.sizeX; x += SECTION) {
                for (int y = 0; y < entry.sizeY; y += SECTION) {
                    for (int z = 0; z < entry.sizeZ; z += SECTION) {
                        Structure structure = manager.createStructure();
                        structure.fill(new Location(world,
                                        entry.minX + x, entry.minY + y, entry.minZ + z),
                                new BlockVector(
                                        Math.min(SECTION, entry.sizeX - x),
                                        Math.min(SECTION, entry.sizeY - y),
                                        Math.min(SECTION, entry.sizeZ - z)),
                                entities);
                        sections.add(structure);
                    }
                }
            }
            entry.sections = sections.size();
            inMemory.put(entry.id, sections);
            history.add(0, entry);
            prune();
            saveHistory();
            saveToDisk(entry, sections);
            evictOlderThanLatest();
            return entry;
        } catch (Exception ex) {
            plugin.getLogger().warning("Explosion snapshot failed: " + ex.getMessage());
            return null;
        }
    }

    public boolean restore(Player player, Entry entry) {
        World world = Bukkit.getWorld(entry.worldName);
        if (world == null) {
            TextUtil.actionBar(player, "<red>World '" + entry.worldName + "' is not loaded.");
            return false;
        }
        List<Structure> sections = loadSections(entry);
        if (sections == null) {
            TextUtil.actionBar(player, "<red>Snapshot files are missing - cannot restore.");
            remove(entry);
            return false;
        }
        boolean entities = plugin.getConfig()
                .getBoolean("explosion-undo.restore-entities", true);
        int index = 0;
        for (int x = 0; x < entry.sizeX && index < sections.size(); x += SECTION) {
            for (int y = 0; y < entry.sizeY && index < sections.size(); y += SECTION) {
                for (int z = 0; z < entry.sizeZ && index < sections.size(); z += SECTION) {
                    sections.get(index++).place(
                            new Location(world, entry.minX + x, entry.minY + y, entry.minZ + z),
                            entities, StructureRotation.NONE, Mirror.NONE, 0, 1.0f, new Random());
                }
            }
        }
        remove(entry);

        Location center = new Location(world,
                entry.minX + entry.sizeX / 2.0, entry.minY + entry.sizeY / 2.0,
                entry.minZ + entry.sizeZ / 2.0);
        if (plugin.explosionParticles()) {
            Particle particle = PresetManager.resolveParticle("HAPPY_VILLAGER");
            if (particle != null) {
                world.spawnParticle(particle, center, 60,
                        entry.sizeX / 4.0, entry.sizeY / 4.0, entry.sizeZ / 4.0, 0.1);
            }
        }
        if (plugin.explosionSound()) {
            player.playSound(player.getLocation(), "entity.player.levelup", 1.0f, 1.2f);
        }
        TextUtil.actionBar(player, "<green>Explosion undone <gray>in "
                + entry.worldName + " - scene reset.");
        return true;
    }

    public boolean restoreLatest(Player player) {
        Entry entry = latest();
        if (entry == null) {
            TextUtil.actionBar(player, "<red>No explosions to undo.");
            return false;
        }
        return restore(player, entry);
    }

    public void deleteSnapshot(Entry entry) {
        remove(entry);
    }

    private void remove(Entry entry) {
        history.remove(entry);
        inMemory.remove(entry.id);
        savedToDisk.remove(entry.id);
        saveHistory();
        File dir = new File(folder, entry.id);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> deleteFolder(dir));
    }

    private void prune() {
        int max = Math.max(1, plugin.getConfig().getInt("explosion-undo.max-snapshots", 10));
        while (history.size() > max) {
            Entry oldest = history.get(history.size() - 1);
            history.remove(oldest);
            inMemory.remove(oldest.id);
            savedToDisk.remove(oldest.id);
            File dir = new File(folder, oldest.id);
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> deleteFolder(dir));
        }
    }

    // RAM policy: only the latest snapshot stays cached, and only once
    // an older one's disk save has actually finished.
    private void evictOlderThanLatest() {
        Entry latest = latest();
        inMemory.keySet().removeIf(id -> !id.equals(latest == null ? "" : latest.id)
                && savedToDisk.contains(id));
    }

    private void saveToDisk(Entry entry, List<Structure> sections) {
        File dir = new File(folder, entry.id);
        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                dir.mkdirs();
                StructureManager manager = Bukkit.getStructureManager();
                for (int i = 0; i < sections.size(); i++) {
                    manager.saveStructure(new File(dir, "section-" + i + ".nbt"), sections.get(i));
                }
                Bukkit.getScheduler().runTask(plugin, () -> {
                    savedToDisk.add(entry.id);
                    evictOlderThanLatest();
                });
            } catch (IOException ex) {
                plugin.getLogger().warning("Could not save explosion snapshot to disk: "
                        + ex.getMessage());
            }
        });
    }

    private List<Structure> loadSections(Entry entry) {
        List<Structure> cached = inMemory.get(entry.id);
        if (cached != null) {
            return cached;
        }
        try {
            StructureManager manager = Bukkit.getStructureManager();
            List<Structure> sections = new ArrayList<>();
            for (int i = 0; i < entry.sections; i++) {
                File file = new File(new File(folder, entry.id), "section-" + i + ".nbt");
                if (!file.exists()) {
                    return null;
                }
                sections.add(manager.loadStructure(file));
            }
            return sections;
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not load explosion snapshot: " + ex.getMessage());
            return null;
        }
    }

    private void deleteFolder(File dir) {
        File[] files = dir.listFiles();
        if (files != null) {
            for (File file : files) {
                file.delete();
            }
        }
        dir.delete();
    }

    private void saveHistory() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Entry e : history) {
            String base = "snapshots." + e.id + ".";
            yaml.set(base + "world", e.worldName);
            yaml.set(base + "min-x", e.minX);
            yaml.set(base + "min-y", e.minY);
            yaml.set(base + "min-z", e.minZ);
            yaml.set(base + "size-x", e.sizeX);
            yaml.set(base + "size-y", e.sizeY);
            yaml.set(base + "size-z", e.sizeZ);
            yaml.set(base + "sections", e.sections);
            yaml.set(base + "time", e.timeMillis);
            yaml.set(base + "exploded-by", e.explodedBy);
            yaml.set(base + "preset", e.presetName);
            yaml.set(base + "radius", e.radius);
        }
        try {
            yaml.save(historyFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save explosion-undo-history.yml: "
                    + ex.getMessage());
        }
    }

    private void loadHistory() {
        if (!historyFile.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(historyFile);
        ConfigurationSection root = yaml.getConfigurationSection("snapshots");
        if (root == null) {
            return;
        }
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            Entry e = new Entry();
            e.id = id;
            e.worldName = s.getString("world", "world");
            e.minX = s.getInt("min-x");
            e.minY = s.getInt("min-y");
            e.minZ = s.getInt("min-z");
            e.sizeX = s.getInt("size-x");
            e.sizeY = s.getInt("size-y");
            e.sizeZ = s.getInt("size-z");
            e.sections = s.getInt("sections", 1);
            e.timeMillis = s.getLong("time");
            e.explodedBy = s.getString("exploded-by", "");
            e.presetName = s.getString("preset", "");
            e.radius = s.getDouble("radius");
            history.add(e);
            savedToDisk.add(id); // loaded from disk, so it is on disk
        }
        history.sort(Comparator.comparingLong((Entry e) -> e.timeMillis).reversed());
    }
}
