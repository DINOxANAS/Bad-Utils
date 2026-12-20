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

public class ExplosionGui extends GuiBase implements Listener {

    public ExplosionGui(BadUtilsPlugin plugin, GuiManager gui) {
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

        if (holder instanceof ExplosionListHolder) {
            clickExplosionList(player, slot, event);
        } else if (holder instanceof ExplosionEditorHolder editor) {
            clickExplosionEditor(player, editor, slot, event);
        } else if (holder instanceof ExplosionConfirmHolder confirm) {
            if (slot == 11 && adminOnly(player)) {
                plugin.explosions().remove(confirm.presetId);
                plugin.explosions().save();
                TextUtil.actionBar(player, "<red>Explosion preset deleted.");
                later(() -> openExplosionList(player));
            } else if (slot == 15) {
                later(() -> openExplosionList(player));
            }
        } else if (holder instanceof ExplosionUndoHolder) {
            clickExplosionUndo(player, slot, event);
        }
    }

    static class ExplosionListHolder extends BaseHolder {
    }

    static class ExplosionEditorHolder extends BaseHolder {
        final ExplosionPreset draft;
        final boolean isNew;
        ExplosionEditorHolder(ExplosionPreset draft, boolean isNew) {
            this.draft = draft;
            this.isNew = isNew;
        }
    }

    static class ExplosionConfirmHolder extends BaseHolder {
        final String presetId;
        ExplosionConfirmHolder(String presetId) { this.presetId = presetId; }
    }

    static class ExplosionUndoHolder extends BaseHolder {
    }

