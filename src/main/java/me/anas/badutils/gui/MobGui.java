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

public class MobGui extends GuiBase implements Listener {

    public MobGui(BadUtilsPlugin plugin, GuiManager gui) {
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

        if (holder instanceof MobControlHolder mobControl) {
            clickMobControl(player, mobControl, slot, event);
        } else if (holder instanceof ControlledListHolder) {
            clickControlledList(player, slot, event);
        } else if (holder instanceof PoseHolder poses) {
            clickPoses(player, poses, slot);
        } else if (holder instanceof FormationHolder formations) {
            clickFormations(player, formations, slot, event);
        }
    }

    static class MobControlHolder extends BaseHolder {
        final UUID focusMobId;
        MobControlHolder(UUID focusMobId) { this.focusMobId = focusMobId; }
    }

    static class ControlledListHolder extends BaseHolder {
    }

    static class PoseHolder extends BaseHolder {
        final UUID focusMobId;
        PoseHolder(UUID focusMobId) { this.focusMobId = focusMobId; }
    }

    static class FormationHolder extends BaseHolder {
        final UUID focusMobId;
        FormationHolder(UUID focusMobId) { this.focusMobId = focusMobId; }
    }

    public void openMobControl(Player player, java.util.UUID focusMobId) {
        MobControlHolder holder = new MobControlHolder(focusMobId);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<yellow><bold>Mob Controller</bold></yellow>"));
        holder.inventory = inv;
        fill(inv);

        List<org.bukkit.entity.Mob> controlled = plugin.mobControl().controlledBy(player);
        org.bukkit.entity.Entity focus = focusMobId == null ? null : Bukkit.getEntity(focusMobId);
        String focusName = focus == null ? "No mob selected"
                : FreezeManager.displayName(focus);
        Material egg = focus == null ? Material.LEAD
                : Material.matchMaterial(focus.getType().name() + "_SPAWN_EGG");
        inv.setItem(4, TextUtil.item(egg == null ? Material.NAME_TAG : egg,
                "<yellow>" + focusName, List.of(
                        "<gray>Controlling <white>" + controlled.size() + "</white> mob(s).",
                        "<gray>Active group: <white>"
                                + plugin.mobControl().activeGroup(player) + "</white> <gray>("
                                + plugin.mobControl().activeMobs(player).size() + " mob(s)).",
                        "<gray>Buttons below apply to the <white>active group</white><gray>.",
                        "",
                        "<gray>Left-click a block with the controller:",
                        "<gray>mobs move there. Left-click a mob/player:",
                        "<gray>mobs attack it.")));

        inv.setItem(10, TextUtil.item(Material.LEAD, "<green>Follow Me</green>", List.of()));
        inv.setItem(12, TextUtil.item(Material.BARRIER, "<gold>Stay Here</gold>", List.of()));
        inv.setItem(14, TextUtil.item(Material.COMPASS, "<white>Wander Freely</white>", List.of()));
        inv.setItem(16, TextUtil.item(Material.IRON_SWORD, "<red>Attack Target...</red>",
                List.of("<gray>Then right-click the mob/player",
                        "<gray>you want them to attack.")));
        inv.setItem(19, TextUtil.item(Material.OAK_SIGN, "<aqua>Move To Point...</aqua>",
                List.of("<gray>Then right-click the block",
                        "<gray>you want them to move to.")));
        inv.setItem(21, TextUtil.item(Material.ENDER_PEARL, "<light_purple>Come To Me</light_purple>",
                List.of("<gray>Teleport them to you.")));
        inv.setItem(23, TextUtil.item(Material.SADDLE, "<yellow>Ride</yellow>",
                List.of("<gray>Ride the selected mob.")));
        inv.setItem(25, TextUtil.item(Material.GOLDEN_APPLE, "<green>Heal</green>", List.of()));
        inv.setItem(28, TextUtil.item(Material.ICE, "<aqua>Freeze / Unfreeze</aqua>", List.of()));
        inv.setItem(30, TextUtil.item(Material.WITHER_SKELETON_SKULL, "<red>Kill</red>", List.of()));
        inv.setItem(32, TextUtil.item(Material.NAME_TAG, "<white>Controlled List</white>",
                List.of("<gray>See every mob you control.")));
        inv.setItem(34, TextUtil.item(Material.SHEARS, "<gray>Release All</gray>",
                List.of("<gray>Stop controlling them.")));
        inv.setItem(37, toggle(Material.GLOWSTONE_DUST, "Controlled Mob Glow",
                plugin.mobControl().glowEnabled()));
        inv.setItem(39, field(Material.GLOW_INK_SAC, "Glow Colour",
                "<white>" + pretty(plugin.mobControl().glowColor()),
                "<green>Left / right-click: <gray>cycle colour",
                "<gray>Outline colour of controlled mobs."));
        inv.setItem(41, field(Material.NAME_TAG, "Active Group",
                "<white>" + plugin.mobControl().activeGroup(player),
                "<green>Left-click: <gray>cycle groups (all = every mob)",
                "<yellow>Shift + left-click: <gray>create / rename group",
                "<gray>Newly selected mobs join the active",
                "<gray>group. Orders hit only that group."));
        inv.setItem(42, TextUtil.item(Material.MAP, "<yellow>Formations</yellow>",
                List.of("<gray>Save/recall group positions.")));
        inv.setItem(43, TextUtil.item(Material.ARMOR_STAND, "<yellow>Poses</yellow>",
                List.of("<gray>Sit, lie, jump, swing, spin...")));

        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickMobControl(Player player, MobControlHolder holder, int slot,
                                 InventoryClickEvent event) {
        if (!plugin.canUseItem(player, Items.MOB_CONTROLLER)) {
            noPerm(player, "the Mob Controller");
            return;
        }
        switch (slot) {
            case 10 -> { plugin.mobControl().orderFollow(player); refreshMobControl(player, holder); }
            case 12 -> { plugin.mobControl().orderStay(player); refreshMobControl(player, holder); }
            case 14 -> { plugin.mobControl().orderWander(player); refreshMobControl(player, holder); }
            case 16 -> {
                plugin.mobControl().setPending(player, MobControlManager.PendingOrder.ATTACK);
                player.closeInventory();
                TextUtil.actionBar(player, "<red>Right-click the mob/player to attack.");
            }
            case 19 -> {
                plugin.mobControl().setPending(player, MobControlManager.PendingOrder.MOVE);
                player.closeInventory();
                TextUtil.actionBar(player, "<aqua>Right-click the block to move to.");
            }
            case 21 -> { plugin.mobControl().comeToMe(player); refreshMobControl(player, holder); }
            case 23 -> {
                org.bukkit.entity.Entity focus = holder.focusMobId == null
                        ? null : Bukkit.getEntity(holder.focusMobId);
                if (focus != null && focus.isValid()) {
                    focus.addPassenger(player);
                    player.closeInventory();
                } else {
                    TextUtil.actionBar(player, "<red>That mob is gone.");
                }
            }
            case 25 -> { plugin.mobControl().healAll(player); refreshMobControl(player, holder); }
            case 28 -> { plugin.mobControl().toggleFreezeAll(player); refreshMobControl(player, holder); }
            case 30 -> { plugin.mobControl().killAll(player); refreshMobControl(player, holder); }
            case 32 -> later(() -> openControlledList(player));
            case 34 -> { plugin.mobControl().releaseAll(player); refreshMobControl(player, holder); }
            case 37 -> {
                if (!adminOnly(player)) {
                    return;
                }
                plugin.getConfig().set("mob-controller.glow-controlled",
                        !plugin.mobControl().glowEnabled());
                plugin.saveConfig();
                plugin.mobControl().refreshGlow();
                refreshMobControl(player, holder);
            }
            case 39 -> {
                if (!adminOnly(player)) {
                    return;
                }
                String[] colours = {"WHITE", "YELLOW", "GOLD", "RED", "DARK_RED",
                        "GREEN", "DARK_GREEN", "AQUA", "DARK_AQUA", "BLUE",
                        "DARK_BLUE", "LIGHT_PURPLE", "DARK_PURPLE", "GRAY",
                        "DARK_GRAY", "BLACK"};
                int index = 0;
                for (int i = 0; i < colours.length; i++) {
                    if (colours[i].equals(plugin.mobControl().glowColor())) index = i;
                }
                plugin.getConfig().set("mob-controller.glow-color",
                        colours[Math.floorMod(index + 1, colours.length)]);
                plugin.saveConfig();
                plugin.mobControl().refreshGlow();
                refreshMobControl(player, holder);
            }
            case 41 -> {
                if (!plugin.canAction(player, "badutils.action.mob.groups")) {
                    noPerm(player, "mob groups");
                } else if (event.isShiftClick()) {
                    plugin.chatInput().request(player,
                            "<gold>Type a group name (creates it, or renames the active group).</gold>",
                            text -> {
                                if (!text.equalsIgnoreCase("cancel")
                                        && !text.equalsIgnoreCase("none") && !text.isBlank()) {
                                    plugin.mobControl().createOrRenameGroup(player, text);
                                }
                                openMobControl(player, holder.focusMobId);
                            });
                } else {
                    String group = plugin.mobControl().cycleGroup(player);
                    TextUtil.actionBar(player, "<yellow>Active group: <white>" + group
                            + "</white> <gray>("
                            + plugin.mobControl().activeMobs(player).size() + " mob(s))");
                    refreshMobControl(player, holder);
                }
            }
            case 42 -> {
                if (!plugin.canAction(player, "badutils.action.mob.formations")) {
                    noPerm(player, "mob formations");
                } else {
                    later(() -> openFormations(player, holder.focusMobId));
                }
            }
            case 43 -> {
                if (!plugin.canAction(player, "badutils.action.mob.poses")) {
                    noPerm(player, "mob poses");
                } else {
                    later(() -> openPoses(player, holder.focusMobId));
                }
            }
            case 49 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void refreshMobControl(Player player, MobControlHolder holder) {
        later(() -> openMobControl(player, holder.focusMobId));
    }

    public void openControlledList(Player player) {
        ControlledListHolder holder = new ControlledListHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<yellow><bold>Controlled Mobs</bold></yellow>"));
        holder.inventory = inv;
        fill(inv);

        List<org.bukkit.entity.Mob> controlled = plugin.mobControl().controlledBy(player);
        for (int i = 0; i < Math.min(45, controlled.size()); i++) {
            org.bukkit.entity.Mob mob = controlled.get(i);
            Material egg = Material.matchMaterial(mob.getType().name() + "_SPAWN_EGG");
            inv.setItem(i, TextUtil.item(egg == null ? Material.NAME_TAG : egg,
                    "<yellow>" + FreezeManager.displayName(mob), List.of(
                            "<gray>Group: <white>" + plugin.mobControl().groupOf(mob),
                            "<gray>Health: <white>" + String.format("%.0f", mob.getHealth()),
                            "",
                            "<green>Left-click: <gray>control GUI",
                            "<red>Shift + right-click: <gray>release")));
        }
        if (controlled.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.LEAD, "<yellow>No mobs controlled", List.of(
                    "<gray>Right-click a mob with the",
                    "<gray>Mob Controller to control it.")));
        }
        inv.setItem(47, TextUtil.item(Material.SHEARS, "<gray>Release All</gray>", List.of()));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickControlledList(Player player, int slot, InventoryClickEvent event) {
        if (!plugin.canUseItem(player, Items.MOB_CONTROLLER)) {
            noPerm(player, "the Mob Controller");
            return;
        }
        List<org.bukkit.entity.Mob> controlled = plugin.mobControl().controlledBy(player);
        if (slot < 45 && slot < controlled.size()) {
            org.bukkit.entity.Mob mob = controlled.get(slot);
            if (event.isShiftClick() && event.isRightClick()) {
                plugin.mobControl().release(player, mob);
                TextUtil.actionBar(player, "<yellow>Released <white>"
                        + FreezeManager.displayName(mob) + "</white>.");
                later(() -> openControlledList(player));
            } else if (event.isLeftClick()) {
                later(() -> openMobControl(player, mob.getUniqueId()));
            }
        } else if (slot == 47) {
            plugin.mobControl().releaseAll(player);
            later(() -> openControlledList(player));
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

    public void openPoses(Player player, UUID focusMobId) {
        PoseHolder holder = new PoseHolder(focusMobId);
        Inventory inv = Bukkit.createInventory(holder, 27,
                TextUtil.parse("<yellow><bold>Mob Poses</bold></yellow>"));
        holder.inventory = inv;
        fill(inv);
        String group = plugin.mobControl().activeGroup(player);
        inv.setItem(4, TextUtil.item(Material.ARMOR_STAND, "<yellow>Poses", List.of(
                "<gray>Apply to group <white>" + group + "</white> ("
                        + plugin.mobControl().activeMobs(player).size() + " mob(s)).",
                "<gray>Some mobs can't sit/lie - they just stop.")));
        inv.setItem(10, TextUtil.item(Material.OAK_STAIRS, "<green>Sit</green>", List.of()));
        inv.setItem(11, TextUtil.item(Material.RED_BED, "<green>Lie Down</green>", List.of()));
        inv.setItem(12, TextUtil.item(Material.SLIME_BALL, "<green>Jump</green>", List.of()));
        inv.setItem(13, TextUtil.item(Material.IRON_SWORD, "<green>Swing Arm</green>", List.of()));
        inv.setItem(14, TextUtil.item(Material.ENDER_EYE, "<green>Look At Me</green>", List.of()));
        inv.setItem(15, TextUtil.item(Material.COMPASS, "<green>Spin</green>", List.of()));
        inv.setItem(16, TextUtil.item(Material.BARRIER, "<gold>Reset Pose</gold>", List.of()));
        inv.setItem(22, TextUtil.item(Material.ARROW, "<white>Back", List.of()));
        player.openInventory(inv);
    }

    private void clickPoses(Player player, PoseHolder holder, int slot) {
        if (!plugin.canUseItem(player, Items.MOB_CONTROLLER)) {
            noPerm(player, "the Mob Controller");
            return;
        }
        String pose = switch (slot) {
            case 10 -> "sit";
            case 11 -> "lie";
            case 12 -> "jump";
            case 13 -> "swing";
            case 14 -> "look";
            case 15 -> "spin";
            case 16 -> "reset";
            default -> null;
        };
        if (pose != null) {
            if (!plugin.canAction(player, "badutils.action.mob.poses")) {
                noPerm(player, "mob poses");
                return;
            }
            plugin.mobControl().applyPose(player, pose);
        } else if (slot == 22) {
            later(() -> openMobControl(player, holder.focusMobId));
        }
    }

    public void openFormations(Player player, UUID focusMobId) {
        FormationHolder holder = new FormationHolder(focusMobId);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<yellow><bold>Formations</bold></yellow>"));
        holder.inventory = inv;
        fill(inv);
        List<String> names = plugin.mobControl().formationNames(player);
        for (int i = 0; i < Math.min(45, names.size()); i++) {
            inv.setItem(i, TextUtil.item(Material.MAP, "<yellow>" + names.get(i), List.of(
                    "<gray>Saved positions relative to you.",
                    "",
                    "<green>Left-click: <gray>recall - group moves into place",
                    "<red>Shift + right-click: <gray>delete")));
        }
        if (names.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.MAP, "<yellow>No formations yet", List.of(
                    "<gray>Arrange your mobs, then click",
                    "<gray><green>Save Formation</green><gray> below.")));
        }
        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back", List.of()));
        inv.setItem(47, TextUtil.item(Material.ANVIL, "<green><bold>Save Formation</bold></green>",
                List.of("<gray>Saves the active group's current",
                        "<gray>positions relative to you.")));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickFormations(Player player, FormationHolder holder, int slot,
                                 InventoryClickEvent event) {
        if (!plugin.canUseItem(player, Items.MOB_CONTROLLER)) {
            noPerm(player, "the Mob Controller");
            return;
        }
        if (!plugin.canAction(player, "badutils.action.mob.formations")) {
            noPerm(player, "mob formations");
            return;
        }
        List<String> names = plugin.mobControl().formationNames(player);
        if (slot < 45 && slot < names.size()) {
            if (event.isShiftClick() && event.isRightClick()) {
                plugin.mobControl().deleteFormation(player, names.get(slot));
                later(() -> openFormations(player, holder.focusMobId));
            } else if (event.isLeftClick()) {
                plugin.mobControl().recallFormation(player, names.get(slot));
                player.closeInventory();
            }
            return;
        }
        switch (slot) {
            case 45 -> later(() -> openMobControl(player, holder.focusMobId));
            case 47 -> plugin.chatInput().request(player,
                    "<gold>Type a name for this formation.</gold>",
                    text -> {
                        if (!text.equalsIgnoreCase("cancel")
                                && !text.equalsIgnoreCase("none") && !text.isBlank()) {
                            plugin.mobControl().saveFormation(player, text);
                        }
                        openFormations(player, holder.focusMobId);
                    });
            case 49 -> player.closeInventory();
            default -> {
            }
        }
    }

}
