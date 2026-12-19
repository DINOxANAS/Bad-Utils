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
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.EntityDeathEvent;
import org.bukkit.event.entity.EntityTargetEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.util.Vector;

import java.util.ArrayList;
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

    private final BadUtilsPlugin plugin;
    private final Map<UUID, Controlled> controlled = new HashMap<>();
    private final Map<UUID, PendingOrder> pending = new HashMap<>();

    public MobControlManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        Bukkit.getScheduler().runTaskTimer(plugin, this::tick, 10L, 10L);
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

    public void select(Player player, Mob mob) {
        Controlled existing = controlled.get(mob.getUniqueId());
        if (existing == null) {
            controlled.put(mob.getUniqueId(),
                    new Controlled(mob.getUniqueId(), player.getUniqueId(), mob.isGlowing()));
            applyGlow(mob);
            mob.setTarget(null);
        } else {
            existing.ownerId = player.getUniqueId();
        }
        feedback(player, mob);
        TextUtil.actionBar(player, "<yellow>Controlling <white>"
                + FreezeManager.displayName(mob) + "</white> <gray>("
                + controlledBy(player).size() + " mob(s) total)");
    }

    public void release(Player player, Mob mob) {
        Controlled c = controlled.remove(mob.getUniqueId());
        if (c != null) {
            clearGlow(mob);
            mob.setGlowing(c.wasGlowing);
            mob.setTarget(null);
            mob.getPathfinder().stopPathfinding();
            mob.setAware(true);
        }
    }

    public void releaseAll(Player player) {
        for (Mob mob : controlledBy(player)) {
            release(player, mob);
        }
        pending.remove(player.getUniqueId());
        TextUtil.actionBar(player, "<yellow>Released all controlled mobs.");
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
            if (c.ownerId.equals(player.getUniqueId())) {
                action.accept(c);
            }
        }
    }

    public void orderFollow(Player player) {
        applyToAll(player, c -> { c.mode = Mode.FOLLOW; c.targetId = null; });
        tell(player, "Following you.");
    }

    public void orderStay(Player player) {
        applyToAll(player, c -> { c.mode = Mode.STAY; c.targetId = null; });
        for (Mob mob : controlledBy(player)) {
            mob.setTarget(null);
            mob.getPathfinder().stopPathfinding();
        }
        tell(player, "Staying put.");
    }

    public void orderWander(Player player) {
        applyToAll(player, c -> { c.mode = Mode.NONE; c.targetId = null; });
        for (Mob mob : controlledBy(player)) {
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
        List<Mob> mobs = controlledBy(player);
        for (int i = 0; i < mobs.size(); i++) {
            Location loc = player.getLocation().clone()
                    .add(Math.cos(i) * 1.5, 0, Math.sin(i) * 1.5);
            mobs.get(i).teleport(loc);
            feedback(player, mobs.get(i));
        }
        tell(player, "Teleported to you.");
    }

    public void healAll(Player player) {
        for (Mob mob : controlledBy(player)) {
            mob.setHealth(maxHealth(mob));
            feedback(player, mob);
        }
        tell(player, "Healed.");
    }

    public void killAll(Player player) {
        for (Mob mob : new ArrayList<>(controlledBy(player))) {
            controlled.remove(mob.getUniqueId());
            clearGlow(mob);
            mob.setHealth(0);
        }
        tell(player, "Killed.");
    }

    public void toggleFreezeAll(Player player) {
        List<Mob> mobs = controlledBy(player);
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
        TextUtil.actionBar(player, "<yellow>" + controlledBy(player).size()
                + " mob(s): <white>" + message);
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

    private void tick() {
        controlled.values().removeIf(c -> {
            Entity entity = Bukkit.getEntity(c.mobId);
            return entity == null || !entity.isValid();
        });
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
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        for (Mob mob : controlledBy(player)) {
            release(player, mob);
        }
        pending.remove(player.getUniqueId());
    }
}