    public void openExplosionList(Player player) {
        ExplosionListHolder holder = new ExplosionListHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<red><bold>Explosion Presets</bold></red>"));
        holder.inventory = inv;
        fill(inv);

        List<ExplosionPreset> all = plugin.explosions().all();
        for (int i = 0; i < Math.min(45, all.size()); i++) {
            ExplosionPreset p = all.get(i);
            Material icon = Material.matchMaterial(p.icon);
            if (icon == null) icon = Material.TNT;
            boolean armed = plugin.explosions().isArmed(player, p);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Radius: <white>" + p.radius
                    + "</white> <gray>Fuse: <white>" + p.fuseSeconds + "s");
            List<String> flags = new ArrayList<>();
            if (p.blockDamage) flags.add("Block damage");
            if (p.fire) flags.add("Fire");
            if (p.entityDamage) flags.add("Entity damage");
            if (p.knockback) flags.add("Knockback");
            if (p.particles) flags.add("Particles");
            if (p.sound) flags.add("Sound");
            lore.add("<gray>" + (flags.isEmpty() ? "No effects" : String.join(", ", flags)));
            if (armed) {
                lore.add("<green>✔ Armed - left-click the remote to fire");
            }
            lore.add("<dark_gray>Permission: " + p.permissionNode());
            if (!plugin.canUseExplosion(player, p)) {
                lore.add("<red>✘ No permission to use this preset");
            }
            lore.add("");
            lore.add("<green>Left-click: <gray>arm this preset");
            lore.add("<yellow>Shift + left-click: <gray>edit");
            lore.add("<yellow>Q: <gray>get this preset as an item");
            lore.add("<red>Shift + right-click: <gray>delete");
            ItemStack stack = TextUtil.item(icon,
                    p.name.isEmpty() ? "<red>Explosion</red>" : p.name, lore);
            if (armed) {
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    glow(meta);
                    stack.setItemMeta(meta);
                }
            }
            inv.setItem(i, stack);
        }
        if (all.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No explosion presets yet",
                    List.of("<gray>Click <green>Create Preset</green><gray> below.")));
        }
        inv.setItem(47, TextUtil.item(Material.ANVIL, "<green><bold>Create Preset</bold></green>",
                List.of("<gray>Make a new explosion preset.")));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickExplosionList(Player player, int slot, InventoryClickEvent event) {
        List<ExplosionPreset> all = plugin.explosions().all();
        if (slot < 45 && slot < all.size()) {
            ExplosionPreset preset = all.get(slot);
            boolean admin = plugin.isAdmin(player);
            if (event.getClick() == ClickType.DROP) {
                if (!admin) { noPerm(player, "getting preset items"); return; }
                giveAndTell(player, plugin.items().explosionPresetItem(preset),
                        TextUtil.plain(preset.name));
            } else if (event.isShiftClick() && event.isLeftClick()) {
                if (!admin) { noPerm(player, "editing presets"); return; }
                later(() -> openExplosionEditor(player, preset.copy(), false));
            } else if (event.isShiftClick() && event.isRightClick()) {
                if (!admin) { noPerm(player, "deleting presets"); return; }
                later(() -> openExplosionConfirmDelete(player, preset.id));
            } else if (event.isLeftClick()) {
                if (!plugin.canUseExplosion(player, preset)) {
                    noPerm(player, "this preset");
                    return;
                }
                plugin.explosions().arm(player, preset);
                player.closeInventory();
            }
        } else if (slot == 47) {
            if (!adminOnly(player)) {
                return;
            }
            plugin.chatInput().request(player,
                    "<gold>Type a name for the new explosion preset.</gold>",
                    text -> {
                        if (text.equalsIgnoreCase("cancel") || text.equalsIgnoreCase("none")
                                || text.isBlank()) {
                            openExplosionList(player);
                            return;
                        }
                        ExplosionPreset draft = new ExplosionPreset(
                                plugin.explosions().uniqueId(text));
                        draft.name = text;
                        openExplosionEditor(player, draft, true);
                    });
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

    private void openExplosionConfirmDelete(Player player, String presetId) {
        ExplosionConfirmHolder holder = new ExplosionConfirmHolder(presetId);
        Inventory inv = Bukkit.createInventory(holder, 27,
                TextUtil.parse("<red><bold>Delete Explosion Preset?</bold></red>"));
        holder.inventory = inv;
        fill(inv);
        ExplosionPreset preset = plugin.explosions().get(presetId);
        String name = preset == null ? presetId : TextUtil.plain(preset.name);
        inv.setItem(11, TextUtil.item(Material.RED_WOOL, "<red><bold>Yes, delete</bold></red>",
                List.of("<gray>Delete <white>" + name + "</white><gray> forever.")));
        inv.setItem(15, TextUtil.item(Material.GREEN_WOOL, "<green><bold>No, keep it</bold></green>",
                List.of()));
        player.openInventory(inv);
    }

    public void openExplosionEditor(Player player, ExplosionPreset draft, boolean isNew) {
        if (!adminOnly(player)) {
            return;
        }
        ExplosionEditorHolder holder = new ExplosionEditorHolder(draft, isNew);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<red><bold>Edit Explosion Preset</bold></red>"));
        holder.inventory = inv;
        fill(inv);
        ExplosionPreset p = draft;

        inv.setItem(0, field(Material.NAME_TAG, "Preset Name", p.name,
                "<green>Left-click: <gray>type a name in chat",
                "<gray>MiniMessage works."));
        Material icon = Material.matchMaterial(p.icon);
        inv.setItem(1, field(icon == null ? Material.TNT : icon, "Icon",
                "<white>" + pretty(p.icon),
                "<green>Left / right-click: <gray>cycle icons",
                "<yellow>Shift + left-click: <gray>type a material name"));
        inv.setItem(2, field(Material.TNT, "Radius / Power",
                "<white>" + p.radius,
                "<green>Left / right-click: <gray>+/- 0.5",
                "<yellow>Shift + click: <gray>+/- 5",
                "<gray>TNT is 4. Big radius = lag spike."));
        inv.setItem(3, field(Material.CLOCK, "Fuse Delay",
                "<white>" + p.fuseSeconds + "s",
                "<green>Left / right-click: <gray>+/- 1 second"));
        inv.setItem(4, toggle(Material.GRASS_BLOCK, "Block Damage", p.blockDamage));
        inv.setItem(5, toggle(Material.FLINT_AND_STEEL, "Set Fire", p.fire));
        inv.setItem(6, toggle(Material.IRON_SWORD, "Entity Damage", p.entityDamage));
        inv.setItem(7, toggle(Material.FEATHER, "Knockback", p.knockback));
        inv.setItem(8, toggle(Material.FIREWORK_STAR, "Particles", p.particles));
        inv.setItem(9, toggle(Material.NOTE_BLOCK, "Sound", p.sound));
        inv.setItem(10, field(Material.NAME_TAG, "Item Name",
                p.itemName.isBlank() ? "<dark_gray>Same as preset name" : p.itemName,
                "<green>Left-click: <gray>type in chat (MiniMessage)",
                "<red>Right-click: <gray>use preset name"));
        inv.setItem(11, field(Material.WRITABLE_BOOK, "Item Lore",
                p.itemLore.isEmpty() ? "<dark_gray>Default line"
                        : "<white>" + p.itemLore.size() + " line(s)",
                "<green>Left-click: <gray>type lore, lines split with |",
                "<red>Right-click: <gray>default lore"));
        inv.setItem(12, toggle(Material.GLOWSTONE_DUST, "Item Glow", p.itemGlow));
        inv.setItem(13, field(Material.PAINTING, "Item Model Data",
                "<white>" + p.itemModelData,
                "<green>Left / right-click: <gray>+/- 1 (resource packs)",
                "<yellow>Shift + click: <gray>+/- 100"));
        inv.setItem(14, field(Material.TRIPWIRE_HOOK, "Permission",
                "<white>" + p.permissionNode(),
                "<gray>Who may use this preset / its item.",
                "<gray>Op by default. Give this node to let",
                "<gray>someone use only this preset.",
                "<green>Left-click: <gray>custom node",
                "<red>Right-click: <gray>default node"));
        inv.setItem(20, TextUtil.item(Material.FIRE_CHARGE, "<red>Test Fire</red>",
                List.of("<gray>Close and explode where you aim",
                        "<gray>with these settings (unsaved ok).")));
        inv.setItem(22, TextUtil.item(Material.CHEST, "<gold>Get Preset Item</gold>",
                List.of("<gray>Saves and gives you an item for",
                        "<gray>this preset. Right-click it to fire.")));

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back",
                List.of("<gray>Discard unsaved changes.")));
        inv.setItem(49, TextUtil.item(Material.EMERALD_BLOCK, "<green><bold>Save Preset</bold></green>",
                List.of("<gray>Saves to explosion-presets.yml.")));
        if (!isNew) {
            inv.setItem(53, TextUtil.item(Material.TNT, "<red>Delete Preset", List.of()));
        }
        player.openInventory(inv);
    }

    private void clickExplosionEditor(Player player, ExplosionEditorHolder holder, int slot,
                                      InventoryClickEvent event) {
        ExplosionPreset p = holder.draft;
        boolean shift = event.isShiftClick();
        boolean right = event.isRightClick();
        Runnable refresh = () -> later(() -> openExplosionEditor(player, p, holder.isNew));

        switch (slot) {
            case 0 -> {
                if (right) {
                    p.name = "";
                    refresh.run();
                } else {
                    plugin.chatInput().request(player, "<gold>Type the preset name.</gold>",
                            text -> {
                                if (text.equalsIgnoreCase("none")) {
                                    p.name = "";
                                } else if (!text.equalsIgnoreCase("cancel")) {
                                    p.name = text;
                                }
                                openExplosionEditor(player, p, holder.isNew);
                            });
                }
            }
            case 1 -> {
                if (shift) {
                    plugin.chatInput().request(player,
                            "<gold>Type a material name for the icon, e.g. <white>TNT</white><gold>.</gold>",
                            text -> {
                                if (!text.equalsIgnoreCase("cancel")) {
                                    Material material = Material.matchMaterial(text.trim());
                                    if (material != null && material.isItem()) {
                                        p.icon = material.name();
                                    } else {
                                        TextUtil.actionBar(player, "<red>Unknown material: " + text);
                                    }
                                }
                                openExplosionEditor(player, p, holder.isNew);
                            });
                } else {
                    Material current = Material.matchMaterial(p.icon);
                    int index = current == null ? 0 : ICONS.indexOf(current);
                    index = Math.floorMod(index + (right ? -1 : 1), ICONS.size());
                    p.icon = ICONS.get(index).name();
                    refresh.run();
                }
            }
            case 2 -> {
                double delta = (shift ? 5.0 : 0.5) * (right ? -1 : 1);
                p.radius = Math.max(0.5, Math.min(30.0, p.radius + delta));
                refresh.run();
            }
            case 3 -> {
                p.fuseSeconds = Math.max(0, Math.min(30, p.fuseSeconds + (right ? -1 : 1)));
                refresh.run();
            }
            case 4 -> { p.blockDamage = !p.blockDamage; refresh.run(); }
            case 5 -> { p.fire = !p.fire; refresh.run(); }
            case 6 -> { p.entityDamage = !p.entityDamage; refresh.run(); }
            case 7 -> { p.knockback = !p.knockback; refresh.run(); }
            case 8 -> { p.particles = !p.particles; refresh.run(); }
            case 9 -> { p.sound = !p.sound; refresh.run(); }
            case 10 -> {
                if (right) {
                    p.itemName = "";
                    refresh.run();
                } else {
                    plugin.chatInput().request(player,
                            "<gold>Type the item name (MiniMessage).</gold>",
                            text -> {
                                if (text.equalsIgnoreCase("none")) {
                                    p.itemName = "";
                                } else if (!text.equalsIgnoreCase("cancel")) {
                                    p.itemName = text;
                                }
                                openExplosionEditor(player, p, holder.isNew);
                            });
                }
            }
            case 11 -> loreInput(player, right, lines -> p.itemLore = lines, refresh);
            case 12 -> { p.itemGlow = !p.itemGlow; refresh.run(); }
            case 13 -> {
                int delta = (shift ? 100 : 1) * (right ? -1 : 1);
                p.itemModelData = Math.max(0, p.itemModelData + delta);
                refresh.run();
            }
            case 14 -> permissionInput(player, right,
                    value -> p.permission = value, refresh);
            case 20 -> {
                player.closeInventory();
                plugin.explosions().fire(player, p);
            }
            case 22 -> {
                if (saveExplosionDraft(player, holder)) {
                    giveAndTell(player, plugin.items().explosionPresetItem(p),
                            TextUtil.plain(p.name));
                    refresh.run();
                }
            }
            case 45 -> later(() -> openExplosionList(player));
            case 49 -> {
                if (saveExplosionDraft(player, holder)) {
                    TextUtil.actionBar(player, "<green>Explosion preset saved: <white>"
                            + TextUtil.plain(p.name));
                    later(() -> openExplosionList(player));
                }
            }
            case 53 -> {
                if (!holder.isNew) {
                    later(() -> openExplosionConfirmDelete(player, p.id));
                }
            }
            default -> {
            }
        }
    }

    private boolean saveExplosionDraft(Player player, ExplosionEditorHolder holder) {
        ExplosionPreset p = holder.draft;
        if (TextUtil.plain(p.name).isEmpty()) {
            TextUtil.actionBar(player, "<red>Give the preset a name first.");
            return false;
        }
        if (holder.isNew && plugin.explosions().get(p.id) != null) {
            p.id = plugin.explosions().uniqueId(p.name);
        }
        plugin.explosions().put(p.copy());
        plugin.explosions().save();
        return true;
    }

    public void openExplosionUndoHistory(Player player) {
        ExplosionUndoHolder holder = new ExplosionUndoHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Explosion Undo History</bold></gold>"));
        holder.inventory = inv;
        fill(inv);

        List<ExplosionUndoManager.Entry> history = plugin.explosionUndo().history();
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("MMM d, HH:mm");
        for (int i = 0; i < Math.min(45, history.size()); i++) {
            ExplosionUndoManager.Entry e = history.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>World: <white>" + e.worldName);
            lore.add("<gray>Area: <white>" + e.minX + ", " + e.minY + ", " + e.minZ
                    + "</white> <dark_gray>(" + e.sizeX + "x" + e.sizeY + "x" + e.sizeZ + ")");
            if (!e.presetName.isEmpty()) {
                lore.add("<gray>Preset: <white>" + e.presetName
                        + "</white> <gray>radius <white>" + e.radius);
            }
            lore.add("<gray>Exploded: <white>" + format.format(new java.util.Date(e.timeMillis))
                    + (e.explodedBy.isEmpty() ? "" : "</white> <gray>by <white>" + e.explodedBy));
            lore.add("");
            lore.add("<green>Left-click: <gray>restore this area");
            lore.add("<red>Shift + right-click: <gray>delete snapshot");
            lore.add("<dark_gray>Restoring overwrites whatever is");
            lore.add("<dark_gray>in the area right now.");
            inv.setItem(i, TextUtil.item(Material.CLOCK,
                    "<gold>Explosion " + e.minX + ", " + e.minZ
                            + (i == 0 ? " <yellow>(latest)</yellow>" : ""), lore));
        }
        if (history.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No snapshots yet", List.of(
                    "<gray>Fire a block-damaging explosion",
                    "<gray>and it will show up here.")));
        }
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickExplosionUndo(Player player, int slot, InventoryClickEvent event) {
        List<ExplosionUndoManager.Entry> history = plugin.explosionUndo().history();
        if (slot < 45 && slot < history.size()) {
            ExplosionUndoManager.Entry entry = history.get(slot);
            if (!plugin.canUseItem(player, Items.EXPLOSION_RESTORER)
                    || !plugin.canAction(player, "badutils.action.explosion.undo")) {
                noPerm(player, "the Explosion Restorer");
                return;
            }
            if (event.isShiftClick() && event.isRightClick()) {
                if (!adminOnly(player)) {
                    return;
                }
                plugin.explosionUndo().deleteSnapshot(entry);
                TextUtil.actionBar(player, "<red>Snapshot deleted.");
                later(() -> openExplosionUndoHistory(player));
            } else if (event.isLeftClick()) {
                player.closeInventory();
                plugin.explosionUndo().restore(player, entry);
            }
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

}
