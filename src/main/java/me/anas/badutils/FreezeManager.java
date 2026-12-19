package me.anas.badutils;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Particle;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityShootBowEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerDropItemEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.event.player.PlayerVelocityEvent;
import org.bukkit.event.world.EntitiesUnloadEvent;
import org.bukkit.util.Vector;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class FreezeManager implements Listener {

    private static class FrozenData {
        final Entity entity;
        final boolean hadAi;
        final boolean hadGravity;
        final Location location;

        FrozenData(Entity entity, boolean hadAi, boolean hadGravity) {
            this.entity = entity;
            this.hadAi = hadAi;
            this.hadGravity = hadGravity;
            this.location = entity.getLocation().clone();
        }
    }

    private final BadUtilsPlugin plugin;
    private final Map<UUID, FrozenData> frozen = new HashMap<>();
    private final Map<UUID, Long> recentlyUnfrozen = new HashMap<>();
    private final Map<String, Long> lastToggle = new HashMap<>();

    public FreezeManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        // Keep frozen players perfectly still and show frost particles.
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
    }

    public boolean toggle(Player holder, Entity entity) {
        // Right-clicking an entity can fire two events; ignore the duplicate.
        String key = holder.getUniqueId() + ":" + entity.getUniqueId();
        long now = System.currentTimeMillis();
        if (now - lastToggle.getOrDefault(key, 0L) < 300) {
            return isFrozen(entity);
        }
        lastToggle.put(key, now);

        if (isFrozen(entity)) {
            unfreeze(entity);
            TextUtil.actionBar(holder, "<aqua>Unfroze <white>" + displayName(entity) + "</white>.");
            return false;
        }
        freeze(entity);
        TextUtil.actionBar(holder, "<aqua>Froze <white>" + displayName(entity) + "</white>.");
        return true;
    }

    public void freeze(Entity entity) {
        boolean hadAi = true;
        boolean hadGravity = entity.hasGravity();
        if (entity instanceof LivingEntity living && !(entity instanceof Player)) {
            hadAi = living.hasAI();
            living.setAI(false);
            living.setGravity(false);
        }
        entity.setVelocity(new Vector(0, 0, 0));
        frozen.put(entity.getUniqueId(), new FrozenData(entity, hadAi, hadGravity));
        if (plugin.freezeSound()) {
            entity.getWorld().playSound(entity.getLocation(), "entity.player.hurt_freeze", 1.0f, 1.0f);
        }
        burst(entity);
        if (entity instanceof Player player) {
            TextUtil.actionBar(player, "<aqua><bold>You have been frozen.</bold></aqua>");
        }
    }

    private void restore(FrozenData data) {
        if (data.entity instanceof LivingEntity living
                && !(data.entity instanceof Player)) {
            living.setAI(data.hadAi);
            living.setGravity(data.hadGravity);
        }
    }

    public void unfreeze(Entity entity) {
        FrozenData data = frozen.remove(entity.getUniqueId());
        if (data == null) {
            return;
        }
        restore(data);
        entity.setVelocity(new Vector(0, 0, 0));
        recentlyUnfrozen.put(entity.getUniqueId(), System.currentTimeMillis());
        if (plugin.freezeSound()) {
            entity.getWorld().playSound(entity.getLocation(), "block.glass.break", 0.7f, 1.4f);
        }
        if (entity instanceof Player player) {
            TextUtil.actionBar(player, "<aqua>You have been unfrozen.");
        }
    }

    public void unfreezeAll() {
        for (FrozenData data : new ArrayList<>(frozen.values())) {
            unfreeze(data.entity);
        }
    }

    public boolean isFrozen(Entity entity) {
        return frozen.containsKey(entity.getUniqueId());
    }

    public List<Entity> frozenEntities() {
        frozen.values().removeIf(data -> !data.entity.isValid());
        List<Entity> list = new ArrayList<>();
        for (FrozenData data : frozen.values()) {
            list.add(data.entity);
        }
        return list;
    }

    public static String displayName(Entity entity) {
        if (entity instanceof Player player) {
            return player.getName();
        }
        if (entity.getCustomName() != null) {
            return TextUtil.plainComponent(entity.customName());
        }
        String raw = entity.getType().name().toLowerCase().replace('_', ' ');
        return Character.toUpperCase(raw.charAt(0)) + raw.substring(1);
    }

    private void burst(Entity entity) {
        if (!plugin.freezeParticles()) {
            return;
        }
        Location loc = entity.getLocation().add(0, 1, 0);
        entity.getWorld().spawnParticle(Particle.SNOWFLAKE, loc, 30, 0.4, 0.8, 0.4, 0.02);
    }

    private void tick() {
        frozen.values().removeIf(data -> !data.entity.isValid());
        for (FrozenData data : frozen.values()) {
            if (data.entity instanceof Player player) {
                player.setVelocity(new Vector(0, 0, 0));
            } else {
                // Pin frozen mobs to the spot (knockback, pistons, water...).
                data.entity.setVelocity(new Vector(0, 0, 0));
                if (data.entity.getLocation().distanceSquared(data.location) > 0.01) {
                    data.entity.teleport(data.location);
                }
            }
            if (plugin.freezeParticles()) {
                Location loc = data.entity.getLocation().add(0, 1, 0);
                data.entity.getWorld().spawnParticle(Particle.SNOWFLAKE, loc, 2, 0.35, 0.7, 0.35, 0.0);
            }
        }
    }

    @EventHandler
    public void onMove(PlayerMoveEvent event) {
        if (!isFrozen(event.getPlayer()) || event.getTo() == null) {
            return;
        }
        Location from = event.getFrom();
        Location to = event.getTo();
        if (from.getX() != to.getX() || from.getY() != to.getY() || from.getZ() != to.getZ()) {
            // Lock position, still allow looking around for the camera.
            Location locked = from.clone();
            locked.setYaw(to.getYaw());
            locked.setPitch(to.getPitch());
            event.setTo(locked);
        }
    }

    @EventHandler
    public void onInteract(PlayerInteractEvent event) {
        if (isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onBreak(BlockBreakEvent event) {
        if (isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onPlace(BlockPlaceEvent event) {
        if (isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onAttack(EntityDamageByEntityEvent event) {
        if (isFrozen(event.getDamager())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onVelocity(PlayerVelocityEvent event) {
        if (isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDamage(EntityDamageEvent event) {
        // No fall damage right after being unfrozen mid-air.
        if (event.getCause() == EntityDamageEvent.DamageCause.FALL
                && plugin.getConfig().getBoolean("freeze-clock.safe-unfreeze", true)) {
            long at = recentlyUnfrozen.getOrDefault(event.getEntity().getUniqueId(), 0L);
            if (System.currentTimeMillis() - at < 5000) {
                event.setCancelled(true);
            }
        }
    }

    @EventHandler
    public void onEntitiesUnload(EntitiesUnloadEvent event) {
        // A frozen mob whose chunk unloads is saved to disk with
        // NoAI/NoGravity set. If the record were just dropped (the tick
        // prunes invalid entities), the mob would come back permanently
        // brain-dead with no way to unfreeze it. Restore it now, while
        // it is still live - walking away unfreezes frozen mobs.
        for (Entity entity : event.getEntities()) {
            FrozenData data = frozen.remove(entity.getUniqueId());
            if (data != null) {
                restore(data);
            }
        }
    }

    @EventHandler
    public void onDrop(PlayerDropItemEvent event) {
        if (isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        if (isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (event.getWhoClicked() instanceof Player player && isFrozen(player)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onInteractEntity(PlayerInteractEntityEvent event) {
        if (isFrozen(event.getPlayer())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onShootBow(EntityShootBowEvent event) {
        if (isFrozen(event.getEntity())) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        frozen.remove(event.getEntity().getUniqueId());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        frozen.remove(event.getPlayer().getUniqueId());
    }
}
