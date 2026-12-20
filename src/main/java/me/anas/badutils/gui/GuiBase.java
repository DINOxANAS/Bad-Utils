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

// Shared GUI plumbing: holders, filler, field/toggle rendering and
// navigation helpers. One subclass per GUI area; GuiManager is the
// facade callers talk to.
public abstract class GuiBase {

    protected abstract static class BaseHolder implements InventoryHolder {
        Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    protected final BadUtilsPlugin plugin;
    protected final GuiManager gui;

    protected GuiBase(BadUtilsPlugin plugin, GuiManager gui) {
        this.plugin = plugin;
        this.gui = gui;
    }

    protected static final List<Material> ICONS = List.of(
            Material.PAPER, Material.NETHER_STAR, Material.CLOCK, Material.COMPASS,
            Material.TNT, Material.LIGHTNING_ROD, Material.ENDER_EYE, Material.DRAGON_HEAD,
            Material.WITHER_SKELETON_SKULL, Material.BELL, Material.FIREWORK_ROCKET,
            Material.TOTEM_OF_UNDYING, Material.COMMAND_BLOCK, Material.BARRIER,
            Material.REDSTONE_TORCH, Material.BOOK, Material.DIAMOND_SWORD,
            Material.GOLDEN_APPLE, Material.BEACON, Material.END_CRYSTAL,
            Material.HEART_OF_THE_SEA, Material.SKELETON_SKULL, Material.ZOMBIE_HEAD,
            Material.CREEPER_HEAD, Material.ENDER_PEARL, Material.BLAZE_ROD);

    protected boolean adminOnly(Player player) {
        if (plugin.isAdmin(player)) {
            return true;
        }
        TextUtil.actionBar(player, "<red>You need the badutils.admin permission for that.");
        return false;
    }

    protected void noPerm(Player player, String what) {
        TextUtil.actionBar(player, "<red>You don't have permission for " + what + ".");
    }

    protected ItemStack withGetLore(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
            if (meta.lore() != null) {
                lore.addAll(meta.lore());
            }
            lore.add(TextUtil.parse("").decoration(
                    net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            lore.add(TextUtil.parse("<green>Click to get this item").decoration(
                    net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    protected ItemStack field(Material material, String label, String value, String... help) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Current: " + value);
        lore.add("");
        lore.addAll(List.of(help));
        return TextUtil.item(material, "<gold>" + label, lore);
    }

    protected ItemStack textField(Material material, String label, String value, String... extra) {
        List<String> lore = new ArrayList<>();
        lore.add(value.isEmpty()
                ? "<gray>Current: <dark_gray>Not set"
                : "<gray>Current: <white>" + TextUtil.truncate(value, 36));
        lore.add("");
        lore.add("<green>Left-click: <gray>type in chat (MiniMessage)");
        lore.add("<red>Right-click: <gray>clear");
        lore.add("<gray>Placeholders: <white>%player%</white><gray>, <white>%executor%</white>");
        lore.addAll(List.of(extra));
        return TextUtil.item(material, "<gold>" + label, lore);
    }

    protected ItemStack toggle(Material material, String label, boolean on) {
        return TextUtil.item(material, "<gold>" + label, List.of(
                on ? "<green>✔ ON" : "<red>✘ OFF",
                "",
                "<green>Left-click: <gray>toggle"));
    }

    protected void loreInput(Player player, boolean clear,
                           java.util.function.Consumer<List<String>> setter,
                           Runnable refresh) {
        if (clear) {
            setter.accept(new ArrayList<>());
            refresh.run();
            return;
        }
        plugin.chatInput().request(player,
                "<gold>Type the item lore. Separate lines with <white>|</white><gold>, "
                        + "MiniMessage works. Type <white>none</white><gold> for the default line.</gold>",
                text -> {
                    if (text.equalsIgnoreCase("none")) {
                        setter.accept(new ArrayList<>());
                    } else if (!text.equalsIgnoreCase("cancel")) {
                        List<String> lines = new ArrayList<>();
                        for (String line : text.split("\\|")) {
                            lines.add(line.trim());
                        }
                        setter.accept(lines);
                    }
                    refresh.run();
                });
    }

    protected void permissionInput(Player player, boolean clear,
                                 java.util.function.Consumer<String> setter,
                                 Runnable refresh) {
        if (clear) {
            setter.accept("");
            refresh.run();
            return;
        }
        plugin.chatInput().request(player,
                "<gold>Type the permission node for this preset, e.g. "
                        + "<white>badutils.preset.boss_fight</white><gold>. "
                        + "Type <white>none</white><gold> for the default node.</gold>",
                text -> {
                    if (text.equalsIgnoreCase("none")) {
                        setter.accept("");
                    } else if (!text.equalsIgnoreCase("cancel")) {
                        String node = text.trim().toLowerCase();
                        if (node.matches("[a-z0-9._*\\-]+")) {
                            setter.accept(node);
                        } else {
                            TextUtil.actionBar(player,
                                    "<red>Invalid permission node: " + node);
                        }
                    }
                    refresh.run();
                });
    }

    protected void giveAndTell(Player player, ItemStack stack, String name) {
        give(player, stack);
        TextUtil.actionBar(player, "<gold>Given: <white>" + name);
    }

    protected void fill(Inventory inv) {
        ItemStack filler = TextUtil.item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, filler);
        }
    }

    protected void glow(ItemMeta meta) {
        Enchantment enchant = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (enchant != null) {
            meta.addEnchant(enchant, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
    }

    protected void give(Player player, ItemStack stack) {
        player.getInventory().addItem(stack).values()
                .forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }

    protected void clickSound(Player player) {
        if (plugin.guiSounds()) {
            player.playSound(player.getLocation(), "ui.button.click", 0.4f, 1.0f);
        }
    }

    protected void later(Runnable runnable) {
        Bukkit.getScheduler().runTask(plugin, runnable);
    }

    protected String cycle(List<String> options, String current, boolean backwards) {
        int index = Math.max(0, options.indexOf(current));
        return options.get(Math.floorMod(index + (backwards ? -1 : 1), options.size()));
    }

    protected float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    protected static String pretty(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String[] parts = raw.toLowerCase().replace('-', '_').split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    protected static String roman(int number) {
        return switch (number) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(number);
        };
    }

}
