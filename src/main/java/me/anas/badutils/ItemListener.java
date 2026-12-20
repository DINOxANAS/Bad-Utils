package me.anas.badutils;

import org.bukkit.Bukkit;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public class ItemListener implements Listener {

    private final BadUtilsPlugin plugin;
    private final Map<UUID, Long> lastUse = new HashMap<>();
    private final Map<UUID, Long> chunkCooldown = new HashMap<>();

    public ItemListener(BadUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        boolean right = event.getAction() == Action.RIGHT_CLICK_AIR
                || event.getAction() == Action.RIGHT_CLICK_BLOCK;
        boolean left = event.getAction() == Action.LEFT_CLICK_AIR
                || event.getAction() == Action.LEFT_CLICK_BLOCK;
        if (!right && !left) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItemInMainHand();
        String type = plugin.items().typeOf(held);
        if (type == null) {
            return;
        }
        // Left-click only does something for the Explosion Remote
        // (fire) and Mob Controller (orders); other items swing normally.
        if (left && !Items.EXPLOSION_REMOTE.equals(type)
                && !Items.EXPLOSION_PRESET.equals(type)
                && !Items.MOB_CONTROLLER.equals(type)) {
            return;
        }
        event.setCancelled(true);
        if (plugin.freeze().isFrozen(player)) {
            return;
        }
        if (isDuplicate(player)) {
            return;
        }
        if (!canUse(player, type, held)) {
            TextUtil.actionBar(player,
                    "<red>You don't have permission to use this item.");
            return;
        }
        if (left) {
            handleLeftClick(player, type, held);
        } else {
            handle(player, type, held, event.getClickedBlock());
        }
    }

    private void handleLeftClick(Player player, String type, ItemStack held) {
        switch (type) {
            case Items.EXPLOSION_REMOTE -> plugin.explosions().fireArmed(player);
            case Items.EXPLOSION_PRESET -> {
                ExplosionPreset preset = plugin.explosions()
                        .get(plugin.items().presetIdOf(held));
                if (preset == null) {
                    TextUtil.actionBar(player, "<red>That explosion preset was deleted.");
                } else {
                    plugin.explosions().fire(player, preset);
                }
            }
            case Items.MOB_CONTROLLER -> {
                if (plugin.mobControl().controlledBy(player).isEmpty()) {
                    TextUtil.actionBar(player,
                            "<yellow>Right-click a mob first to control it.");
                    return;
                }
                int range = plugin.getConfig().getInt("mob-controller.range", 50);
                RayTraceResult entityHit = player.rayTraceEntities(range);
                Entity target = entityHit == null ? null : entityHit.getHitEntity();
                if (target instanceof LivingEntity living && !target.equals(player)) {
                    plugin.mobControl().orderAttack(player, living);
                    return;
                }
                RayTraceResult blockHit = player.rayTraceBlocks(range);
                if (blockHit != null && blockHit.getHitBlock() != null) {
                    plugin.mobControl().orderMove(player,
                            blockHit.getHitBlock().getLocation().add(0.5, 1, 0.5));
                }
            }
            default -> {
            }
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }
        Player player = event.getPlayer();
        ItemStack held = player.getInventory().getItemInMainHand();
        String type = plugin.items().typeOf(held);
        if (type == null) {
            return;
        }
        event.setCancelled(true);
        if (plugin.freeze().isFrozen(player)) {
            return;
        }
        if (isDuplicate(player)) {
            return;
        }
        if (!canUse(player, type, held)) {
            TextUtil.actionBar(player,
                    "<red>You don't have permission to use this item.");
            return;
        }
        if (Items.FREEZE_CLOCK.equals(type)) {
            Entity target = event.getRightClicked();
            if (target instanceof LivingEntity && !target.equals(player)) {
                plugin.freeze().toggle(player, target);
            }
        } else if (Items.MOB_CONTROLLER.equals(type)) {
            Entity target = event.getRightClicked();
            if (plugin.mobControl().pendingOrder(player)
                    == MobControlManager.PendingOrder.ATTACK) {
                plugin.mobControl().clearPending(player);
                if (target instanceof LivingEntity living && !target.equals(player)) {
                    plugin.mobControl().orderAttack(player, living);
                }
            } else if (target instanceof Mob mob) {
                plugin.mobControl().select(player, mob);
                plugin.gui().openMobControl(player, mob.getUniqueId());
            } else {
                TextUtil.actionBar(player, "<yellow>You can only control mobs.");
            }
        } else {
            handle(player, type, held, null);
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastUse.remove(event.getPlayer().getUniqueId());
        chunkCooldown.remove(event.getPlayer().getUniqueId());
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        // Preset items can look like placeable blocks (TNT, beacon, ...).
        if (plugin.items().typeOf(event.getItemInHand()) != null) {
            event.setCancelled(true);
        }
    }

    private void handle(Player player, String type, ItemStack held, Block clickedBlock) {
        switch (type) {
            case Items.CHUNK_REMOVER -> {
                if (player.isSneaking()) {
                    plugin.gui().openChunkSettings(player);
                } else if (clickedBlock != null) {
                    long cooldown = plugin.getConfig()
                            .getLong("chunk-remover.cooldown-seconds", 0) * 1000L;
                    long now = System.currentTimeMillis();
                    if (cooldown > 0 && now - chunkCooldown.getOrDefault(
                            player.getUniqueId(), 0L) < cooldown) {
                        TextUtil.actionBar(player, "<red>Chunk Remover is on cooldown.");
                        return;
                    }
                    chunkCooldown.put(player.getUniqueId(), now);
                    plugin.chunkDeleter().deleteChunk(player, clickedBlock);
                } else {
                    TextUtil.actionBar(player,
                            "<red>Right-click a block to delete its chunk. "
                                    + "<gray>Sneak + right-click for settings.");
                }
            }
            case Items.FREEZE_CLOCK -> {
                if (player.isSneaking()) {
                    plugin.gui().openFrozenList(player);
                    return;
                }
                int range = plugin.getConfig().getInt("freeze-clock.range", 50);
                RayTraceResult result = player.rayTraceEntities(range);
                Entity target = result == null ? null : result.getHitEntity();
                if (target instanceof LivingEntity && !target.equals(player)) {
                    plugin.freeze().toggle(player, target);
                } else {
                    plugin.gui().openFrozenList(player);
                }
            }
            case Items.CHUNK_RESTORER -> {
                if (player.isSneaking()) {
                    plugin.gui().openUndoHistory(player);
                } else {
                    plugin.chunkUndo().restoreLatest(player);
                }
            }
            case Items.EXPLOSION_REMOTE -> plugin.gui().openExplosionList(player);
            case Items.EXPLOSION_PRESET -> {
                ExplosionPreset preset = plugin.explosions()
                        .get(plugin.items().presetIdOf(held));
                if (preset == null) {
                    TextUtil.actionBar(player, "<red>That explosion preset was deleted.");
                } else if (player.isSneaking()) {
                    plugin.gui().openExplosionList(player);
                } else {
                    plugin.explosions().fire(player, preset);
                }
            }
            case Items.MOB_CONTROLLER -> {
                if (player.isSneaking()) {
                    plugin.gui().openControlledList(player);
                } else if (plugin.mobControl().pendingOrder(player)
                        == MobControlManager.PendingOrder.MOVE) {
                    plugin.mobControl().clearPending(player);
                    if (clickedBlock != null) {
                        plugin.mobControl().orderMove(player,
                                clickedBlock.getLocation().add(0.5, 1, 0.5));
                    } else {
                        TextUtil.actionBar(player, "<yellow>Move order cancelled.");
                    }
                } else if (plugin.mobControl().pendingOrder(player)
                        == MobControlManager.PendingOrder.ATTACK) {
                    plugin.mobControl().clearPending(player);
                    TextUtil.actionBar(player, "<yellow>Attack order cancelled.");
                } else {
                    int range = plugin.getConfig().getInt("mob-controller.range", 50);
                    RayTraceResult result = player.rayTraceEntities(range);
                    Entity target = result == null ? null : result.getHitEntity();
                    if (target instanceof Mob mob) {
                        plugin.mobControl().select(player, mob);
                        plugin.gui().openMobControl(player, mob.getUniqueId());
                    } else if (!plugin.mobControl().controlledBy(player).isEmpty()) {
                        plugin.gui().openMobControl(player,
                                plugin.mobControl().controlledBy(player).get(0).getUniqueId());
                    } else {
                        TextUtil.actionBar(player,
                                "<yellow>Right-click a mob to control it.");
                    }
                }
            }
            case Items.EXPLOSION_RESTORER -> {
                if (!plugin.canAction(player, "badutils.action.explosion.undo")) {
                    TextUtil.actionBar(player,
                            "<red>You don't have permission to undo explosions.");
                } else if (player.isSneaking()) {
                    plugin.gui().openExplosionUndoHistory(player);
                } else {
                    plugin.explosionUndo().restoreLatest(player);
                }
            }
            case Items.SCENE -> {
                Scene scene = plugin.scenes().get(plugin.items().presetIdOf(held));
                if (scene == null) {
                    TextUtil.actionBar(player, "<red>That scene was deleted.");
                } else if (!plugin.canAction(player, "badutils.action.scene.run")) {
                    TextUtil.actionBar(player,
                            "<red>You don't have permission to run scenes.");
                } else if (player.isSneaking()) {
                    plugin.gui().openScenePicker(player, scene);
                } else {
                    plugin.scenes().run(player, scene,
                            new ArrayList<>(Bukkit.getOnlinePlayers()));
                }
            }
            case Items.DIRECTOR_REMOTE -> plugin.gui().openPresetList(player, 0);
            case Items.PRESET -> {
                Preset preset = plugin.presets().get(plugin.items().presetIdOf(held));
                if (preset == null) {
                    TextUtil.actionBar(player, "<red>That preset was deleted.");
                } else if (player.isSneaking()) {
                    plugin.gui().openPicker(player, preset);
                } else {
                    plugin.presets().execute(player, preset,
                            new ArrayList<>(Bukkit.getOnlinePlayers()));
                }
            }
            default -> {
            }
        }
    }

    // Every item needs its permission (op by default). Preset items use
    // their own preset's node, so one preset can be handed out alone.
    private boolean canUse(Player player, String type, ItemStack held) {
        if (Items.PRESET.equals(type)) {
            Preset preset = plugin.presets().get(plugin.items().presetIdOf(held));
            return preset == null || plugin.canUsePreset(player, preset);
        }
        if (Items.EXPLOSION_PRESET.equals(type)) {
            ExplosionPreset preset = plugin.explosions()
                    .get(plugin.items().presetIdOf(held));
            return preset == null || plugin.canUseExplosion(player, preset);
        }
        if (Items.SCENE.equals(type)) {
            Scene scene = plugin.scenes().get(plugin.items().presetIdOf(held));
            return scene == null || plugin.canUseScene(player, scene);
        }
        return plugin.canUseItem(player, type);
    }

    private boolean isDuplicate(Player player) {
        long now = System.currentTimeMillis();
        long last = lastUse.getOrDefault(player.getUniqueId(), 0L);
        lastUse.put(player.getUniqueId(), now);
        return now - last < 250;
    }
}
