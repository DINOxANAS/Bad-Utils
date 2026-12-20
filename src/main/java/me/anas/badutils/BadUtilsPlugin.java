package me.anas.badutils;

import org.bukkit.entity.Player;
import org.bukkit.permissions.Permission;
import org.bukkit.permissions.PermissionDefault;
import org.bukkit.plugin.java.JavaPlugin;

public class BadUtilsPlugin extends JavaPlugin {

    private Items items;
    private PresetManager presets;
    private FreezeManager freeze;
    private GuiManager gui;
    private ChatInput chatInput;
    private ChunkDeleter chunkDeleter;
    private ChunkUndoManager chunkUndo;
    private ExplosionManager explosions;
    private ExplosionUndoManager explosionUndo;
    private SceneManager scenes;
    private MobControlManager mobControl;

    @Override
    public void onEnable() {
        saveDefaultConfig();

        items = new Items(this);
        presets = new PresetManager(this);
        presets.load();
        freeze = new FreezeManager(this);
        gui = new GuiManager(this);
        chatInput = new ChatInput(this);
        chunkDeleter = new ChunkDeleter(this);
        chunkUndo = new ChunkUndoManager(this);
        explosions = new ExplosionManager(this);
        explosions.load();
        explosionUndo = new ExplosionUndoManager(this);
        scenes = new SceneManager(this);
        scenes.load();
        mobControl = new MobControlManager(this);

        getServer().getPluginManager().registerEvents(new ItemListener(this), this);
        getServer().getPluginManager().registerEvents(freeze, this);
        getServer().getPluginManager().registerEvents(chatInput, this);
        getServer().getPluginManager().registerEvents(mobControl, this);
        getServer().getPluginManager().registerEvents(explosions, this);

        BadUtilsCommand command = new BadUtilsCommand(this);
        getCommand("badutils").setExecutor(command);
        getCommand("badutils").setTabCompleter(command);

        getLogger().info("BAD Utils enabled - Chunk Remover/Restorer, Freeze Clock, "
                + "Director Remote + Scenes, Explosion Remote/Restorer, Mob Controller.");
    }

    @Override
    public void onDisable() {
        if (freeze != null) {
            freeze.unfreezeAll();
        }
    }

    // Every particle/sound checks a master switch plus its own toggle.
    // All of them live in config.yml and can be flipped in the settings
    // GUI (/bu) or with /bu toggle <name> [on|off].

    public boolean masterParticles() {
        return getConfig().getBoolean("effects.particles", true);
    }

    public boolean masterSounds() {
        return getConfig().getBoolean("effects.sounds", true);
    }

    public boolean chunkParticles() {
        return masterParticles() && getConfig().getBoolean("chunk-remover.particles",
                getConfig().getBoolean("chunk-remover.particles-and-sound", true));
    }

    public boolean chunkSound() {
        return masterSounds() && getConfig().getBoolean("chunk-remover.sound",
                getConfig().getBoolean("chunk-remover.particles-and-sound", true));
    }

    public boolean freezeParticles() {
        return masterParticles() && getConfig().getBoolean("freeze-clock.particles", true);
    }

    public boolean freezeSound() {
        return masterSounds() && getConfig().getBoolean("freeze-clock.sound", true);
    }

    public boolean presetParticles() {
        return masterParticles() && getConfig().getBoolean("director.preset-particles", true);
    }

    public boolean presetSounds() {
        return masterSounds() && getConfig().getBoolean("director.preset-sounds", true);
    }

    public boolean explosionParticles() {
        return masterParticles() && getConfig().getBoolean("explosion.particles", true);
    }

    public boolean explosionSound() {
        return masterSounds() && getConfig().getBoolean("explosion.sound", true);
    }

    public boolean mobParticles() {
        return masterParticles() && getConfig().getBoolean("mob-controller.particles", true);
    }

    public boolean mobSound() {
        return masterSounds() && getConfig().getBoolean("mob-controller.sound", true);
    }

    public boolean guiSounds() {
        return masterSounds() && getConfig().getBoolean("gui.click-sounds", true);
    }

    // All op by default. Per item: badutils.use.<item>, per preset:
    // badutils.preset.<id> / badutils.explosion.<id> (or a custom node
    // from the editor). badutils.use = all items, badutils.preset.* and
    // badutils.explosion.* = all presets, badutils.admin = everything.

    public boolean isAdmin(Player player) {
        return player.hasPermission("badutils.admin");
    }

    public boolean canUseItem(Player player, String type) {
        return isAdmin(player)
                || player.hasPermission("badutils.use")
                || player.hasPermission("badutils.use." + type);
    }

    public boolean canUsePreset(Player player, Preset preset) {
        return isAdmin(player)
                || player.hasPermission("badutils.preset.*")
                || player.hasPermission(preset.permissionNode());
    }

    public boolean canUseExplosion(Player player, ExplosionPreset preset) {
        return isAdmin(player)
                || player.hasPermission("badutils.explosion.*")
                || player.hasPermission(preset.permissionNode());
    }

    public boolean canUseScene(Player player, Scene scene) {
        return isAdmin(player)
                || player.hasPermission("badutils.scene.*")
                || player.hasPermission(scene.permissionNode());
    }

    // Finer optional action nodes (badutils.action.*), all op by
    // default, checked in addition to item/preset nodes.
    public boolean canAction(Player player, String node) {
        return isAdmin(player) || player.hasPermission(node);
    }

    public void registerPermission(String node, String description) {
        if (getServer().getPluginManager().getPermission(node) == null) {
            getServer().getPluginManager().addPermission(
                    new Permission(node, description, PermissionDefault.OP));
        }
    }

    public void reloadAll() {
        reloadConfig();
        presets.load();
        explosions.load();
        scenes.load();
        if (mobControl != null) {
            mobControl.refreshGlow();
        }
    }

    public Items items() {
        return items;
    }

    public PresetManager presets() {
        return presets;
    }

    public FreezeManager freeze() {
        return freeze;
    }

    public GuiManager gui() {
        return gui;
    }

    public ChatInput chatInput() {
        return chatInput;
    }

    public ChunkDeleter chunkDeleter() {
        return chunkDeleter;
    }

    public ChunkUndoManager chunkUndo() {
        return chunkUndo;
    }

    public ExplosionManager explosions() {
        return explosions;
    }

    public MobControlManager mobControl() {
        return mobControl;
    }

    public ExplosionUndoManager explosionUndo() {
        return explosionUndo;
    }

    public SceneManager scenes() {
        return scenes;
    }

}
