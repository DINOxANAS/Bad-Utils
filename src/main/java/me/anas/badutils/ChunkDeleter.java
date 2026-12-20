package me.anas.badutils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.scheduler.BukkitTask;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class ChunkDeleter {

    private final BadUtilsPlugin plugin;

    public ChunkDeleter(BadUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    public void deleteChunk(Player player, Block clicked) {
        World world = clicked.getWorld();
        int chunkX = clicked.getX() >> 4;
        int chunkZ = clicked.getZ() >> 4;
        int minX = chunkX << 4;
        int minZ = chunkZ << 4;

        boolean deleteBedrock = plugin.getConfig().getBoolean("chunk-remover.delete-bedrock", true);
        Set<Material> protectedMaterials = new HashSet<>();
        for (String name : plugin.getConfig().getStringList("chunk-remover.protected-materials")) {
            Material material = Material.matchMaterial(name);
            if (material != null) {
                protectedMaterials.add(material);
            }
        }
        if (!deleteBedrock) {
            protectedMaterials.add(Material.BEDROCK);
        }

        // Snapshot first, so the Chunk Restorer can undo this exactly.
        // If undo is on but the snapshot failed, abort: deleting without a
        // way back is worse than not deleting.
        ChunkUndoManager.Entry snapshot = plugin.chunkUndo().snapshot(player, world, chunkX, chunkZ);
        if (plugin.chunkUndo().enabled() && snapshot == null) {
            TextUtil.actionBar(player, "<red>Chunk NOT deleted - undo snapshot failed. "
                    + "<gray>Check console, or disable chunk-undo in config to force it.");
            return;
        }

        if (plugin.getConfig().getBoolean("chunk-remover.clear-entities", true)) {
            for (Entity entity : world.getChunkAt(chunkX, chunkZ).getEntities()) {
                if (!(entity instanceof Player)) {
                    entity.remove();
                }
            }
        }

        int columnsPerTick = plugin.getConfig().getInt("chunk-remover.columns-per-tick", 0);
        if (columnsPerTick <= 0) {
            int removed = deleteColumns(world, minX, minZ, 0, 16, protectedMaterials);
            plugin.chunkUndo().setBlockCount(snapshot, removed);
            finish(player, clicked, chunkX, chunkZ, removed, snapshot);
        } else {
            // Sweep the chunk away a few columns per tick.
            int[] state = {0, 0}; // next column index, blocks removed
            BukkitTask[] task = new BukkitTask[1];
            task[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
                int from = state[0];
                int to = Math.min(16, from + columnsPerTick);
                state[1] += deleteColumns(world, minX, minZ, from, to, protectedMaterials);
                state[0] = to;
                if (to >= 16) {
                    task[0].cancel();
                    plugin.chunkUndo().setBlockCount(snapshot, state[1]);
                    finish(player, clicked, chunkX, chunkZ, state[1], snapshot);
                }
            }, 0L, 1L);
        }
    }

    private int deleteColumns(World world, int minX, int minZ, int fromColumn, int toColumn,
                              Set<Material> protectedMaterials) {
        int removed = 0;
        int minY = world.getMinHeight();
        int maxY = world.getMaxHeight();
        for (int cx = fromColumn; cx < toColumn; cx++) {
            for (int cz = 0; cz < 16; cz++) {
                int x = minX + cx;
                int z = minZ + cz;
                for (int y = minY; y < maxY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    Material type = block.getType();
                    if (type == Material.AIR || type == Material.CAVE_AIR
                            || type == Material.VOID_AIR || protectedMaterials.contains(type)) {
                        continue;
                    }
                    block.setType(Material.AIR, false);
                    removed++;
                }
            }
        }
        return removed;
    }

    private void finish(Player player, Block clicked, int chunkX, int chunkZ, int removed,
                        ChunkUndoManager.Entry snapshot) {
        Location loc = clicked.getLocation().add(0.5, 0.5, 0.5);
        if (plugin.chunkParticles()) {
            Particle particle = PresetManager.resolveParticle("EXPLOSION");
            if (particle != null) {
                clicked.getWorld().spawnParticle(particle, loc, 12, 4, 2, 4, 0);
            }
        }
        if (plugin.chunkSound()) {
            clicked.getWorld().playSound(loc, "entity.generic.explode", 1.0f, 0.7f);
        }
        TextUtil.actionBar(player, "<red>Chunk deleted <gray>(" + chunkX + ", " + chunkZ
                + ") - <white>" + removed + "</white> blocks removed."
                + (snapshot != null
                        ? " <gray>Chunk Restorer can undo it." : ""));
    }

    static List<String> protectedNames(BadUtilsPlugin plugin) {
        return plugin.getConfig().getStringList("chunk-remover.protected-materials");
    }
}
