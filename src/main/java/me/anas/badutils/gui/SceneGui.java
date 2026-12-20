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

public class SceneGui extends GuiBase implements Listener {

    public SceneGui(BadUtilsPlugin plugin, GuiManager gui) {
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

        if (holder instanceof SceneListHolder) {
            clickSceneList(player, slot, event);
        } else if (holder instanceof SceneEditorHolder editor) {
            clickSceneEditor(player, editor, slot, event);
        } else if (holder instanceof SceneStepPickerHolder picker) {
            clickSceneStepPicker(player, picker, slot);
        } else if (holder instanceof SceneConfirmHolder confirm) {
            if (slot == 11 && adminOnly(player)) {
                plugin.scenes().remove(confirm.sceneId);
                plugin.scenes().save();
                TextUtil.actionBar(player, "<red>Scene deleted.");
                later(() -> openSceneList(player));
            } else if (slot == 15) {
                later(() -> openSceneList(player));
            }
        }
    }

    static class SceneListHolder extends BaseHolder {
    }

    static class SceneEditorHolder extends BaseHolder {
        final Scene draft;
        boolean isNew;
        SceneEditorHolder(Scene draft, boolean isNew) { this.draft = draft; this.isNew = isNew; }
    }

    static class SceneConfirmHolder extends BaseHolder {
        final String sceneId;
        SceneConfirmHolder(String sceneId) { this.sceneId = sceneId; }
    }

    static class SceneStepPickerHolder extends BaseHolder {
        final SceneEditorHolder editor;
        SceneStepPickerHolder(SceneEditorHolder editor) { this.editor = editor; }
    }

    private static final int[] STEP_DELAYS = {0, 1, 2, 3, 5, 10, 15, 30};

