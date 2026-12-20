package me.anas.badutils;

import org.bukkit.Bukkit;
import org.bukkit.FluidCollisionMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Particle;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.util.RayTraceResult;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class ExplosionManager implements Listener {

    private final BadUtilsPlugin plugin;
    private final File file;
    private final Map<String, ExplosionPreset> presets = new LinkedHashMap<>();
    private final Map<UUID, String> armed = new HashMap<>();
    private final Map<UUID, Long> cooldowns = new HashMap<>();

    public ExplosionManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        this.file = new File(plugin.getDataFolder(), "explosion-presets.yml");
    }

    public void load() {
        presets.clear();
        if (!file.exists()) {
            plugin.saveResource("explosion-presets.yml", false);
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(file);
        ConfigurationSection root = yaml.getConfigurationSection("presets");
        if (root == null) {
            return;
        }
        for (String id : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(id);
            if (s == null) {
                continue;
            }
            ExplosionPreset p = readPreset(id, s);
            presets.put(id, p);
            plugin.registerPermission(p.permissionNode(),
                    "Use the explosion preset " + TextUtil.plain(p.name));
        }
        plugin.getLogger().info("Loaded " + presets.size() + " explosion preset(s).");
    }

    // Serialization helpers, separated from the plugin instance so they
    // can be unit-tested without a server.
    static ExplosionPreset readPreset(String id, ConfigurationSection s) {
        ExplosionPreset p = new ExplosionPreset(id);
        p.name = s.getString("name", id);
        p.icon = s.getString("icon", "TNT");
        p.radius = s.getDouble("radius", 4.0);
        p.blockDamage = s.getBoolean("block-damage", true);
        p.fire = s.getBoolean("fire", false);
        p.entityDamage = s.getBoolean("entity-damage", true);
        p.knockback = s.getBoolean("knockback", true);
        p.particles = s.getBoolean("particles", true);
        p.sound = s.getBoolean("sound", true);
        p.fuseSeconds = s.getInt("fuse-seconds", 0);
        p.permission = s.getString("permission", "");
        p.itemName = s.getString("item-name", "");
        p.itemLore = new ArrayList<>(s.getStringList("item-lore"));
        p.itemGlow = s.getBoolean("item-glow", false);
        p.itemModelData = s.getInt("item-model-data", 2200);
        return p;
    }

    static void writePreset(YamlConfiguration yaml, ExplosionPreset p) {
        String base = "presets." + p.id + ".";
        yaml.set(base + "name", p.name);
        yaml.set(base + "icon", p.icon);
        yaml.set(base + "radius", p.radius);
        yaml.set(base + "block-damage", p.blockDamage);
        yaml.set(base + "fire", p.fire);
        yaml.set(base + "entity-damage", p.entityDamage);
        yaml.set(base + "knockback", p.knockback);
        yaml.set(base + "particles", p.particles);
        yaml.set(base + "sound", p.sound);
        yaml.set(base + "fuse-seconds", p.fuseSeconds);
        if (!p.permission.isBlank()) yaml.set(base + "permission", p.permission);
        if (!p.itemName.isBlank()) yaml.set(base + "item-name", p.itemName);
        if (!p.itemLore.isEmpty()) yaml.set(base + "item-lore", p.itemLore);
        if (p.itemGlow) yaml.set(base + "item-glow", true);
        if (p.itemModelData != 2200) yaml.set(base + "item-model-data", p.itemModelData);
    }

    public void save() {
        YamlConfiguration yaml = new YamlConfiguration();
        yaml.options().setHeader(List.of(
                "BAD Utils explosion presets.",
                "Edit these in-game: right-click the Explosion Remote,",
                "shift+left-click a preset to edit it."));
        for (ExplosionPreset p : presets.values()) {
            writePreset(yaml, p);
        }
        try {
            yaml.save(file);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save explosion-presets.yml: " + ex.getMessage());
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        armed.remove(event.getPlayer().getUniqueId());
        cooldowns.remove(event.getPlayer().getUniqueId());
    }

    public ExplosionPreset get(String id) {
        return id == null ? null : presets.get(id);
    }

    public List<ExplosionPreset> all() {
        return new ArrayList<>(presets.values());
    }

    public void put(ExplosionPreset preset) {
        presets.put(preset.id, preset);
        plugin.registerPermission(preset.permissionNode(),
                "Use the explosion preset " + TextUtil.plain(preset.name));
    }

    public void remove(String id) {
        presets.remove(id);
    }

    public String uniqueId(String name) {
        String base = TextUtil.plain(name).toLowerCase()
                .replaceAll("[^a-z0-9]+", "-").replaceAll("^-+|-+$", "");
        if (base.isEmpty()) {
            base = "explosion";
        }
        String id = base;
        int counter = 2;
        while (presets.containsKey(id)) {
            id = base + "-" + counter++;
        }
        return id;
    }

    public void arm(Player player, ExplosionPreset preset) {
        armed.put(player.getUniqueId(), preset.id);
        TextUtil.actionBar(player, "<red>Armed: <white>" + TextUtil.plain(preset.name)
                + "</white> <gray>- left-click to explode where you aim.");
    }

    public ExplosionPreset armedPreset(Player player) {
        ExplosionPreset preset = get(armed.get(player.getUniqueId()));
        if (preset == null && !presets.isEmpty()) {
            preset = presets.values().iterator().next();
        }
        return preset;
    }

    public boolean isArmed(Player player, ExplosionPreset preset) {
        ExplosionPreset current = armedPreset(player);
        return current != null && current.id.equals(preset.id);
    }

    public void fireArmed(Player player) {
        ExplosionPreset preset = armedPreset(player);
        if (preset == null) {
            TextUtil.actionBar(player, "<red>No explosion presets yet - right-click to create one.");
            return;
        }
        if (!plugin.canUseExplosion(player, preset)) {
            TextUtil.actionBar(player,
                    "<red>You don't have permission for the armed preset: <white>"
                            + TextUtil.plain(preset.name));
            return;
        }
        fire(player, preset);
    }

    public void fire(Player player, ExplosionPreset preset) {
        // Minimum interval so holding left-click doesn't machine-gun.
        long cooldown = Math.max(350L,
                plugin.getConfig().getLong("explosion.cooldown-seconds", 0) * 1000L);
        long now = System.currentTimeMillis();
        if (cooldown > 0 && now - cooldowns.getOrDefault(player.getUniqueId(), 0L) < cooldown) {
            TextUtil.actionBar(player, "<red>Explosion Remote is on cooldown.");
            return;
        }
        cooldowns.put(player.getUniqueId(), now);

        int range = plugin.getConfig().getInt("explosion.range", 100);
        RayTraceResult hit = player.rayTraceBlocks(range, FluidCollisionMode.NEVER);
        Location target;
        if (hit != null && hit.getHitBlock() != null) {
            target = hit.getHitBlock().getLocation().add(0.5, 0.5, 0.5);
        } else {
            // Air burst at max range along the look direction.
            target = player.getEyeLocation()
                    .add(player.getEyeLocation().getDirection().multiply(range));
        }

        if (preset.fuseSeconds > 0) {
            TextUtil.actionBar(player, "<red>" + TextUtil.plain(preset.name)
                    + " exploding in " + preset.fuseSeconds + "s...");
            if (preset.sound && plugin.explosionSound()) {
                target.getWorld().playSound(target, "entity.tnt.primed", 1.0f, 1.0f);
            }
            Bukkit.getScheduler().runTaskLater(plugin,
                    () -> explode(player, preset, target), preset.fuseSeconds * 20L);
        } else {
            explode(player, preset, target);
        }
    }

    private void explode(Player player, ExplosionPreset preset, Location loc) {
        World world = loc.getWorld();
        boolean particles = preset.particles && plugin.explosionParticles();
        boolean sound = preset.sound && plugin.explosionSound();

        // Snapshot the blast area first so the Explosion Restorer can
        // reset the scene. If undo is on but the snapshot failed, abort
        // rather than destroy blocks with no way back.
        ExplosionUndoManager.Entry snapshot = null;
        if (preset.blockDamage) {
            snapshot = plugin.explosionUndo().snapshot(player, loc, preset.radius,
                    TextUtil.plain(preset.name));
            if (plugin.explosionUndo().enabled() && snapshot == null) {
                TextUtil.actionBar(player, "<red>Explosion cancelled - undo snapshot "
                        + "failed. <gray>Check console, or disable explosion-undo "
                        + "in config to force it.");
                return;
            }
        }

        // Full vanilla explosion when nothing needs suppressing - it has
        // proper blast resistance and physics.
        if (preset.blockDamage && preset.entityDamage && particles && sound) {
            world.createExplosion(loc, (float) preset.radius, preset.fire, true, player);
        } else {
            manualExplosion(player, preset, loc, particles, sound);
        }
        if (snapshot != null) {
            TextUtil.actionBar(player, "<red>" + TextUtil.plain(preset.name)
                    + " <gray>- Explosion Restorer can undo it.");
        }
    }

    private void manualExplosion(Player player, ExplosionPreset preset, Location loc,
                                 boolean particles, boolean sound) {
        World world = loc.getWorld();
        double radius = preset.radius;

        if (preset.blockDamage) {
            destroyBlocks(player, preset, loc);
        }

        if (preset.fire) {
            int r = (int) Math.ceil(radius);
            for (int i = 0; i < radius * 4; i++) {
                int x = loc.getBlockX() + (int) (Math.random() * 2 * r) - r;
                int y = loc.getBlockY() + (int) (Math.random() * 2 * r) - r;
                int z = loc.getBlockZ() + (int) (Math.random() * 2 * r) - r;
                Block block = world.getBlockAt(x, y, z);
                if (block.getType() == Material.AIR
                        && block.getRelative(0, -1, 0).getType().isSolid()) {
                    block.setType(Material.FIRE, false);
                }
            }
        }

        // Let other plugins veto the entity-damage part (the block part
        // already fired BlockExplodeEvent; the vanilla path fires its own).
        EntityExplodeEvent entityEvent = new EntityExplodeEvent(player, loc,
                new ArrayList<>(), (float) plugin.getConfig()
                        .getDouble("explosion.block-drop-chance", 0.3));
        Bukkit.getPluginManager().callEvent(entityEvent);
        boolean entityDamage = preset.entityDamage && !entityEvent.isCancelled();

        double effectRadius = radius * 1.6;
        for (Entity entity : world.getNearbyEntities(loc, effectRadius, effectRadius, effectRadius)) {
            double distance = entity.getLocation().distance(loc);
            double factor = Math.max(0, 1 - distance / effectRadius);
            if (entityDamage && entity instanceof LivingEntity living
                    && !entity.equals(player)) {
                living.damage(radius * 4 * factor, player);
            }
            if (preset.knockback) {
                Vector push = entity.getLocation().toVector().subtract(loc.toVector());
                if (push.lengthSquared() < 0.01) {
                    push = new Vector(0, 1, 0);
                }
                entity.setVelocity(push.normalize().multiply(1.2 * factor + 0.2)
                        .add(new Vector(0, 0.5 * factor, 0)));
            }
        }

        if (particles) {
            Particle particle = PresetManager.resolveParticle("EXPLOSION_EMITTER");
            if (particle != null) {
                world.spawnParticle(particle, loc, 1);
            }
            Particle smoke = PresetManager.resolveParticle("SMOKE");
            if (smoke != null) {
                world.spawnParticle(smoke, loc, (int) (radius * 8),
                        radius / 2, radius / 2, radius / 2, 0.05);
            }
            world.spawnParticle(Particle.FLAME, loc, (int) (radius * 6),
                    radius / 2, radius / 2, radius / 2, 0.05);
        }
        if (sound) {
            world.playSound(loc, "entity.generic.explode",
                    (float) Math.min(4, 0.6 + radius / 4), 0.8f);
        }
    }

    // Manual block destruction with approximate blast resistance, a
    // BlockExplodeEvent other plugins can cancel/trim (WorldGuard,
    // CoreProtect...), batched across ticks for big radii, and a cap on
    // spawned drops. Snapshot already happened in explode().
    private void destroyBlocks(Player player, ExplosionPreset preset, Location loc) {
        World world = loc.getWorld();
        double radius = preset.radius;
        double dropChance = plugin.getConfig().getDouble("explosion.block-drop-chance", 0.3);
        int r = (int) Math.ceil(radius);
        List<Block> blocks = new ArrayList<>();
        for (int x = -r; x <= r; x++) {
            for (int y = -r; y <= r; y++) {
                for (int z = -r; z <= r; z++) {
                    double distance = Math.sqrt(x * x + y * y + z * z);
                    if (distance > radius) {
                        continue;
                    }
                    Block block = world.getBlockAt(
                            loc.getBlockX() + x, loc.getBlockY() + y, loc.getBlockZ() + z);
                    Material type = block.getType();
                    if (type == Material.AIR || type == Material.CAVE_AIR
                            || type == Material.VOID_AIR || type == Material.BEDROCK
                            || type == Material.BARRIER || type == Material.COMMAND_BLOCK
                            || type == Material.CHAIN_COMMAND_BLOCK
                            || type == Material.REPEATING_COMMAND_BLOCK) {
                        continue;
                    }
                    // Approximate blast resistance: tough blocks only break
                    // near the centre; obsidian-tier (>= 100) needs a huge blast.
                    float resistance = type.getBlastResistance();
                    if (resistance >= 100 && radius < 25) {
                        continue;
                    }
                    double reach = radius * (resistance <= 6 ? 1.0
                            : resistance <= 30 ? 0.7 : 0.45);
                    if (distance > reach) {
                        continue;
                    }
                    blocks.add(block);
                }
            }
        }
        blocks.sort(java.util.Comparator.comparingDouble(
                b -> b.getLocation().distanceSquared(loc)));

        BlockExplodeEvent event = new BlockExplodeEvent(
                world.getBlockAt(loc), blocks, (float) dropChance);
        Bukkit.getPluginManager().callEvent(event);
        if (event.isCancelled()) {
            return;
        }
        List<Block> toDestroy = new ArrayList<>(event.blockList());
        double yield = event.getYield();
        int maxDrops = Math.max(0, plugin.getConfig().getInt("explosion.max-drops", 256));
        int[] dropsSpawned = {0};

        java.util.function.Consumer<Block> destroyOne = block -> {
            if (block.getType() == Material.AIR) {
                return;
            }
            Collection<ItemStack> drops = block.getDrops();
            block.setType(Material.AIR, false);
            if (Math.random() < yield) {
                for (ItemStack drop : drops) {
                    if (dropsSpawned[0] >= maxDrops) {
                        break;
                    }
                    dropsSpawned[0]++;
                    world.dropItemNaturally(block.getLocation(), drop);
                }
            }
        };

        int perTick = Math.max(100, plugin.getConfig()
                .getInt("explosion.blocks-per-tick", 4000));
        if (radius <= 8 || toDestroy.size() <= perTick) {
            toDestroy.forEach(destroyOne);
            return;
        }
        int[] index = {0};
        org.bukkit.scheduler.BukkitTask[] task = new org.bukkit.scheduler.BukkitTask[1];
        task[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            int end = Math.min(toDestroy.size(), index[0] + perTick);
            for (int i = index[0]; i < end; i++) {
                destroyOne.accept(toDestroy.get(i));
            }
            index[0] = end;
            if (end >= toDestroy.size()) {
                task[0].cancel();
            }
        }, 0L, 1L);
    }
}
