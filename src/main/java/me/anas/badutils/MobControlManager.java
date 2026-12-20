package me.anas.badutils;

import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.NamespacedKey;
import org.bukkit.Particle;
import org.bukkit.Registry;
import org.bukkit.attribute.Attribute;
import org.bukkit.attribute.AttributeInstance;
import org.bukkit.entity.Entity;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Mob;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.entity.Pose;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public class MobControlManager implements Listener {

    public enum Mode { NONE, FOLLOW, STAY, ATTACK, MOVE }

    public enum PendingOrder { ATTACK, MOVE }

    private static class Controlled {
        final UUID mobId;
        UUID ownerId;
        final boolean wasGlowing;
        String group = "default";
        Mode mode = Mode.NONE;
        UUID targetId;
        Location moveTo;
        long lastHit;

        Controlled(UUID mobId, UUID ownerId, boolean wasGlowing) {
            this.mobId = mobId;
            this.ownerId = ownerId;
            this.wasGlowing = wasGlowing;
        }
    }

    public static final String ALL_GROUPS = "all";

    private final BadUtilsPlugin plugin;
    private final Map<UUID, Controlled> controlled = new HashMap<>();
    private final Map<UUID, PendingOrder> pending = new HashMap<>();
    // Active group per owner; ALL_GROUPS = orders hit every controlled mob.
    private final Map<UUID, String> activeGroup = new HashMap<>();
    // owner -> formation name -> offsets relative to the owner
    private final Map<UUID, Map<String, List<double[]>>> formations = new HashMap<>();
    private final File dataFile;
    private final File formationsFile;

    public MobControlManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        this.dataFile = new File(plugin.getDataFolder(), "controlled-mobs.yml");
        this.formationsFile = new File(plugin.getDataFolder(), "formations.yml");
        loadPersisted();
        loadFormations();
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
        // Reattach glow/targets for mobs already loaded at startup.
        Bukkit.getScheduler().runTaskLater(plugin, this::reattachLoaded, 20L);
    }

    public boolean isControlled(Entity entity) {
        return controlled.containsKey(entity.getUniqueId());
    }

    public List<Mob> controlledBy(Player player) {
        List<Mob> list = new ArrayList<>();
        for (Controlled c : controlled.values()) {
            if (c.ownerId.equals(player.getUniqueId())) {
                Entity entity = Bukkit.getEntity(c.mobId);
                if (entity instanceof Mob mob && mob.isValid()) {
                    list.add(mob);
                }
            }
        }
        return list;
    }

    public String activeGroup(Player player) {
        return activeGroup.getOrDefault(player.getUniqueId(), ALL_GROUPS);
    }

    public void setActiveGroup(Player player, String group) {
        activeGroup.put(player.getUniqueId(), group);
    }

    public List<String> groupsOf(Player player) {
        List<String> groups = new ArrayList<>();
        groups.add(ALL_GROUPS);
        for (Controlled c : controlled.values()) {
            if (c.ownerId.equals(player.getUniqueId()) && !groups.contains(c.group)) {
                groups.add(c.group);
            }
        }
        String active = activeGroup(player);
        if (!groups.contains(active)) {
            groups.add(active);
        }
        return groups;
    }

    public String cycleGroup(Player player) {
        List<String> groups = groupsOf(player);
        int index = Math.max(0, groups.indexOf(activeGroup(player)));
        String next = groups.get((index + 1) % groups.size());
        setActiveGroup(player, next);
        return next;
    }

    // Create (and switch to) a group, or rename the active group:
    // mobs in the old group move to the new name.
    public void createOrRenameGroup(Player player, String name) {
        String clean = name.trim().toLowerCase().replaceAll("[^a-z0-9 _-]", "");
        if (clean.isBlank() || clean.equals(ALL_GROUPS)) {
            TextUtil.actionBar(player, "<red>Invalid group name.");
            return;
        }
        String current = activeGroup(player);
        if (!current.equals(ALL_GROUPS)) {
            for (Controlled c : controlled.values()) {
                if (c.ownerId.equals(player.getUniqueId()) && c.group.equals(current)) {
                    c.group = clean;
                }
            }
            savePersisted();
        }
        setActiveGroup(player, clean);
        TextUtil.actionBar(player, "<yellow>Active group: <white>" + clean
                + "</white> <gray>- newly selected mobs join it.");
    }

    public String groupOf(Mob mob) {
        Controlled c = controlled.get(mob.getUniqueId());
        return c == null ? "default" : c.group;
    }

    // Mobs orders currently apply to: active group, or all of them.
    public List<Mob> activeMobs(Player player) {
        String group = activeGroup(player);
        List<Mob> list = new ArrayList<>();
        for (Mob mob : controlledBy(player)) {
            if (group.equals(ALL_GROUPS) || groupOf(mob).equals(group)) {
                list.add(mob);
            }
        }
        return list;
    }

    private boolean inActiveGroup(Player player, Controlled c) {
        String group = activeGroup(player);
        return group.equals(ALL_GROUPS) || c.group.equals(group);
    }

    public void select(Player player, Mob mob) {
        String group = activeGroup(player);
        Controlled existing = controlled.get(mob.getUniqueId());
        if (existing == null) {
            Controlled c = new Controlled(mob.getUniqueId(),
                    player.getUniqueId(), mob.isGlowing());
            c.group = group.equals(ALL_GROUPS) ? "default" : group;
            controlled.put(mob.getUniqueId(), c);
            applyGlow(mob);
            mob.setTarget(null);
        } else {
            existing.ownerId = player.getUniqueId();
            if (!group.equals(ALL_GROUPS)) {
                existing.group = group;
            }
            applyGlow(mob);
        }
        savePersisted();
        feedback(player, mob);
        TextUtil.actionBar(player, "<yellow>Controlling <white>"
                + FreezeManager.displayName(mob) + "</white> <gray>["
                + groupOf(mob) + "] (" + controlledBy(player).size() + " mob(s) total)");
    }

    public void release(Player player, Mob mob) {
        Controlled c = controlled.remove(mob.getUniqueId());
        if (c != null) {
            savePersisted();
            clearGlow(mob);
            mob.setGlowing(c.wasGlowing);
            mob.setTarget(null);
            mob.getPathfinder().stopPathfinding();
            mob.setAware(true);
        }
    }

    // Releases the active group (or everything when active = all).
    public void releaseAll(Player player) {
        for (Mob mob : activeMobs(player)) {
            release(player, mob);
        }
        pending.remove(player.getUniqueId());
        TextUtil.actionBar(player, "<yellow>Released <white>"
                + activeGroup(player) + "</white> group mobs.");
    }

    // Controlled-mob glow: toggle + colour in config, the Mob Controller
    // GUI, the settings GUI and /bu toggle mob-glow. Colour works through
    // a scoreboard team, same as vanilla glowing outlines.
    public boolean glowEnabled() {
        return plugin.getConfig().getBoolean("mob-controller.glow-controlled", true);
    }

    public String glowColor() {
        String color = plugin.getConfig()
                .getString("mob-controller.glow-color", "WHITE");
        return NamedTextColor.NAMES.value(color.toLowerCase()) == null
                ? "WHITE" : color.toUpperCase();
    }

    public void applyGlow(Mob mob) {
        clearGlow(mob);
        if (!glowEnabled()) {
            Controlled c = controlled.get(mob.getUniqueId());
            mob.setGlowing(c != null && c.wasGlowing);
            return;
        }
        NamedTextColor color = NamedTextColor.NAMES.value(glowColor().toLowerCase());
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        String teamName = "badutils_glow_" + glowColor().toLowerCase();
        Team team = board.getTeam(teamName);
        if (team == null) {
            team = board.registerNewTeam(teamName);
        }
        team.color(color);
        team.addEntry(mob.getUniqueId().toString());
        mob.setGlowing(true);
    }

    public void clearGlow(Entity entity) {
        Scoreboard board = Bukkit.getScoreboardManager().getMainScoreboard();
        for (Team team : board.getTeams()) {
            if (team.getName().startsWith("badutils_glow_")) {
                team.removeEntry(entity.getUniqueId().toString());
            }
        }
    }

    /** Re-apply glow settings to every controlled mob (after a toggle). */
    public void refreshGlow() {
        for (Controlled c : controlled.values()) {
            Entity entity = Bukkit.getEntity(c.mobId);
            if (entity instanceof Mob mob && mob.isValid()) {
                applyGlow(mob);
            }
        }
    }

    public void setPending(Player player, PendingOrder order) {
        pending.put(player.getUniqueId(), order);
    }

    public PendingOrder pendingOrder(Player player) {
        return pending.get(player.getUniqueId());
    }

    public void clearPending(Player player) {
        pending.remove(player.getUniqueId());
    }

    private void applyToAll(Player player, java.util.function.Consumer<Controlled> action) {
        for (Controlled c : controlled.values()) {
            if (c.ownerId.equals(player.getUniqueId()) && inActiveGroup(player, c)) {
                action.accept(c);
            }
        }
        savePersisted();
    }

    public void orderFollow(Player player) {
        applyToAll(player, c -> { c.mode = Mode.FOLLOW; c.targetId = null; });
        tell(player, "Following you.");
    }

    public void orderStay(Player player) {
        applyToAll(player, c -> { c.mode = Mode.STAY; c.targetId = null; });
        for (Mob mob : activeMobs(player)) {
            mob.setTarget(null);
            mob.getPathfinder().stopPathfinding();
        }
        tell(player, "Staying put.");
    }

    public void orderWander(Player player) {
        applyToAll(player, c -> { c.mode = Mode.NONE; c.targetId = null; });
        for (Mob mob : activeMobs(player)) {
            mob.setAware(true);
            mob.setTarget(null);
        }
        tell(player, "Wandering freely (still controlled).");
    }

    public void orderAttack(Player player, LivingEntity target) {
        applyToAll(player, c -> { c.mode = Mode.ATTACK; c.targetId = target.getUniqueId(); });
        tell(player, "Attacking " + FreezeManager.displayName(target) + ".");
    }

    public void orderMove(Player player, Location location) {
        applyToAll(player, c -> { c.mode = Mode.MOVE; c.moveTo = location.clone(); c.targetId = null; });
        tell(player, "Moving to " + location.getBlockX() + ", "
                + location.getBlockY() + ", " + location.getBlockZ() + ".");
    }

    public void comeToMe(Player player) {
        List<Mob> mobs = activeMobs(player);
        for (int i = 0; i < mobs.size(); i++) {
            Location loc = player.getLocation().clone()
                    .add(Math.cos(i) * 1.5, 0, Math.sin(i) * 1.5);
            mobs.get(i).teleport(loc);
            feedback(player, mobs.get(i));
        }
        tell(player, "Teleported to you.");
    }

    public void healAll(Player player) {
        for (Mob mob : activeMobs(player)) {
            mob.setHealth(maxHealth(mob));
            feedback(player, mob);
        }
        tell(player, "Healed.");
    }

    public void killAll(Player player) {
        for (Mob mob : new ArrayList<>(activeMobs(player))) {
            controlled.remove(mob.getUniqueId());
            clearGlow(mob);
            mob.setHealth(0);
        }
        savePersisted();
        tell(player, "Killed.");
    }

    public void toggleFreezeAll(Player player) {
        List<Mob> mobs = activeMobs(player);
        boolean anyFrozen = mobs.stream().anyMatch(m -> plugin.freeze().isFrozen(m));
        for (Mob mob : mobs) {
            if (anyFrozen) {
                plugin.freeze().unfreeze(mob);
            } else if (!plugin.freeze().isFrozen(mob)) {
                plugin.freeze().freeze(mob);
            }
        }
        tell(player, anyFrozen ? "Unfrozen." : "Frozen.");
    }

    private void tell(Player player, String message) {
        TextUtil.actionBar(player, "<yellow>[" + activeGroup(player) + "] "
                + activeMobs(player).size() + " mob(s): <white>" + message);
    }

    private void feedback(Player player, Mob mob) {
        if (plugin.mobParticles()) {
            mob.getWorld().spawnParticle(Particle.HEART,
                    mob.getLocation().add(0, mob.getHeight() + 0.3, 0), 3, 0.3, 0.2, 0.3, 0);
        }
        if (plugin.mobSound()) {
            player.playSound(mob.getLocation(), "block.note_block.pling", 0.7f, 1.4f);
        }
    }

    private double maxHealth(LivingEntity entity) {
        for (String key : new String[]{"max_health", "generic.max_health"}) {
            Attribute attribute = Registry.ATTRIBUTE.get(NamespacedKey.minecraft(key));
            if (attribute != null) {
                AttributeInstance instance = entity.getAttribute(attribute);
                if (instance != null) {
                    return instance.getValue();
                }
            }
        }
        return 20.0;
    }

    // ---- Formations ----

    public List<String> formationNames(Player player) {
        return new ArrayList<>(formations
                .getOrDefault(player.getUniqueId(), Map.of()).keySet());
    }

    public void saveFormation(Player player, String name) {
        String clean = name.trim();
        if (clean.isBlank()) {
            TextUtil.actionBar(player, "<red>Invalid formation name.");
            return;
        }
        List<Mob> mobs = activeMobs(player);
        if (mobs.isEmpty()) {
            TextUtil.actionBar(player, "<red>No mobs in the active group to save.");
            return;
        }
        Location origin = player.getLocation();
        List<double[]> offsets = new ArrayList<>();
        for (Mob mob : mobs) {
            Location loc = mob.getLocation();
            offsets.add(new double[]{loc.getX() - origin.getX(),
                    loc.getY() - origin.getY(), loc.getZ() - origin.getZ()});
        }
        formations.computeIfAbsent(player.getUniqueId(), k -> new LinkedHashMap<>())
                .put(clean, offsets);
        saveFormations();
        TextUtil.actionBar(player, "<yellow>Formation <white>" + clean
                + "</white> saved <gray>(" + offsets.size() + " position(s), group "
                + activeGroup(player) + ").");
    }

    public void recallFormation(Player player, String name) {
        List<double[]> offsets = formations
                .getOrDefault(player.getUniqueId(), Map.of()).get(name);
        if (offsets == null || offsets.isEmpty()) {
            TextUtil.actionBar(player, "<red>No formation named " + name + ".");
            return;
        }
        List<Mob> mobs = activeMobs(player);
        Location origin = player.getLocation();
        for (int i = 0; i < mobs.size(); i++) {
            double[] offset = offsets.get(Math.min(i, offsets.size() - 1));
            Location dest = origin.clone().add(offset[0], offset[1], offset[2]);
            Controlled c = controlled.get(mobs.get(i).getUniqueId());
            if (c != null) {
                c.mode = Mode.MOVE;
                c.moveTo = dest;
                c.targetId = null;
            }
        }
        savePersisted();
        tell(player, "Formation '" + name + "' - move into position.");
    }

    public void deleteFormation(Player player, String name) {
        Map<String, List<double[]>> mine = formations.get(player.getUniqueId());
        if (mine != null && mine.remove(name) != null) {
            saveFormations();
            TextUtil.actionBar(player, "<red>Formation deleted: <white>" + name);
        }
    }

    // ---- Poses ----

    public void applyPose(Player player, String pose) {
        List<Mob> mobs = activeMobs(player);
        for (Mob mob : mobs) {
            try {
                switch (pose) {
                    case "sit" -> {
                        mob.getPathfinder().stopPathfinding();
                        mob.setPose(Pose.SITTING, true);
                    }
                    case "lie" -> {
                        mob.getPathfinder().stopPathfinding();
                        mob.setPose(Pose.SLEEPING, true);
                    }
                    case "jump" -> mob.setVelocity(
                            mob.getVelocity().setY(0.55));
                    case "swing" -> mob.swingMainHand();
                    case "look" -> mob.lookAt(player);
                    case "spin" -> spin(mob);
                    case "reset" -> mob.setPose(Pose.STANDING, false);
                    default -> {
                    }
                }
            } catch (Exception ex) {
                // Some mobs/versions reject poses - stop them instead.
                mob.getPathfinder().stopPathfinding();
                mob.lookAt(player);
            }
            feedback(player, mob);
        }
        tell(player, "Pose: " + pose + ".");
    }

    private void spin(Mob mob) {
        float startYaw = mob.getLocation().getYaw();
        int[] step = {0};
        org.bukkit.scheduler.BukkitTask[] task = new org.bukkit.scheduler.BukkitTask[1];
        task[0] = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!mob.isValid() || step[0] >= 10) {
                task[0].cancel();
                return;
            }
            step[0]++;
            Location loc = mob.getLocation();
            loc.setYaw(startYaw + step[0] * 36f);
            mob.teleport(loc);
        }, 0L, 2L);
    }

    // ---- Persistence ----

    public void savePersisted() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Controlled c : controlled.values()) {
            String base = "mobs." + c.mobId + ".";
            yaml.set(base + "owner", c.ownerId.toString());
            yaml.set(base + "group", c.group);
            yaml.set(base + "mode", c.mode.name());
        }
        try {
            yaml.save(dataFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save controlled-mobs.yml: "
                    + ex.getMessage());
        }
    }

    private void loadPersisted() {
        if (!dataFile.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(dataFile);
        ConfigurationSection root = yaml.getConfigurationSection("mobs");
        if (root == null) {
            return;
        }
        for (String mobId : root.getKeys(false)) {
            ConfigurationSection s = root.getConfigurationSection(mobId);
            if (s == null) {
                continue;
            }
            try {
                Controlled c = new Controlled(UUID.fromString(mobId),
                        UUID.fromString(s.getString("owner", "")), false);
                c.group = s.getString("group", "default");
                try {
                    c.mode = Mode.valueOf(s.getString("mode", "NONE"));
                } catch (IllegalArgumentException ignored) {
                    c.mode = Mode.NONE;
                }
                // ATTACK/MOVE targets don't survive a restart.
                if (c.mode == Mode.ATTACK || c.mode == Mode.MOVE) {
                    c.mode = Mode.NONE;
                }
                controlled.put(c.mobId, c);
            } catch (IllegalArgumentException ignored) {
                // Bad UUID in file - skip that entry.
            }
        }
        if (!controlled.isEmpty()) {
            plugin.getLogger().info("Restored tracking for " + controlled.size()
                    + " controlled mob(s).");
        }
    }

    private void reattachLoaded() {
        for (Controlled c : controlled.values()) {
            Entity entity = Bukkit.getEntity(c.mobId);
            if (entity instanceof Mob mob && mob.isValid()) {
                applyGlow(mob);
                mob.setTarget(null);
            }
        }
    }

    private void saveFormations() {
        YamlConfiguration yaml = new YamlConfiguration();
        for (Map.Entry<UUID, Map<String, List<double[]>>> owner : formations.entrySet()) {
            for (Map.Entry<String, List<double[]>> formation : owner.getValue().entrySet()) {
                List<String> lines = new ArrayList<>();
                for (double[] o : formation.getValue()) {
                    lines.add(o[0] + "," + o[1] + "," + o[2]);
                }
                yaml.set("owners." + owner.getKey() + "." + formation.getKey(), lines);
            }
        }
        try {
            yaml.save(formationsFile);
        } catch (IOException ex) {
            plugin.getLogger().warning("Could not save formations.yml: " + ex.getMessage());
        }
    }

    private void loadFormations() {
        if (!formationsFile.exists()) {
            return;
        }
        YamlConfiguration yaml = YamlConfiguration.loadConfiguration(formationsFile);
        ConfigurationSection root = yaml.getConfigurationSection("owners");
        if (root == null) {
            return;
        }
        for (String ownerId : root.getKeys(false)) {
            ConfigurationSection ownerSection = root.getConfigurationSection(ownerId);
            if (ownerSection == null) {
                continue;
            }
            try {
                Map<String, List<double[]>> mine = new LinkedHashMap<>();
                for (String name : ownerSection.getKeys(false)) {
                    List<double[]> offsets = new ArrayList<>();
                    for (String line : ownerSection.getStringList(name)) {
                        String[] parts = line.split(",");
                        if (parts.length == 3) {
                            offsets.add(new double[]{Double.parseDouble(parts[0]),
                                    Double.parseDouble(parts[1]),
                                    Double.parseDouble(parts[2])});
                        }
                    }
                    if (!offsets.isEmpty()) {
                        mine.put(name, offsets);
                    }
                }
                formations.put(UUID.fromString(ownerId), mine);
            } catch (RuntimeException ignored) {
                // Bad entry - skip.
            }
        }
    }

    private void tick() {
        // Keep entries for unloaded mobs (persistence); only drop mobs
        // that are loaded and dead/removed.
        boolean pruned = controlled.values().removeIf(c -> {
            Entity entity = Bukkit.getEntity(c.mobId);
            return entity != null && (!entity.isValid()
                    || (entity instanceof LivingEntity living && living.isDead()));
        });
        if (pruned) {
            savePersisted();
        }
        double followSpeed = plugin.getConfig().getDouble("mob-controller.follow-speed", 1.2);
        double attackDamage = plugin.getConfig().getDouble("mob-controller.attack-damage", 4.0);

        for (Controlled c : new ArrayList<>(controlled.values())) {
            Entity entity = Bukkit.getEntity(c.mobId);
            Player owner = Bukkit.getPlayer(c.ownerId);
            if (!(entity instanceof Mob mob) || owner == null) {
                continue;
            }
            if (plugin.freeze().isFrozen(mob)) {
                continue;
            }
            // Controlled mobs never turn on their owner.
            if (mob.getTarget() != null && mob.getTarget().getUniqueId().equals(c.ownerId)) {
                mob.setTarget(null);
            }
            switch (c.mode) {
                case FOLLOW -> {
                    mob.setAware(true);
                    double distance = mob.getLocation().distance(owner.getLocation());
                    if (distance > 40) {
                        mob.teleport(owner.getLocation());
                    } else if (distance > 3) {
                        mob.getPathfinder().moveTo(owner.getLocation(), followSpeed);
                    }
                    mob.lookAt(owner);
                }
                case STAY -> {
                    mob.getPathfinder().stopPathfinding();
                    mob.setVelocity(new Vector(0, mob.getVelocity().getY(), 0));
                }
                case MOVE -> {
                    mob.setAware(true);
                    if (c.moveTo != null) {
                        if (mob.getLocation().distance(c.moveTo) < 1.5) {
                            c.mode = Mode.NONE;
                            mob.getPathfinder().stopPathfinding();
                        } else {
                            mob.getPathfinder().moveTo(c.moveTo, followSpeed);
                        }
                    }
                }
                case ATTACK -> {
                    mob.setAware(true);
                    Entity targetEntity = c.targetId == null ? null : Bukkit.getEntity(c.targetId);
                    if (targetEntity instanceof LivingEntity target && target.isValid()
                            && !target.isDead()) {
                        mob.setTarget(target);
                        mob.getPathfinder().moveTo(target.getLocation(), followSpeed + 0.2);
                        mob.lookAt(target);
                        double reach = 2.2 + mob.getWidth() / 2;
                        if (mob.getLocation().distance(target.getLocation()) < reach
                                && System.currentTimeMillis() - c.lastHit > 900) {
                            c.lastHit = System.currentTimeMillis();
                            mob.swingMainHand();
                            target.damage(attackDamage, mob);
                        }
                    } else {
                        c.mode = Mode.NONE;
                        mob.setTarget(null);
                    }
                }
                case NONE -> {
                }
            }
        }
    }

    @EventHandler
    public void onTarget(EntityTargetEvent event) {
        Controlled c = controlled.get(event.getEntity().getUniqueId());
        if (c != null && event.getTarget() != null
                && event.getTarget().getUniqueId().equals(c.ownerId)) {
            event.setCancelled(true);
        }
    }

    @EventHandler
    public void onDeath(EntityDeathEvent event) {
        if (controlled.remove(event.getEntity().getUniqueId()) != null) {
            clearGlow(event.getEntity());
            savePersisted();
        }
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        for (Entity entity : event.getEntities()) {
            if (entity instanceof Mob mob && controlled.containsKey(mob.getUniqueId())) {
                applyGlow(mob);
                mob.setTarget(null);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        // Controlled mobs stay tracked (and persisted) while the owner
        // is offline - they just idle until the owner returns.
        pending.remove(event.getPlayer().getUniqueId());
        activeGroup.remove(event.getPlayer().getUniqueId());
        savePersisted();
    }
}
