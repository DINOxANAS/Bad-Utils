package me.anas.badutils.gui;

import me.anas.badutils.*;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

public class ChunkGui extends GuiBase implements Listener {

    public ChunkGui(BadUtilsPlugin plugin, GuiManager gui) {
        super(plugin, gui);
    }

    @EventHandler
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof BaseHolder) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onClick(InventoryClickEvent event) {
        if (!(event.getView().getTopInventory().getHolder() instanceof BaseHolder holder)) {
            return;
        }
        event.setCancelled(true);
        if (!(event.getWhoClicked() instanceof Player player)) {
            return;
        }
        if (plugin.freeze().isFrozen(player)) {
            // Frozen = statue. A GUI opened before freezing must not
            // still run/edit/delete presets or change settings.
            return;
        }
        if (event.getClickedInventory() != event.getView().getTopInventory()) {
            return;
        }
        int slot = event.getSlot();
        clickSound(player);

        if (holder instanceof ChunkSettingsHolder) {
            clickChunkSettings(player, slot);
        } else if (holder instanceof UndoHolder) {
            clickUndo(player, slot, event);
        }
    }

    static class ChunkSettingsHolder extends BaseHolder {
    }

    static class UndoHolder extends BaseHolder {
    }

    public void openChunkSettings(Player player) {
        if (!plugin.canAction(player, "badutils.action.chunk.settings")) {
            noPerm(player, "chunk settings");
            return;
        }
        ChunkSettingsHolder holder = new ChunkSettingsHolder();
        Inventory inv = Bukkit.createInventory(holder, 27,
                TextUtil.parse("<red><bold>Chunk Remover Settings</bold></red>"));
        holder.inventory = inv;
        fill(inv);

        inv.setItem(1, toggle(Material.BEDROCK, "Delete Bedrock",
                plugin.getConfig().getBoolean("chunk-remover.delete-bedrock", true)));
        inv.setItem(3, toggle(Material.ZOMBIE_HEAD, "Clear Entities In Chunk",
                plugin.getConfig().getBoolean("chunk-remover.clear-entities", true)));
        inv.setItem(5, toggle(Material.FIREWORK_ROCKET, "Particles",
                plugin.getConfig().getBoolean("chunk-remover.particles", true)));
        inv.setItem(7, toggle(Material.NOTE_BLOCK, "Sound",
                plugin.getConfig().getBoolean("chunk-remover.sound", true)));
        int columns = plugin.getConfig().getInt("chunk-remover.columns-per-tick", 0);
        inv.setItem(13, field(Material.CLOCK, "Deletion Speed",
                columns <= 0 ? "<white>Instant" : "<white>" + columns + " columns/tick",
                "<green>Left-click: <gray>cycle speed",
                "<gray>Slower = the chunk visibly",
                "<gray>sweeps away column by column."));
        inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickChunkSettings(Player player, int slot) {
        switch (slot) {
            case 1 -> toggleConfig(player, "chunk-remover.delete-bedrock");
            case 3 -> toggleConfig(player, "chunk-remover.clear-entities");
            case 5 -> toggleConfig(player, "chunk-remover.particles");
            case 7 -> toggleConfig(player, "chunk-remover.sound");
            case 13 -> {
                int[] speeds = {0, 1, 2, 4, 8, 16};
                int current = plugin.getConfig().getInt("chunk-remover.columns-per-tick", 0);
                int index = 0;
                for (int i = 0; i < speeds.length; i++) {
                    if (speeds[i] == current) index = i;
                }
                plugin.getConfig().set("chunk-remover.columns-per-tick",
                        speeds[(index + 1) % speeds.length]);
                plugin.saveConfig();
                later(() -> openChunkSettings(player));
            }
            case 22 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void toggleConfig(Player player, String path) {
        plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path, true));
        plugin.saveConfig();
        later(() -> openChunkSettings(player));
    }

    public void openUndoHistory(Player player) {
        UndoHolder holder = new UndoHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<green><bold>Chunk Undo History</bold></green>"));
        holder.inventory = inv;
        fill(inv);

        List<ChunkUndoManager.Entry> history = plugin.chunkUndo().history();
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("MMM d, HH:mm");
        for (int i = 0; i < Math.min(45, history.size()); i++) {
            ChunkUndoManager.Entry e = history.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>World: <white>" + e.worldName);
            lore.add("<gray>Chunk: <white>" + e.chunkX + ", " + e.chunkZ
                    + "</white> <dark_gray>(blocks " + (e.chunkX << 4) + " to "
                    + ((e.chunkX << 4) + 15) + ", " + (e.chunkZ << 4) + " to "
                    + ((e.chunkZ << 4) + 15) + ")");
            lore.add("<gray>Deleted: <white>" + format.format(new java.util.Date(e.timeMillis))
                    + (e.deletedBy.isEmpty() ? "" : "</white> <gray>by <white>" + e.deletedBy));
            if (e.blockCount >= 0) {
                lore.add("<gray>Blocks removed: <white>" + e.blockCount);
            }
            lore.add("");
            lore.add("<green>Left-click: <gray>restore this chunk");
            lore.add("<red>Shift + right-click: <gray>delete snapshot");
            lore.add("<dark_gray>Restoring overwrites whatever is");
            lore.add("<dark_gray>in the chunk right now.");
            inv.setItem(i, TextUtil.item(Material.CLOCK,
                    "<green>Chunk " + e.chunkX + ", " + e.chunkZ
                            + (i == 0 ? " <gold>(latest)</gold>" : ""), lore));
        }
        if (history.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No snapshots yet", List.of(
                    "<gray>Delete a chunk with the Chunk",
                    "<gray>Remover and it will show up here.")));
        }
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickUndo(Player player, int slot, InventoryClickEvent event) {
        List<ChunkUndoManager.Entry> history = plugin.chunkUndo().history();
        if (slot < 45 && slot < history.size()) {
            ChunkUndoManager.Entry entry = history.get(slot);
            if (!plugin.canUseItem(player, Items.CHUNK_RESTORER)) {
                noPerm(player, "the Chunk Restorer");
                return;
            }
            if (event.isShiftClick() && event.isRightClick()) {
                if (!adminOnly(player)) {
                    return;
                }
                plugin.chunkUndo().deleteSnapshot(entry);
                TextUtil.actionBar(player, "<red>Snapshot deleted.");
                later(() -> openUndoHistory(player));
            } else if (event.isLeftClick()) {
                player.closeInventory();
                plugin.chunkUndo().restore(player, entry);
            }
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

}
