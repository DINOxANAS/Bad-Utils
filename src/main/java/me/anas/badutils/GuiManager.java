package me.anas.badutils;

import me.anas.badutils.gui.ChunkGui;
import me.anas.badutils.gui.DirectorGui;
import me.anas.badutils.gui.ExplosionGui;
import me.anas.badutils.gui.FreezeGui;
import me.anas.badutils.gui.ItemsGui;
import me.anas.badutils.gui.MobGui;
import me.anas.badutils.gui.SceneGui;
import org.bukkit.entity.Player;

import java.util.UUID;

// Thin facade over one GUI class per area (me.anas.badutils.gui).
// Callers keep using plugin.gui().openX(...); each sub-GUI registers
// its own click listener here.
public class GuiManager {

    private final ItemsGui items;
    private final DirectorGui director;
    private final ExplosionGui explosion;
    private final MobGui mob;
    private final FreezeGui freeze;
    private final ChunkGui chunk;
    private final SceneGui scene;

    public GuiManager(BadUtilsPlugin plugin) {
        this.items = new ItemsGui(plugin, this);
        this.director = new DirectorGui(plugin, this);
        this.explosion = new ExplosionGui(plugin, this);
        this.mob = new MobGui(plugin, this);
        this.freeze = new FreezeGui(plugin, this);
        this.chunk = new ChunkGui(plugin, this);
        this.scene = new SceneGui(plugin, this);
        var pm = plugin.getServer().getPluginManager();
        pm.registerEvents(items, plugin);
        pm.registerEvents(director, plugin);
        pm.registerEvents(explosion, plugin);
        pm.registerEvents(mob, plugin);
        pm.registerEvents(freeze, plugin);
        pm.registerEvents(chunk, plugin);
        pm.registerEvents(scene, plugin);
    }

    public void openItemsGui(Player player) {
        items.openItemsGui(player);
    }

    public void openEffectsSettings(Player player) {
        items.openEffectsSettings(player);
    }

    public void openPresetList(Player player, int page) {
        director.openPresetList(player, page);
    }

    public void openPicker(Player player, Preset preset) {
        director.openPicker(player, preset);
    }

    public void openScenePicker(Player player, Scene scene) {
        director.openScenePicker(player, scene);
    }

    public void openEditor(Player player, Preset draft, boolean isNew) {
        director.openEditor(player, draft, isNew);
    }

    public void openFrozenList(Player player) {
        freeze.openFrozenList(player);
    }

    public void openChunkSettings(Player player) {
        chunk.openChunkSettings(player);
    }

    public void openUndoHistory(Player player) {
        chunk.openUndoHistory(player);
    }

    public void openExplosionList(Player player) {
        explosion.openExplosionList(player);
    }

    public void openExplosionEditor(Player player, ExplosionPreset draft, boolean isNew) {
        explosion.openExplosionEditor(player, draft, isNew);
    }

    public void openExplosionUndoHistory(Player player) {
        explosion.openExplosionUndoHistory(player);
    }

    public void openMobControl(Player player, UUID focusMobId) {
        mob.openMobControl(player, focusMobId);
    }

    public void openControlledList(Player player) {
        mob.openControlledList(player);
    }

    public void openPoses(Player player, UUID focusMobId) {
        mob.openPoses(player, focusMobId);
    }

    public void openFormations(Player player, UUID focusMobId) {
        mob.openFormations(player, focusMobId);
    }

    public void openSceneList(Player player) {
        scene.openSceneList(player);
    }

    public boolean canRunScene(Player player, Scene target) {
        return scene.canRunScene(player, target);
    }

    public void openSceneEditor(Player player, Scene draft, boolean isNew) {
        scene.openSceneEditor(player, draft, isNew);
    }
}
