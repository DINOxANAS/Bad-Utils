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

public class ItemsGui extends GuiBase implements Listener {

    public ItemsGui(BadUtilsPlugin plugin, GuiManager gui) {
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

        if (holder instanceof ItemsHolder) {
            clickItemsGui(player, slot);
        } else if (holder instanceof EffectsSettingsHolder) {
            clickEffectsSettings(player, slot);
        }
    }

    static class ItemsHolder extends BaseHolder {
    }

    static class EffectsSettingsHolder extends BaseHolder {
    }

    public void openItemsGui(Player player) {
        if (!adminOnly(player)) {
            return;
        }
        ItemsHolder holder = new ItemsHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>BAD Utils Items</bold></gold>"));
        holder.inventory = inv;
        fill(inv);

        inv.setItem(4, TextUtil.item(Material.BOOK, "<gold><bold>BAD Utils</bold></gold>", List.of(
                "<gray>Recording tools. Click an item",
                "<gray>below to get it.")));
        inv.setItem(10, withGetLore(plugin.items().chunkRemover()));
        inv.setItem(12, withGetLore(plugin.items().chunkRestorer()));
        inv.setItem(14, withGetLore(plugin.items().freezeClock()));
        inv.setItem(16, withGetLore(plugin.items().directorRemote()));

        inv.setItem(18, withGetLore(plugin.items().explosionRemote()));
        inv.setItem(20, withGetLore(plugin.items().explosionRestorer()));
        inv.setItem(22, withGetLore(plugin.items().mobController()));
        inv.setItem(24, TextUtil.item(Material.NETHER_STAR, "<gold>Director Presets</gold>",
                List.of("<gray>Open the preset GUI.")));
        inv.setItem(26, TextUtil.item(Material.FIREWORK_ROCKET, "<gold>Scenes</gold>",
                List.of("<gray>Preset sequences with delays.")));
        inv.setItem(28, TextUtil.item(Material.ICE, "<aqua>Frozen List</aqua>",
                List.of("<gray>See and unfreeze frozen players/mobs.")));
        inv.setItem(30, TextUtil.item(Material.FIREWORK_STAR, "<light_purple>Effects Settings</light_purple>",
                List.of("<gray>Toggle every particle and sound.")));

        List<Preset> all = plugin.presets().all();
        for (int i = 0; i < Math.min(8, all.size()); i++) {
            inv.setItem(36 + i, withGetLore(plugin.items().presetItem(all.get(i))));
        }
        if (all.isEmpty()) {
            inv.setItem(40, TextUtil.item(Material.BARRIER, "<red>No presets yet", List.of(
                    "<gray>Create one in Director Presets.")));
        } else if (all.size() > 8) {
            inv.setItem(44, TextUtil.item(Material.PAPER, "<gray>+" + (all.size() - 8) + " more presets",
                    List.of("<gray>See them all in Director Presets.")));
        }

        inv.setItem(47, TextUtil.item(Material.REPEATER, "<white>Reload</white>",
                List.of("<gray>Reload config + presets.")));
        inv.setItem(51, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    public void openEffectsSettings(Player player) {
        if (!adminOnly(player)) {
            return;
        }
        EffectsSettingsHolder holder = new EffectsSettingsHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<light_purple><bold>Particles & Sounds</bold></light_purple>"));
        holder.inventory = inv;
        fill(inv);

        inv.setItem(11, toggle(Material.FIREWORK_STAR, "ALL Particles (master)",
                plugin.getConfig().getBoolean("effects.particles", true)));
        inv.setItem(15, toggle(Material.NOTE_BLOCK, "ALL Sounds (master)",
                plugin.getConfig().getBoolean("effects.sounds", true)));

        inv.setItem(19, toggle(Material.TNT, "Chunk Remover Particles",
                plugin.getConfig().getBoolean("chunk-remover.particles", true)));
        inv.setItem(21, toggle(Material.TNT, "Chunk Remover Sound",
                plugin.getConfig().getBoolean("chunk-remover.sound", true)));
        inv.setItem(23, toggle(Material.SNOWBALL, "Freeze Particles",
                plugin.getConfig().getBoolean("freeze-clock.particles", true)));
        inv.setItem(25, toggle(Material.ICE, "Freeze Sound",
                plugin.getConfig().getBoolean("freeze-clock.sound", true)));

        inv.setItem(28, toggle(Material.FIREWORK_ROCKET, "Preset Particles",
                plugin.getConfig().getBoolean("director.preset-particles", true)));
        inv.setItem(30, toggle(Material.JUKEBOX, "Preset Sounds",
                plugin.getConfig().getBoolean("director.preset-sounds", true)));
        inv.setItem(32, toggle(Material.LEVER, "GUI Click Sounds",
                plugin.getConfig().getBoolean("gui.click-sounds", true)));

        inv.setItem(37, toggle(Material.FIRE_CHARGE, "Explosion Particles",
                plugin.getConfig().getBoolean("explosion.particles", true)));
        inv.setItem(39, toggle(Material.TNT, "Explosion Sound",
                plugin.getConfig().getBoolean("explosion.sound", true)));
        inv.setItem(41, toggle(Material.HEART_OF_THE_SEA, "Mob Control Particles",
                plugin.getConfig().getBoolean("mob-controller.particles", true)));
        inv.setItem(43, toggle(Material.LEAD, "Mob Control Sound",
                plugin.getConfig().getBoolean("mob-controller.sound", true)));
        inv.setItem(34, toggle(Material.GLOWSTONE_DUST, "Controlled Mob Glow",
                plugin.mobControl().glowEnabled()));

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back", List.of()));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickItemsGui(Player player, int slot) {
        switch (slot) {
            case 10 -> giveAndTell(player, plugin.items().chunkRemover(), "Chunk Remover");
            case 12 -> giveAndTell(player, plugin.items().chunkRestorer(), "Chunk Restorer");
            case 14 -> giveAndTell(player, plugin.items().freezeClock(), "Freeze Clock");
            case 16 -> giveAndTell(player, plugin.items().directorRemote(), "Director Remote");
            case 18 -> giveAndTell(player, plugin.items().explosionRemote(), "Explosion Remote");
            case 20 -> giveAndTell(player, plugin.items().explosionRestorer(), "Explosion Restorer");
            case 22 -> giveAndTell(player, plugin.items().mobController(), "Mob Controller");
            case 24 -> later(() -> gui.openPresetList(player, 0));
            case 26 -> later(() -> gui.openSceneList(player));
            case 28 -> later(() -> gui.openFrozenList(player));
            case 30 -> later(() -> openEffectsSettings(player));
            case 47 -> {
                plugin.reloadAll();
                TextUtil.actionBar(player, "<green>BAD Utils reloaded (config + presets).");
                later(() -> openItemsGui(player));
            }
            case 51 -> player.closeInventory();
            default -> {
                if (slot >= 36 && slot < 44) {
                    List<Preset> all = plugin.presets().all();
                    int index = slot - 36;
                    if (index < all.size()) {
                        giveAndTell(player, plugin.items().presetItem(all.get(index)),
                                TextUtil.plain(all.get(index).name));
                    }
                }
            }
        }
    }

    private void clickEffectsSettings(Player player, int slot) {
        String path = switch (slot) {
            case 11 -> "effects.particles";
            case 15 -> "effects.sounds";
            case 19 -> "chunk-remover.particles";
            case 21 -> "chunk-remover.sound";
            case 23 -> "freeze-clock.particles";
            case 25 -> "freeze-clock.sound";
            case 28 -> "director.preset-particles";
            case 30 -> "director.preset-sounds";
            case 32 -> "gui.click-sounds";
            case 37 -> "explosion.particles";
            case 39 -> "explosion.sound";
            case 41 -> "mob-controller.particles";
            case 43 -> "mob-controller.sound";
            case 34 -> "mob-controller.glow-controlled";
            default -> null;
        };
        if (path != null) {
            boolean now = !plugin.getConfig().getBoolean(path, true);
            plugin.getConfig().set(path, now);
            plugin.saveConfig();
            if (path.equals("mob-controller.glow-controlled")) {
                plugin.mobControl().refreshGlow();
            }
            TextUtil.actionBar(player, "<light_purple>" + path + ": "
                    + (now ? "<green>ON" : "<red>OFF"));
            later(() -> openEffectsSettings(player));
        } else if (slot == 45) {
            later(() -> openItemsGui(player));
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

}