    public void openSceneList(Player player) {
        SceneListHolder holder = new SceneListHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Scenes</bold></gold>"));
        holder.inventory = inv;
        fill(inv);

        List<Scene> all = plugin.scenes().all();
        for (int i = 0; i < Math.min(45, all.size()); i++) {
            Scene scene = all.get(i);
            Material icon = Material.matchMaterial(scene.icon);
            if (icon == null) icon = Material.NETHER_STAR;
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Steps: <white>" + scene.steps.size()
                    + "</white> <gray>Total: <white>" + scene.totalSeconds() + "s");
            for (int s = 0; s < Math.min(6, scene.steps.size()); s++) {
                Scene.Step step = scene.steps.get(s);
                Preset preset = plugin.presets().get(step.presetId);
                lore.add("<dark_gray>" + (s + 1) + ". <gray>"
                        + (preset == null ? "<red>" + step.presetId + " (missing)"
                                : TextUtil.plain(preset.name))
                        + " <dark_gray>after " + step.delaySeconds + "s");
            }
            if (scene.steps.size() > 6) {
                lore.add("<dark_gray>...and " + (scene.steps.size() - 6) + " more");
            }
            lore.add("<dark_gray>Permission: " + scene.permissionNode());
            if (!plugin.canUseScene(player, scene)) {
                lore.add("<red>✘ No permission to run this scene");
            }
            lore.add("");
            lore.add("<green>Left-click: <gray>run for everyone");
            lore.add("<green>Right-click: <gray>choose players");
            lore.add("<yellow>Shift + left-click: <gray>edit");
            lore.add("<yellow>Q: <gray>get this scene as an item");
            lore.add("<red>Shift + right-click: <gray>delete");
            inv.setItem(i, TextUtil.item(icon,
                    scene.name.isEmpty() ? "<gold>Scene</gold>" : scene.name, lore));
        }
        if (all.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No scenes yet", List.of(
                    "<gray>A scene chains presets with delays:",
                    "<gray>title, wait 3s, thunder, wait 5s...",
                    "<gray>Click <green>Create Scene</green><gray> below.")));
        }
        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back to Presets", List.of()));
        inv.setItem(47, TextUtil.item(Material.ANVIL, "<green><bold>Create Scene</bold></green>",
                List.of("<gray>Chain presets into a sequence.")));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickSceneList(Player player, int slot, InventoryClickEvent event) {
        List<Scene> all = plugin.scenes().all();
        if (slot < 45 && slot < all.size()) {
            Scene scene = all.get(slot);
            boolean admin = plugin.isAdmin(player);
            if (event.getClick() == ClickType.DROP) {
                if (!admin) { noPerm(player, "getting scene items"); return; }
                giveAndTell(player, plugin.items().sceneItem(scene),
                        TextUtil.plain(scene.name));
            } else if (event.isShiftClick() && event.isLeftClick()) {
                if (!admin) { noPerm(player, "editing scenes"); return; }
                later(() -> openSceneEditor(player, scene.copy(), false));
            } else if (event.isShiftClick() && event.isRightClick()) {
                if (!admin) { noPerm(player, "deleting scenes"); return; }
                later(() -> openSceneConfirmDelete(player, scene.id));
            } else if (event.isRightClick()) {
                if (!canRunScene(player, scene)) return;
                later(() -> gui.openScenePicker(player, scene));
            } else if (event.isLeftClick()) {
                if (!canRunScene(player, scene)) return;
                player.closeInventory();
                plugin.scenes().run(player, scene,
                        new ArrayList<>(Bukkit.getOnlinePlayers()));
            }
            return;
        }
        switch (slot) {
            case 45 -> later(() -> gui.openPresetList(player, 0));
            case 47 -> {
                if (adminOnly(player)) {
                    plugin.chatInput().request(player,
                            "<gold>Type a name for the new scene.</gold>",
                            text -> {
                                if (text.equalsIgnoreCase("cancel")
                                        || text.equalsIgnoreCase("none") || text.isBlank()) {
                                    openSceneList(player);
                                    return;
                                }
                                Scene draft = new Scene(plugin.scenes().uniqueId(text));
                                draft.name = text;
                                openSceneEditor(player, draft, true);
                            });
                }
            }
            case 49 -> player.closeInventory();
            default -> {
            }
        }
    }

    public boolean canRunScene(Player player, Scene scene) {
        if (!plugin.canUseScene(player, scene)) {
            noPerm(player, "this scene");
            return false;
        }
        if (!plugin.canAction(player, "badutils.action.scene.run")) {
            noPerm(player, "running scenes");
            return false;
        }
        return true;
    }

    private void openSceneConfirmDelete(Player player, String sceneId) {
        SceneConfirmHolder holder = new SceneConfirmHolder(sceneId);
        Inventory inv = Bukkit.createInventory(holder, 27,
                TextUtil.parse("<red><bold>Delete Scene?</bold></red>"));
        holder.inventory = inv;
        fill(inv);
        Scene scene = plugin.scenes().get(sceneId);
        String name = scene == null ? sceneId : TextUtil.plain(scene.name);
        inv.setItem(11, TextUtil.item(Material.RED_WOOL, "<red><bold>Yes, delete</bold></red>",
                List.of("<gray>Delete <white>" + name + "</white><gray> forever.")));
        inv.setItem(15, TextUtil.item(Material.GREEN_WOOL, "<green><bold>No, keep it</bold></green>",
                List.of()));
        player.openInventory(inv);
    }

    public void openSceneEditor(Player player, Scene draft, boolean isNew) {
        if (!adminOnly(player)) {
            return;
        }
        SceneEditorHolder holder = new SceneEditorHolder(draft, isNew);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Edit Scene</bold></gold>"));
        holder.inventory = inv;
        fill(inv);
        Scene s = draft;

        inv.setItem(0, field(Material.NAME_TAG, "Scene Name", s.name,
                "<green>Left-click: <gray>type a name in chat",
                "<gray>MiniMessage works. The scene id",
                "<gray>never changes, so scene items",
                "<gray>keep working after a rename."));
        Material icon = Material.matchMaterial(s.icon);
        inv.setItem(1, field(icon == null ? Material.NETHER_STAR : icon, "Icon",
                "<white>" + pretty(s.icon),
                "<green>Left / right-click: <gray>cycle icons",
                "<yellow>Shift + left-click: <gray>type a material name"));
        inv.setItem(2, field(Material.TRIPWIRE_HOOK, "Permission",
                "<white>" + s.permissionNode(),
                "<gray>Who may run this scene / its item.",
                "<gray>Op by default.",
                "<green>Left-click: <gray>custom node",
                "<red>Right-click: <gray>default node"));
        inv.setItem(3, field(Material.NAME_TAG, "Item Name",
                s.itemName.isBlank() ? "<dark_gray>Same as scene name" : s.itemName,
                "<green>Left-click: <gray>type in chat (MiniMessage)",
                "<red>Right-click: <gray>use scene name"));
        inv.setItem(4, field(Material.WRITABLE_BOOK, "Item Lore",
                s.itemLore.isEmpty() ? "<dark_gray>Default line"
                        : "<white>" + s.itemLore.size() + " line(s)",
                "<green>Left-click: <gray>type lore, lines split with |",
                "<red>Right-click: <gray>default lore"));
        inv.setItem(5, toggle(Material.GLOWSTONE_DUST, "Item Glow", s.itemGlow));
        inv.setItem(6, field(Material.PAINTING, "Item Model Data",
                "<white>" + s.itemModelData,
                "<green>Left / right-click: <gray>+/- 1 (resource packs)",
                "<yellow>Shift + click: <gray>+/- 100"));
        inv.setItem(7, TextUtil.item(Material.FIREWORK_ROCKET, "<gold>Test Run</gold>",
                List.of("<gray>Run the scene on yourself",
                        "<gray>(unsaved steps included).")));
        inv.setItem(8, TextUtil.item(Material.CHEST, "<gold>Get Scene Item</gold>",
                List.of("<gray>Saves and gives you an item for",
                        "<gray>this scene. Right-click it to run.")));

        for (int i = 0; i < Math.min(27, s.steps.size()); i++) {
            Scene.Step step = s.steps.get(i);
            Preset preset = plugin.presets().get(step.presetId);
            Material stepIcon = preset == null ? Material.BARRIER
                    : Material.matchMaterial(preset.icon);
            inv.setItem(9 + i, TextUtil.item(
                    stepIcon == null ? Material.PAPER : stepIcon,
                    "<white>" + (i + 1) + ". "
                            + (preset == null ? "<red>" + step.presetId + " (missing)"
                                    : TextUtil.plain(preset.name)),
                    List.of("<gray>Delay before this step: <white>"
                                    + step.delaySeconds + "s",
                            "",
                            "<green>Left / right-click: <gray>cycle delay",
                            "<yellow>Shift + left-click: <gray>move up",
                            "<yellow>Q: <gray>move down",
                            "<red>Shift + right-click: <gray>remove step")));
        }
        if (s.steps.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No steps yet", List.of(
                    "<gray>Click <green>Add Step</green><gray> below and",
                    "<gray>pick a preset. Delays add up.")));
        }

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back",
                List.of("<gray>Discard unsaved changes.")));
        inv.setItem(47, TextUtil.item(Material.ANVIL, "<green><bold>Add Step</bold></green>",
                List.of("<gray>Pick a preset to append.")));
        inv.setItem(49, TextUtil.item(Material.EMERALD_BLOCK, "<green><bold>Save Scene</bold></green>",
                List.of("<gray>Saves to scenes.yml.",
                        "<gray>Total length: <white>" + s.totalSeconds() + "s")));
        if (!isNew) {
            inv.setItem(53, TextUtil.item(Material.TNT, "<red>Delete Scene", List.of()));
        }
        player.openInventory(inv);
    }

    private void clickSceneEditor(Player player, SceneEditorHolder holder, int slot,
                                  InventoryClickEvent event) {
        Scene s = holder.draft;
        boolean shift = event.isShiftClick();
        boolean right = event.isRightClick();
        Runnable refresh = () -> later(() -> openSceneEditor(player, s, holder.isNew));

        if (slot >= 9 && slot < 36) {
            int index = slot - 9;
            if (index >= s.steps.size()) {
                return;
            }
            Scene.Step step = s.steps.get(index);
            if (event.getClick() == ClickType.DROP) {
                if (index < s.steps.size() - 1) {
                    s.steps.remove(index);
                    s.steps.add(index + 1, step);
                }
            } else if (shift && right) {
                s.steps.remove(index);
            } else if (shift) {
                if (index > 0) {
                    s.steps.remove(index);
                    s.steps.add(index - 1, step);
                }
            } else {
                int at = 0;
                for (int i = 0; i < STEP_DELAYS.length; i++) {
                    if (STEP_DELAYS[i] == step.delaySeconds) at = i;
                }
                step.delaySeconds = STEP_DELAYS[Math.floorMod(
                        at + (right ? -1 : 1), STEP_DELAYS.length)];
            }
            refresh.run();
            return;
        }

        switch (slot) {
            case 0 -> sceneTextInput(player, holder, "Scene name", right,
                    value -> s.name = value);
            case 1 -> {
                if (shift) {
                    plugin.chatInput().request(player,
                            "<gold>Type a material name for the icon, e.g. <white>NETHER_STAR</white><gold>.</gold>",
                            text -> {
                                if (!text.equalsIgnoreCase("cancel")) {
                                    Material material = Material.matchMaterial(text.trim());
                                    if (material != null && material.isItem()) {
                                        s.icon = material.name();
                                    } else {
                                        TextUtil.actionBar(player, "<red>Unknown material: " + text);
                                    }
                                }
                                openSceneEditor(player, s, holder.isNew);
                            });
                } else {
                    Material current = Material.matchMaterial(s.icon);
                    int index = current == null ? 0 : ICONS.indexOf(current);
                    index = Math.floorMod(index + (right ? -1 : 1), ICONS.size());
                    s.icon = ICONS.get(index).name();
                    refresh.run();
                }
            }
            case 2 -> permissionInput(player, right, value -> s.permission = value, refresh);
            case 3 -> sceneTextInput(player, holder, "Item name", right,
                    value -> s.itemName = value);
            case 4 -> loreInput(player, right, lines -> s.itemLore = lines, refresh);
            case 5 -> { s.itemGlow = !s.itemGlow; refresh.run(); }
            case 6 -> {
                int delta = (shift ? 100 : 1) * (right ? -1 : 1);
                s.itemModelData = Math.max(0, s.itemModelData + delta);
                refresh.run();
            }
            case 7 -> {
                player.closeInventory();
                plugin.scenes().run(player, s, List.of(player));
            }
            case 8 -> {
                if (saveSceneDraft(player, holder)) {
                    give(player, plugin.items().sceneItem(s));
                    TextUtil.actionBar(player, "<gold>Saved. Scene item given: <white>"
                            + TextUtil.plain(s.name));
                    refresh.run();
                }
            }
            case 45 -> later(() -> openSceneList(player));
            case 47 -> later(() -> openSceneStepPicker(player, holder));
            case 49 -> {
                if (saveSceneDraft(player, holder)) {
                    TextUtil.actionBar(player, "<green>Scene saved: <white>"
                            + TextUtil.plain(s.name));
                    later(() -> openSceneList(player));
                }
            }
            case 53 -> {
                if (!holder.isNew) {
                    later(() -> openSceneConfirmDelete(player, s.id));
                }
            }
            default -> {
            }
        }
    }

    private void sceneTextInput(Player player, SceneEditorHolder holder, String label,
                                boolean clear, java.util.function.Consumer<String> setter) {
        if (clear) {
            setter.accept("");
            later(() -> openSceneEditor(player, holder.draft, holder.isNew));
            return;
        }
        plugin.chatInput().request(player, "<gold>Type the " + label.toLowerCase() + ".</gold>",
                text -> {
                    if (text.equalsIgnoreCase("none")) {
                        setter.accept("");
                    } else if (!text.equalsIgnoreCase("cancel")) {
                        setter.accept(text);
                    }
                    openSceneEditor(player, holder.draft, holder.isNew);
                });
    }

    private boolean saveSceneDraft(Player player, SceneEditorHolder holder) {
        Scene s = holder.draft;
        if (TextUtil.plain(s.name).isEmpty()) {
            TextUtil.actionBar(player, "<red>Give the scene a name first.");
            return false;
        }
        if (s.steps.isEmpty()) {
            TextUtil.actionBar(player, "<red>Add at least one step first.");
            return false;
        }
        if (holder.isNew && plugin.scenes().get(s.id) != null) {
            s.id = plugin.scenes().uniqueId(s.name);
        }
        plugin.scenes().put(s.copy());
        plugin.scenes().save();
        return true;
    }

    private void openSceneStepPicker(Player player, SceneEditorHolder editor) {
        SceneStepPickerHolder holder = new SceneStepPickerHolder(editor);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Add Step - Pick Preset</bold></gold>"));
        holder.inventory = inv;
        fill(inv);
        List<Preset> all = plugin.presets().all();
        for (int i = 0; i < Math.min(45, all.size()); i++) {
            Preset preset = all.get(i);
            Material icon = Material.matchMaterial(preset.icon);
            inv.setItem(i, TextUtil.item(icon == null ? Material.PAPER : icon,
                    preset.name.isEmpty() ? "<gold>Preset</gold>" : preset.name,
                    List.of("<gray>Id: <white>" + preset.id, "",
                            "<green>Left-click: <gray>append as next step")));
        }
        if (all.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No presets yet", List.of(
                    "<gray>Create a director preset first.")));
        }
        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back to editor", List.of()));
        player.openInventory(inv);
    }

    private void clickSceneStepPicker(Player player, SceneStepPickerHolder holder, int slot) {
        SceneEditorHolder editor = holder.editor;
        if (slot < 45) {
            List<Preset> all = plugin.presets().all();
            if (slot < all.size()) {
                int delay = editor.draft.steps.isEmpty() ? 0 : 3;
                editor.draft.steps.add(new Scene.Step(all.get(slot).id, delay));
                later(() -> openSceneEditor(player, editor.draft, editor.isNew));
            }
        } else if (slot == 45) {
            later(() -> openSceneEditor(player, editor.draft, editor.isNew));
        }
    }

}
