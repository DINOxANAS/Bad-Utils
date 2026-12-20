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

public class FreezeGui extends GuiBase implements Listener {

    public FreezeGui(BadUtilsPlugin plugin, GuiManager gui) {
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

        if (holder instanceof FrozenHolder) {
            clickFrozen(player, slot);
        }
    }

    static class FrozenHolder extends BaseHolder {
    }

    public void openFrozenList(Player player) {
        FrozenHolder holder = new FrozenHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<aqua><bold>Frozen</bold></aqua>"));
        holder.inventory = inv;
        fill(inv);

        List<Entity> frozen = plugin.freeze().frozenEntities();
        for (int i = 0; i < Math.min(45, frozen.size()); i++) {
            Entity entity = frozen.get(i);
            ItemStack stack;
            if (entity instanceof Player target) {
                stack = TextUtil.item(Material.PLAYER_HEAD, "<aqua>" + target.getName(),
                        frozenLore("Player", target));
                ItemMeta meta = stack.getItemMeta();
                if (meta instanceof SkullMeta skull) {
                    skull.setOwningPlayer(target);
                    stack.setItemMeta(meta);
                }
            } else {
                Material egg = Material.matchMaterial(entity.getType().name() + "_SPAWN_EGG");
                stack = TextUtil.item(egg == null ? Material.NAME_TAG : egg,
                        "<aqua>" + FreezeManager.displayName(entity),
                        frozenLore("Mob", entity));
            }
            inv.setItem(i, stack);
        }
        if (frozen.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.ICE, "<aqua>Nobody is frozen", List.of(
                    "<gray>Right-click a player or mob with",
                    "<gray>the Freeze Clock to freeze them.")));
        }
        int duration = plugin.freeze().durationFor(player);
        int radius = plugin.freeze().radiusFor(player);
        inv.setItem(45, field(Material.CLOCK, "Freeze Duration",
                duration <= 0 ? "<white>Permanent" : "<white>" + duration + "s",
                "<green>Left-click: <gray>cycle 0/5/10/30/60s",
                "<gray>Applies to new freezes (clock,",
                "<gray>radius and everyone). 0 = manual."));
        inv.setItem(46, TextUtil.item(Material.SNOWBALL, "<aqua>Freeze Radius</aqua>",
                List.of("<gray>Freeze everyone/everything within",
                        "<white>" + radius + "</white> <gray>blocks of you.",
                        "<dark_gray>Needs badutils.action.freeze.radius")));
        inv.setItem(47, TextUtil.item(Material.LAVA_BUCKET, "<red>Unfreeze All", List.of()));
        inv.setItem(48, TextUtil.item(Material.PACKED_ICE, "<aqua>Freeze Everyone Except Me</aqua>",
                List.of("<gray>Freeze all other online players.",
                        "<dark_gray>Needs badutils.action.freeze.everyone")));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        inv.setItem(51, field(Material.COMPASS, "Freeze Radius Size",
                "<white>" + radius + " blocks",
                "<green>Left-click: <gray>cycle 5/10/20/50"));
        player.openInventory(inv);
    }

    private List<String> frozenLore(String kind, Entity entity) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>" + kind);
        long remaining = plugin.freeze().remainingSeconds(entity);
        if (remaining >= 0) {
            lore.add("<gray>Auto-unfreeze in <white>" + remaining + "s");
        }
        lore.add("");
        lore.add("<green>Left-click: <gray>unfreeze");
        return lore;
    }


    private void clickFrozen(Player player, int slot) {
        List<Entity> frozen = plugin.freeze().frozenEntities();
        if (!plugin.canUseItem(player, Items.FREEZE_CLOCK) && slot != 49) {
            noPerm(player, "the Freeze Clock");
        } else if (slot < 45 && slot < frozen.size()) {
            plugin.freeze().unfreeze(frozen.get(slot));
            later(() -> openFrozenList(player));
        } else if (slot == 45) {
            plugin.freeze().cycleDuration(player);
            later(() -> openFrozenList(player));
        } else if (slot == 46) {
            if (!plugin.canAction(player, "badutils.action.freeze.radius")) {
                noPerm(player, "freeze by radius");
            } else {
                plugin.freeze().freezeRadius(player);
                later(() -> openFrozenList(player));
            }
        } else if (slot == 47) {
            plugin.freeze().unfreezeAll();
            TextUtil.actionBar(player, "<aqua>Unfroze everyone.");
            later(() -> openFrozenList(player));
        } else if (slot == 48) {
            if (!plugin.canAction(player, "badutils.action.freeze.everyone")) {
                noPerm(player, "freeze everyone");
            } else {
                plugin.freeze().freezeEveryoneExcept(player);
                later(() -> openFrozenList(player));
            }
        } else if (slot == 49) {
            player.closeInventory();
        } else if (slot == 51) {
            plugin.freeze().cycleRadius(player);
            later(() -> openFrozenList(player));
        }
    }
}
