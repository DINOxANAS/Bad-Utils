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
import java.util.Set;
import java.util.List;
import java.util.Map;
import java.util.Random;

public class ChunkUndoManager {

    public static class Entry {
        public String id;
        public String worldName;
        public int chunkX;
        public int chunkZ;
        public int minY;
        public int maxY;
        public int sections;
        public long timeMillis;
        public String deletedBy = "";
        public int blockCount = -1;
    }

    private static final int SECTION_HEIGHT = 32;

    private final BadUtilsPlugin plugin;
    private final File folder;
    private final File historyFile;
    private final List<Entry> history = new ArrayList<>(); // newest first
    private final Map<String, List<Structure>> inMemory = new HashMap<>();
    private final Set<String> savedToDisk = new HashSet<>();

    public ChunkUndoManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        this.folder = new File(plugin.getDataFolder(), "chunk-undo");
        this.historyFile = new File(plugin.getDataFolder(), "undo-history.yml");
        loadHistory();
    }

    public boolean enabled() {
        return plugin.getConfig().getBoolean("chunk-undo.enabled", true);
    }

    public List<Entry> history() {
        return new ArrayList<>(history);
    }

    public Entry latest() {
        return history.isEmpty() ? null : history.get(0);
    }

    public Entry snapshot(Player player, World world, int chunkX, int chunkZ) {
        if (!enabled()) {
            return null;
        }
        try {
            Entry entry = new Entry();
            entry.id = System.currentTimeMillis() + "-" + chunkX + "-" + chunkZ;
            entry.worldName = world.getName();
            entry.chunkX = chunkX;
            entry.chunkZ = chunkZ;
            entry.minY = world.getMinHeight();
            entry.maxY = world.getMaxHeight();
            entry.timeMillis = System.currentTimeMillis();
            entry.deletedBy = player == null ? "" : player.getName();

            boolean entities = plugin.getConfig()
                    .getBoolean("chunk-undo.restore-entities", true);
            StructureManager manager = Bukkit.getStructureManager();
            List<Structure> sections = new ArrayList<>();
            for (int y = entry.minY; y < entry.maxY; y += SECTION_HEIGHT) {
                int height = Math.min(SECTION_HEIGHT, entry.maxY - y);
                Structure structure = manager.createStructure();
                structure.fill(new Location(world, chunkX << 4, y, chunkZ << 4),
                        new BlockVector(16, height, 16), entities);
                sections.add(structure);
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
            plugin.getLogger().warning("Chunk snapshot failed, undo unavailable for this chunk: "
                    + ex.getMessage());
            return null;
        }
    }

    public void setBlockCount(Entry entry, int blockCount) {
        if (entry != null) {
            entry.blockCount = blockCount;
            saveHistory();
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
                .getBoolean("chunk-undo.restore-entities", true);
        int index = 0;
        for (int y = entry.minY; y < entry.maxY && index < sections.size(); y += SECTION_HEIGHT) {
            sections.get(index++).place(
                    new Location(world, entry.chunkX << 4, y, entry.chunkZ << 4),
                    entities, StructureRotation.NONE, Mirror.NONE, 0, 1.0f, new Random());
        }
        remove(entry);

        Location center = new Location(world, (entry.chunkX << 4) + 8,
                player.getLocation().getY(), (entry.chunkZ << 4) + 8);
        if (plugin.chunkParticles()) {
            Particle particle = PresetManager.resolveParticle("HAPPY_VILLAGER");
            if (particle != null) {
                world.spawnParticle(particle, center, 60, 6, 3, 6, 0.1);
            }
        }
        if (plugin.chunkSound()) {
            player.playSound(player.getLocation(), "entity.player.levelup", 1.0f, 1.2f);
        }
        TextUtil.actionBar(player, "<green>Chunk restored <gray>(" + entry.chunkX + ", "
                + entry.chunkZ + ") in " + entry.worldName + ".");
        return true;
    }

    public boolean restoreLatest(Player player) {
        Entry entry = latest();
        if (entry == null) {
            TextUtil.actionBar(player, "<red>No deleted chunks to restore.");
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
        int max = Math.max(1, plugin.getConfig().getInt("chunk-undo.max-snapshots", 10));
        while (history.size() > max) {
            Entry oldest = history.get(history.size() - 1);
            history.remove(oldest);
            inMemory.remove(oldest.id);
            savedToDisk.remove(oldest.id);
            File dir = new File(folder, oldest.id);
            Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> deleteFolder(dir));
        }
    }

    // RAM policy: only the latest snapshot's Structures stay cached;
    // older ones load from disk on restore. A snapshot is only evicted
    // once its async disk save has finished, so a restore right after
    // deletion never hits missing files.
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
                plugin.getLogger().warning("Could not save chunk snapshot to disk: "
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
            plugin.getLogger().warning("Could not load chunk snapshot: " + ex.getMessage());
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
            yaml.set(base + "chunk-x", e.chunkX);
            yaml.set(base + "chunk-z", e.chunkZ);
            yaml.set(base + "min-y", e.minY);
            yaml.set(base + "max-y", e.maxY);
            yaml.set(base + "sections", e.sections);
            yaml.set(base + "time", e.timeMillis);
            yaml.set(base + "deleted-by", e.deletedBy);
            yaml.set(base + "blocks", e.blockCount);
        }
        try {
            yaml.save(historyFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save undo-history.yml: " + ex.getMessage());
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
            e.chunkX = s.getInt("chunk-x");
            e.chunkZ = s.getInt("chunk-z");
            e.minY = s.getInt("min-y", -64);
            e.maxY = s.getInt("max-y", 320);
            e.sections = s.getInt("sections", 12);
            e.timeMillis = s.getLong("time");
            e.deletedBy = s.getString("deleted-by", "");
            e.blockCount = s.getInt("blocks", -1);
            history.add(e);
            savedToDisk.add(id); // loaded from disk, so it is on disk
        }
        history.sort(Comparator.comparingLong((Entry e) -> e.timeMillis).reversed());
    }
}
