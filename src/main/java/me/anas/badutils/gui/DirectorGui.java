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

public class DirectorGui extends GuiBase implements Listener {

    public DirectorGui(BadUtilsPlugin plugin, GuiManager gui) {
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

        if (holder instanceof PresetListHolder list) {
            clickPresetList(player, list, slot, event);
        } else if (holder instanceof PickerHolder picker) {
            clickPicker(player, picker, slot);
        } else if (holder instanceof EditorHolder editor) {
            clickEditor(player, editor, slot, event);
        } else if (holder instanceof EffectsHolder effects) {
            clickEffects(player, effects, slot, event);
        } else if (holder instanceof ConfirmDeleteHolder confirm) {
            if (slot == 11 && adminOnly(player)) {
                plugin.presets().remove(confirm.presetId);
                plugin.presets().save();
                TextUtil.actionBar(player, "<red>Preset deleted.");
                later(() -> openPresetList(player, 0));
            } else if (slot == 15) {
                later(() -> openPresetList(player, 0));
            }
        }
    }

    static class PresetListHolder extends BaseHolder {
        final int page;
        PresetListHolder(int page) { this.page = page; }
    }

    static class PickerHolder extends BaseHolder {
        final Preset preset; // null when picking for a scene
        final Scene scene;   // null when picking for a preset
        final java.util.Set<UUID> selected = new java.util.HashSet<>();
        PickerHolder(Preset preset) { this.preset = preset; this.scene = null; }
        PickerHolder(Scene scene) { this.preset = null; this.scene = scene; }
    }

    static class EditorHolder extends BaseHolder {
        final Preset draft;
        boolean isNew;
        EditorHolder(Preset draft, boolean isNew) { this.draft = draft; this.isNew = isNew; }
    }

    static class EffectsHolder extends BaseHolder {
        final Preset draft;
        final boolean isNew;
        EffectsHolder(Preset draft, boolean isNew) { this.draft = draft; this.isNew = isNew; }
    }

    static class ConfirmDeleteHolder extends BaseHolder {
        final String presetId;
        ConfirmDeleteHolder(String presetId) { this.presetId = presetId; }
    }

    record SoundOption(String key, String label) {}
    record EffectOption(String key, String label, Material icon) {}

    private static final List<SoundOption> SOUNDS = List.of(
            new SoundOption("", "None"),
            new SoundOption("entity.player.levelup", "Level Up"),
            new SoundOption("ui.toast.challenge_complete", "Challenge Complete"),
            new SoundOption("entity.lightning_bolt.thunder", "Thunder"),
            new SoundOption("entity.ender_dragon.growl", "Dragon Growl"),
            new SoundOption("entity.wither.spawn", "Wither Spawn"),
            new SoundOption("entity.warden.roar", "Warden Roar"),
            new SoundOption("entity.enderman.scream", "Enderman Scream"),
            new SoundOption("block.bell.use", "Bell"),
            new SoundOption("block.anvil.land", "Anvil Land"),
            new SoundOption("entity.generic.explode", "Explosion"),
            new SoundOption("block.portal.travel", "Portal"),
            new SoundOption("event.raid.horn", "Raid Horn"),
            new SoundOption("item.goat_horn.sound.0", "Goat Horn"),
            new SoundOption("block.note_block.pling", "Note Pling"),
            new SoundOption("entity.experience_orb.pickup", "XP Orb"),
            new SoundOption("entity.firework_rocket.launch", "Firework"),
            new SoundOption("ambient.cave", "Cave Ambience"));

    private static final List<String> PARTICLES = List.of(
            "", "FLAME", "HEART", "NOTE", "PORTAL", "CRIT", "LAVA", "SNOWFLAKE",
            "ELECTRIC_SPARK", "SOUL", "END_ROD", "DRAGON_BREATH",
            "HAPPY_VILLAGER", "ANGRY_VILLAGER", "ENCHANT");

    private static final long[] TIMES = {-1, 1000, 6000, 12000, 13000, 18000, 23000};
    private static final String[] TIME_LABELS =
            {"Don't change", "Day", "Noon", "Sunset", "Night", "Midnight", "Sunrise"};

    private static final List<String> WEATHERS = List.of("", "clear", "rain", "thunder");
    private static final List<String> GAMEMODES =
            List.of("", "SURVIVAL", "CREATIVE", "ADVENTURE", "SPECTATOR");

    private static final List<EffectOption> EFFECTS = List.of(
            new EffectOption("speed", "Speed", Material.SUGAR),
            new EffectOption("slowness", "Slowness", Material.SOUL_SAND),
            new EffectOption("haste", "Haste", Material.GOLDEN_PICKAXE),
            new EffectOption("mining_fatigue", "Mining Fatigue", Material.WOODEN_PICKAXE),
            new EffectOption("strength", "Strength", Material.BLAZE_POWDER),
            new EffectOption("jump_boost", "Jump Boost", Material.RABBIT_FOOT),
            new EffectOption("regeneration", "Regeneration", Material.GHAST_TEAR),
            new EffectOption("resistance", "Resistance", Material.IRON_CHESTPLATE),
            new EffectOption("fire_resistance", "Fire Resistance", Material.MAGMA_CREAM),
            new EffectOption("water_breathing", "Water Breathing", Material.PUFFERFISH),
            new EffectOption("invisibility", "Invisibility", Material.GLASS),
            new EffectOption("blindness", "Blindness", Material.INK_SAC),
            new EffectOption("night_vision", "Night Vision", Material.GOLDEN_CARROT),
            new EffectOption("weakness", "Weakness", Material.FERMENTED_SPIDER_EYE),
            new EffectOption("poison", "Poison", Material.SPIDER_EYE),
            new EffectOption("wither", "Wither", Material.WITHER_ROSE),
            new EffectOption("health_boost", "Health Boost", Material.GOLDEN_APPLE),
            new EffectOption("absorption", "Absorption", Material.ENCHANTED_GOLDEN_APPLE),
            new EffectOption("saturation", "Saturation", Material.COOKED_BEEF),
            new EffectOption("glowing", "Glowing", Material.GLOWSTONE_DUST),
            new EffectOption("levitation", "Levitation", Material.SHULKER_SHELL),
            new EffectOption("slow_falling", "Slow Falling", Material.FEATHER),
            new EffectOption("darkness", "Darkness", Material.ECHO_SHARD),
            new EffectOption("luck", "Luck", Material.EMERALD),
            new EffectOption("unluck", "Bad Luck", Material.DEAD_BUSH),
            new EffectOption("nausea", "Nausea", Material.MUSHROOM_STEW),
            new EffectOption("hunger", "Hunger", Material.ROTTEN_FLESH),
            new EffectOption("instant_health", "Instant Health", Material.GLISTERING_MELON_SLICE),
            new EffectOption("hero_of_the_village", "Hero of the Village", Material.WHITE_BANNER),
            new EffectOption("conduit_power", "Conduit Power", Material.HEART_OF_THE_SEA),
            new EffectOption("dolphins_grace", "Dolphin's Grace", Material.COD));

    public void openPresetList(Player player, int page) {
        List<Preset> all = plugin.presets().all();
        int maxPage = Math.max(0, (all.size() - 1) / 45);
        int current = Math.min(Math.max(0, page), maxPage);

        PresetListHolder holder = new PresetListHolder(current);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Director Presets</bold></gold>"));
        holder.inventory = inv;
        fill(inv);

        for (int i = 0; i < 45; i++) {
            int index = current * 45 + i;
            if (index >= all.size()) {
                break;
            }
            Preset preset = all.get(index);
            Material icon = Material.matchMaterial(preset.icon);
            if (icon == null) icon = Material.PAPER;
            List<String> lore = new ArrayList<>(summaryLines(preset));
            lore.add("<dark_gray>Permission: " + preset.permissionNode());
            if (!plugin.canUsePreset(player, preset)) {
                lore.add("<red>✘ No permission to use this preset");
            }
            lore.add("");
            lore.add("<green>Left-click: <gray>run for everyone");
            lore.add("<green>Right-click: <gray>choose players");
            lore.add("<yellow>Shift + left-click: <gray>edit");
            lore.add("<yellow>Q: <gray>get this preset as an item");
            lore.add("<red>Shift + right-click: <gray>delete");
            inv.setItem(i, TextUtil.item(icon,
                    preset.name.isEmpty() ? "<gold>Preset</gold>" : preset.name, lore));
        }
        if (all.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No presets yet", List.of(
                    "<gray>Click <green>Create Preset</green><gray> below to make one.")));
        }

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Previous page",
                List.of("<gray>Page " + (current + 1) + " / " + (maxPage + 1))));
        inv.setItem(47, TextUtil.item(Material.ANVIL, "<green><bold>Create Preset</bold></green>",
                List.of("<gray>Make a new director preset.")));
        inv.setItem(48, TextUtil.item(Material.FIREWORK_ROCKET, "<gold><bold>Scenes</bold></gold>",
                List.of("<gray>Chain presets with delays:",
                        "<gray>title, wait 3s, thunder...")));
        inv.setItem(49, TextUtil.item(Material.BOOK, "<gold>How it works", List.of(
                "<gray>A preset can set title, subtitle,",
                "<gray>action bar, sounds, effects, time,",
                "<gray>weather and more. Everything is",
                "<gray>optional - one action is enough.",
                "",
                "<gray>Text supports <white>MiniMessage</white><gray>, e.g.",
                "<gold><bold>gold bold text</bold></gold><gray>, gradients, hex colours.",
                "<gray>Placeholders: <white>%player%</white><gray> and <white>%executor%</white>")));
        inv.setItem(51, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        inv.setItem(53, TextUtil.item(Material.ARROW, "<white>Next page",
                List.of("<gray>Page " + (current + 1) + " / " + (maxPage + 1))));
        player.openInventory(inv);
    }

    private List<String> summaryLines(Preset p) {
        List<String> lines = new ArrayList<>();
        if (!p.title.isEmpty()) lines.add("<gray>Title: <white>" + TextUtil.truncate(p.title, 32));
        if (!p.subtitle.isEmpty()) lines.add("<gray>Subtitle: <white>" + TextUtil.truncate(p.subtitle, 32));
        if (!p.actionbar.isEmpty()) lines.add("<gray>Action bar: <white>" + TextUtil.truncate(p.actionbar, 32));
        if (!p.message.isEmpty()) lines.add("<gray>Message: <white>" + TextUtil.truncate(p.message, 32));
        if (!p.sound.isEmpty()) lines.add("<gray>Sound: <white>" + soundLabel(p.sound));
        if (!p.effects.isEmpty()) {
            List<String> names = new ArrayList<>();
            for (Preset.EffectData e : p.effects) {
                names.add(pretty(e.type) + " " + roman(e.amplifier + 1) + " (" + e.seconds + "s)");
            }
            lines.add("<gray>Effects: <white>" + TextUtil.truncate(String.join(", ", names), 40));
        }
        if (p.time >= 0) lines.add("<gray>Time: <white>" + timeLabel(p.time));
        if (!p.weather.isEmpty()) lines.add("<gray>Weather: <white>" + pretty(p.weather));
        if (!p.gamemode.isEmpty()) lines.add("<gray>Gamemode: <white>" + pretty(p.gamemode));
        List<String> toggles = new ArrayList<>();
        if (p.heal) toggles.add("Heal");
        if (p.feed) toggles.add("Feed");
        if (p.clearEffects) toggles.add("Clear effects");
        if (p.lightning) toggles.add("Lightning");
        if (p.teleportToExecutor) toggles.add("Teleport to me");
        if (!toggles.isEmpty()) lines.add("<gray>Also: <white>" + String.join(", ", toggles));
        if (!p.particles.isEmpty()) lines.add("<gray>Particles: <white>" + pretty(p.particles));
        if (!p.command.isEmpty()) lines.add("<gray>Command: <white>" + TextUtil.truncate(p.command, 32));
        if (lines.isEmpty()) lines.add("<red>Nothing set yet - shift+left-click to edit.");
        return lines;
    }

    public void openScenePicker(Player player, Scene scene) {
        PickerHolder holder = new PickerHolder(scene);
        buildPicker(player, holder);
    }

    public void openPicker(Player player, Preset preset) {
        PickerHolder holder = new PickerHolder(preset);
        buildPicker(player, holder);
    }

    private void buildPicker(Player player, PickerHolder holder) {
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Choose Players</bold></gold>"));
        holder.inventory = inv;
        fill(inv);

        List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
        online.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
        for (int i = 0; i < Math.min(45, online.size()); i++) {
            Player target = online.get(i);
            boolean selected = holder.selected.contains(target.getUniqueId());
            ItemStack head = TextUtil.item(Material.PLAYER_HEAD,
                    (selected ? "<green>" : "<white>") + target.getName(),
                    List.of(selected ? "<green>✔ Selected" : "<gray>Click to select"));
            ItemMeta meta = head.getItemMeta();
            if (meta instanceof SkullMeta skull) {
                skull.setOwningPlayer(target);
                if (selected) {
                    glow(meta);
                }
                head.setItemMeta(meta);
            }
            inv.setItem(i, head);
        }

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back", List.of()));
        inv.setItem(47, TextUtil.item(Material.LIME_DYE, "<green>Select all", List.of()));
        inv.setItem(48, TextUtil.item(Material.GRAY_DYE, "<gray>Clear selection", List.of()));
        inv.setItem(49, TextUtil.item(Material.EMERALD,
                holder.scene != null ? "<green><bold>Run Scene</bold></green>"
                        : "<green><bold>Run Preset</bold></green>",
                List.of("<gray>Selected: <white>" + holder.selected.size() + "</white> player(s)",
                        "<gray>" + (holder.scene != null ? "Scene: <white>"
                                + TextUtil.plain(holder.scene.name)
                                : "Preset: <white>" + TextUtil.plain(holder.preset.name)))));
        inv.setItem(53, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    public void openEditor(Player player, Preset draft, boolean isNew) {
        if (!adminOnly(player)) {
            return;
        }
        EditorHolder holder = new EditorHolder(draft, isNew);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Edit Preset</bold></gold>"));
        holder.inventory = inv;
        fill(inv);
        Preset p = draft;

        inv.setItem(0, field(Material.NAME_TAG, "Preset Name", p.name,
                "<green>Left-click: <gray>type a name in chat",
                "<gray>MiniMessage works. The preset id",
                "<gray>never changes, so preset items",
                "<gray>keep working after a rename."));
        Material icon = Material.matchMaterial(p.icon);
        inv.setItem(1, field(icon == null ? Material.PAPER : icon, "Icon",
                "<white>" + pretty(p.icon),
                "<green>Left / right-click: <gray>cycle icons",
                "<yellow>Shift + left-click: <gray>type a material name"));
        inv.setItem(2, textField(Material.OAK_SIGN, "Title", p.title));
        inv.setItem(3, textField(Material.BIRCH_SIGN, "Subtitle", p.subtitle));
        inv.setItem(4, textField(Material.ITEM_FRAME, "Action Bar", p.actionbar));
        inv.setItem(5, textField(Material.WRITABLE_BOOK, "Chat Message", p.message));
        inv.setItem(6, field(Material.NOTE_BLOCK, "Sound",
                p.sound.isEmpty() ? "<dark_gray>Not set" : "<white>" + soundLabel(p.sound),
                "<green>Left / right-click: <gray>cycle sounds",
                "<yellow>Shift + left-click: <gray>type a sound key",
                "<gray>e.g. entity.ender_dragon.growl"));
        inv.setItem(7, field(Material.REDSTONE, "Sound Volume",
                "<white>" + String.format("%.1f", p.soundVolume),
                "<green>Left-click: <gray>+0.5   <green>Right-click: <gray>-0.5"));
        inv.setItem(8, field(Material.REPEATER, "Sound Pitch",
                "<white>" + String.format("%.1f", p.soundPitch),
                "<green>Left-click: <gray>+0.1   <green>Right-click: <gray>-0.1"));

        inv.setItem(9, field(Material.BREWING_STAND, "Effects",
                p.effects.isEmpty() ? "<dark_gray>None" : "<white>" + p.effects.size() + " effect(s)",
                "<green>Left-click: <gray>choose effects"));
        inv.setItem(10, field(Material.CLOCK, "Time", "<white>" + timeLabel(p.time),
                "<green>Left / right-click: <gray>cycle"));
        inv.setItem(11, field(Material.WATER_BUCKET, "Weather",
                p.weather.isEmpty() ? "<dark_gray>Don't change" : "<white>" + pretty(p.weather),
                "<green>Left / right-click: <gray>cycle"));
        inv.setItem(12, field(Material.GRASS_BLOCK, "Gamemode",
                p.gamemode.isEmpty() ? "<dark_gray>Don't change" : "<white>" + pretty(p.gamemode),
                "<green>Left / right-click: <gray>cycle"));
        inv.setItem(13, toggle(Material.GOLDEN_APPLE, "Heal", p.heal));
        inv.setItem(14, toggle(Material.COOKED_BEEF, "Feed", p.feed));
        inv.setItem(15, toggle(Material.MILK_BUCKET, "Clear Effects", p.clearEffects));
        inv.setItem(16, toggle(Material.LIGHTNING_ROD, "Lightning Strike", p.lightning));
        inv.setItem(17, field(Material.FIREWORK_STAR, "Particles",
                p.particles.isEmpty() ? "<dark_gray>None" : "<white>" + pretty(p.particles),
                "<green>Left / right-click: <gray>cycle"));

        inv.setItem(18, toggle(Material.ENDER_PEARL, "Teleport Targets To Me", p.teleportToExecutor));
        inv.setItem(19, textField(Material.COMMAND_BLOCK, "Console Command", p.command,
                "<gray>Runs as console per target.",
                "<gray>Use <white>%player%</white><gray> for the target."));
        inv.setItem(20, TextUtil.item(Material.LIME_DYE, "<green>Test On Me</green>",
                List.of("<gray>Run this preset on yourself",
                        "<gray>(without saving first).")));
        inv.setItem(21, TextUtil.item(Material.EMERALD, "<green>Test On Everyone</green>",
                List.of("<gray>Run this preset on all online",
                        "<gray>players (without saving first).")));
        inv.setItem(22, TextUtil.item(Material.CHEST, "<gold>Get Preset Item</gold>",
                List.of("<gray>Saves the preset and gives you",
                        "<gray>an item for it. Right-click the",
                        "<gray>item to run the preset.")));

        inv.setItem(23, field(Material.NAME_TAG, "Item Name",
                p.itemName.isBlank() ? "<dark_gray>Same as preset name" : p.itemName,
                "<green>Left-click: <gray>type in chat (MiniMessage)",
                "<red>Right-click: <gray>use preset name"));
        inv.setItem(24, field(Material.WRITABLE_BOOK, "Item Lore",
                p.itemLore.isEmpty() ? "<dark_gray>Default line"
                        : "<white>" + p.itemLore.size() + " line(s)",
                "<green>Left-click: <gray>type lore, lines split with |",
                "<red>Right-click: <gray>default lore"));
        inv.setItem(25, toggle(Material.GLOWSTONE_DUST, "Item Glow", p.itemGlow));
        inv.setItem(26, field(Material.PAINTING, "Item Model Data",
                "<white>" + p.itemModelData,
                "<green>Left / right-click: <gray>+/- 1 (resource packs)",
                "<yellow>Shift + click: <gray>+/- 100"));
        inv.setItem(27, field(Material.TRIPWIRE_HOOK, "Permission",
                "<white>" + p.permissionNode(),
                "<gray>Who may use this preset / its item.",
                "<gray>Op by default. Give this node to let",
                "<gray>someone use only this preset.",
                "<green>Left-click: <gray>custom node",
                "<red>Right-click: <gray>default node"));

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back",
                List.of("<gray>Discard unsaved changes.")));
        inv.setItem(49, TextUtil.item(Material.EMERALD_BLOCK, "<green><bold>Save Preset</bold></green>",
                List.of("<gray>Saves to presets.yml.")));
        if (!isNew) {
            inv.setItem(53, TextUtil.item(Material.TNT, "<red>Delete Preset",
                    List.of("<gray>Preset items for it stop working.")));
        }
        player.openInventory(inv);
    }

    private void openEffects(Player player, Preset draft, boolean isNew) {
        EffectsHolder holder = new EffectsHolder(draft, isNew);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>Preset Effects</bold></gold>"));
        holder.inventory = inv;
        fill(inv);

        for (int i = 0; i < EFFECTS.size(); i++) {
            EffectOption option = EFFECTS.get(i);
            Preset.EffectData current = draft.findEffect(option.key());
            List<String> lore = new ArrayList<>();
            if (current != null) {
                lore.add("<green>✔ " + option.label() + " " + roman(current.amplifier + 1)
                        + " for " + current.seconds + "s");
            } else {
                lore.add("<dark_gray>Not applied");
            }
            lore.add("");
            lore.add("<green>Left-click: <gray>toggle on/off");
            lore.add("<green>Right-click: <gray>cycle level");
            lore.add("<yellow>Shift + left / right: <gray>duration +/-10s");
            ItemStack stack = TextUtil.item(option.icon(),
                    (current != null ? "<green>" : "<white>") + option.label(), lore);
            if (current != null) {
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    glow(meta);
                    stack.setItemMeta(meta);
                }
            }
            inv.setItem(i, stack);
        }
        inv.setItem(49, TextUtil.item(Material.ARROW, "<white>Back to editor", List.of()));
        player.openInventory(inv);
    }

    private void openConfirmDelete(Player player, String presetId) {
        ConfirmDeleteHolder holder = new ConfirmDeleteHolder(presetId);
        Inventory inv = Bukkit.createInventory(holder, 27,
                TextUtil.parse("<red><bold>Delete Preset?</bold></red>"));
        holder.inventory = inv;
        fill(inv);
        Preset preset = plugin.presets().get(presetId);
        String name = preset == null ? presetId : TextUtil.plain(preset.name);
        inv.setItem(11, TextUtil.item(Material.RED_WOOL, "<red><bold>Yes, delete</bold></red>",
                List.of("<gray>Delete <white>" + name + "</white><gray> forever.")));
        inv.setItem(15, TextUtil.item(Material.GREEN_WOOL, "<green><bold>No, keep it</bold></green>",
                List.of()));
        player.openInventory(inv);
    }

    private void clickPresetList(Player player, PresetListHolder holder, int slot,
                                 InventoryClickEvent event) {
        List<Preset> all = plugin.presets().all();
        if (slot < 45) {
            int index = holder.page * 45 + slot;
            if (index >= all.size()) {
                return;
            }
            Preset preset = all.get(index);
            boolean admin = plugin.isAdmin(player);
            if (event.getClick() == ClickType.DROP) {
                if (!admin) { noPerm(player, "getting preset items"); return; }
                give(player, plugin.items().presetItem(preset));
                TextUtil.actionBar(player, "<gold>Preset item given: <white>"
                        + TextUtil.plain(preset.name));
            } else if (event.isShiftClick() && event.isLeftClick()) {
                if (!admin) { noPerm(player, "editing presets"); return; }
                later(() -> openEditor(player, preset.copy(), false));
            } else if (event.isShiftClick() && event.isRightClick()) {
                if (!admin) { noPerm(player, "deleting presets"); return; }
                later(() -> openConfirmDelete(player, preset.id));
            } else if (event.isRightClick()) {
                if (!plugin.canUsePreset(player, preset)) {
                    noPerm(player, "this preset");
                    return;
                }
                later(() -> openPicker(player, preset));
            } else if (event.isLeftClick()) {
                if (!plugin.canUsePreset(player, preset)) {
                    noPerm(player, "this preset");
                    return;
                }
                player.closeInventory();
                plugin.presets().execute(player, preset,
                        new ArrayList<>(Bukkit.getOnlinePlayers()));
            }
            return;
        }
        switch (slot) {
            case 45 -> later(() -> openPresetList(player, holder.page - 1));
            case 47 -> {
                if (adminOnly(player)) {
                    createPreset(player);
                }
            }
            case 48 -> later(() -> gui.openSceneList(player));
            case 51 -> player.closeInventory();
            case 53 -> later(() -> openPresetList(player, holder.page + 1));
            default -> {
            }
        }
    }

    private void createPreset(Player player) {
        plugin.chatInput().request(player,
                "<gold>Type a name for the new preset.</gold>",
                text -> {
                    if (text.equalsIgnoreCase("cancel") || text.equalsIgnoreCase("none")
                            || text.isBlank()) {
                        openPresetList(player, 0);
                        return;
                    }
                    Preset draft = new Preset(plugin.presets().uniqueId(text));
                    draft.name = text;
                    openEditor(player, draft, true);
                });
    }

    private void clickPicker(Player player, PickerHolder holder, int slot) {
        if (slot < 45) {
            List<Player> online = new ArrayList<>(Bukkit.getOnlinePlayers());
            online.sort((a, b) -> a.getName().compareToIgnoreCase(b.getName()));
            if (slot < online.size()) {
                UUID id = online.get(slot).getUniqueId();
                if (!holder.selected.remove(id)) {
                    holder.selected.add(id);
                }
                later(() -> buildPicker(player, holder));
            }
            return;
        }
        switch (slot) {
            case 45 -> later(() -> {
                if (holder.scene != null) {
                    gui.openSceneList(player);
                } else {
                    openPresetList(player, 0);
                }
            });
            case 47 -> {
                for (Player online : Bukkit.getOnlinePlayers()) {
                    holder.selected.add(online.getUniqueId());
                }
                later(() -> buildPicker(player, holder));
            }
            case 48 -> {
                holder.selected.clear();
                later(() -> buildPicker(player, holder));
            }
            case 49 -> {
                List<Player> targets = new ArrayList<>();
                for (UUID id : holder.selected) {
                    Player target = Bukkit.getPlayer(id);
                    if (target != null) {
                        targets.add(target);
                    }
                }
                if (targets.isEmpty()) {
                    TextUtil.actionBar(player, "<red>Select at least one player first.");
                } else if (holder.scene != null) {
                    if (gui.canRunScene(player, holder.scene)) {
                        player.closeInventory();
                        plugin.scenes().run(player, holder.scene, targets);
                    }
                } else if (!plugin.canUsePreset(player, holder.preset)) {
                    noPerm(player, "this preset");
                } else {
                    player.closeInventory();
                    plugin.presets().execute(player, holder.preset, targets);
                }
            }
            case 53 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void clickEditor(Player player, EditorHolder holder, int slot,
                             InventoryClickEvent event) {
        Preset p = holder.draft;
        boolean shift = event.isShiftClick();
        boolean right = event.isRightClick();
        Runnable refresh = () -> later(() -> openEditor(player, p, holder.isNew));

        switch (slot) {
            case 0 -> textInput(player, holder, "Preset name", right, value -> p.name = value);
            case 1 -> {
                if (shift) {
                    plugin.chatInput().request(player,
                            "<gold>Type a material name for the icon, e.g. <white>DIAMOND_SWORD</white><gold>.</gold>",
                            text -> {
                                if (!text.equalsIgnoreCase("cancel")) {
                                    Material material = Material.matchMaterial(text.trim());
                                    if (material != null && material.isItem()) {
                                        p.icon = material.name();
                                    } else {
                                        TextUtil.actionBar(player, "<red>Unknown material: " + text);
                                    }
                                }
                                openEditor(player, p, holder.isNew);
                            });
                } else {
                    Material current = Material.matchMaterial(p.icon);
                    int index = current == null ? 0 : ICONS.indexOf(current);
                    index = Math.floorMod(index + (right ? -1 : 1), ICONS.size());
                    p.icon = ICONS.get(index).name();
                    refresh.run();
                }
            }
            case 2 -> textInput(player, holder, "Title", right, value -> p.title = value);
            case 3 -> textInput(player, holder, "Subtitle", right, value -> p.subtitle = value);
            case 4 -> textInput(player, holder, "Action bar text", right, value -> p.actionbar = value);
            case 5 -> textInput(player, holder, "Chat message", right, value -> p.message = value);
            case 6 -> {
                if (shift) {
                    plugin.chatInput().request(player,
                            "<gold>Type a sound key, e.g. <white>entity.ender_dragon.growl</white><gold>.</gold>",
                            text -> {
                                if (text.equalsIgnoreCase("none")) {
                                    p.sound = "";
                                } else if (!text.equalsIgnoreCase("cancel")) {
                                    p.sound = text.trim().toLowerCase();
                                }
                                openEditor(player, p, holder.isNew);
                            });
                } else if (right && event.getClick() == ClickType.RIGHT && isCustomSound(p.sound)) {
                    p.sound = "";
                    refresh.run();
                } else {
                    int index = 0;
                    for (int i = 0; i < SOUNDS.size(); i++) {
                        if (SOUNDS.get(i).key().equals(p.sound)) {
                            index = i;
                            break;
                        }
                    }
                    index = Math.floorMod(index + (right ? -1 : 1), SOUNDS.size());
                    p.sound = SOUNDS.get(index).key();
                    if (!p.sound.isEmpty() && plugin.masterSounds()) {
                        player.playSound(player.getLocation(), p.sound, p.soundVolume, p.soundPitch);
                    }
                    refresh.run();
                }
            }
            case 7 -> {
                p.soundVolume = clamp(p.soundVolume + (right ? -0.5f : 0.5f), 0f, 5f);
                refresh.run();
            }
            case 8 -> {
                p.soundPitch = clamp(p.soundPitch + (right ? -0.1f : 0.1f), 0.5f, 2f);
                refresh.run();
            }
            case 9 -> later(() -> openEffects(player, p, holder.isNew));
            case 10 -> {
                int index = 0;
                for (int i = 0; i < TIMES.length; i++) {
                    if (TIMES[i] == p.time) index = i;
                }
                p.time = TIMES[Math.floorMod(index + (right ? -1 : 1), TIMES.length)];
                refresh.run();
            }
            case 11 -> {
                p.weather = cycle(WEATHERS, p.weather, right);
                refresh.run();
            }
            case 12 -> {
                p.gamemode = cycle(GAMEMODES, p.gamemode, right);
                refresh.run();
            }
            case 13 -> { p.heal = !p.heal; refresh.run(); }
            case 14 -> { p.feed = !p.feed; refresh.run(); }
            case 15 -> { p.clearEffects = !p.clearEffects; refresh.run(); }
            case 16 -> { p.lightning = !p.lightning; refresh.run(); }
            case 17 -> {
                p.particles = cycle(PARTICLES, p.particles, right);
                refresh.run();
            }
            case 18 -> { p.teleportToExecutor = !p.teleportToExecutor; refresh.run(); }
            case 19 -> textInput(player, holder, "Console command", right, value -> p.command = value);
            case 20 -> {
                if (validate(player, p, false)) {
                    player.closeInventory();
                    plugin.presets().execute(player, p, List.of(player));
                }
            }
            case 21 -> {
                if (validate(player, p, false)) {
                    player.closeInventory();
                    plugin.presets().execute(player, p,
                            new ArrayList<>(Bukkit.getOnlinePlayers()));
                }
            }
            case 23 -> textInput(player, holder, "Item name", right,
                    value -> p.itemName = value);
            case 24 -> loreInput(player, right, lines -> p.itemLore = lines, refresh);
            case 25 -> { p.itemGlow = !p.itemGlow; refresh.run(); }
            case 26 -> {
                int delta = (shift ? 100 : 1) * (right ? -1 : 1);
                p.itemModelData = Math.max(0, p.itemModelData + delta);
                refresh.run();
            }
            case 27 -> permissionInput(player, right,
                    value -> p.permission = value, refresh);
            case 22 -> {
                if (saveDraft(player, holder)) {
                    give(player, plugin.items().presetItem(p));
                    TextUtil.actionBar(player, "<gold>Saved. Preset item given: <white>"
                            + TextUtil.plain(p.name));
                    refresh.run();
                }
            }
            case 45 -> later(() -> openPresetList(player, 0));
            case 49 -> {
                if (saveDraft(player, holder)) {
                    TextUtil.actionBar(player, "<green>Preset saved: <white>"
                            + TextUtil.plain(p.name));
                    later(() -> openPresetList(player, 0));
                }
            }
            case 53 -> {
                if (!holder.isNew) {
                    later(() -> openConfirmDelete(player, p.id));
                }
            }
            default -> {
            }
        }
    }

    private void textInput(Player player, EditorHolder holder, String label, boolean clear,
                           java.util.function.Consumer<String> setter) {
        if (clear) {
            setter.accept("");
            later(() -> openEditor(player, holder.draft, holder.isNew));
            return;
        }
        plugin.chatInput().request(player,
                "<gold>Type the " + label.toLowerCase() + ".</gold>",
                text -> {
                    if (text.equalsIgnoreCase("none")) {
                        setter.accept("");
                    } else if (!text.equalsIgnoreCase("cancel")) {
                        setter.accept(text);
                    }
                    openEditor(player, holder.draft, holder.isNew);
                });
    }

    private boolean validate(Player player, Preset p, boolean requireName) {
        if (requireName && TextUtil.plain(p.name).isEmpty()) {
            TextUtil.actionBar(player, "<red>Give the preset a name first.");
            return false;
        }
        if (!p.hasAnyAction()) {
            TextUtil.actionBar(player, "<red>Set at least one thing first (title, sound, effect, ...).");
            return false;
        }
        return true;
    }

    private boolean saveDraft(Player player, EditorHolder holder) {
        Preset p = holder.draft;
        if (!validate(player, p, true)) {
            return false;
        }
        if (holder.isNew && plugin.presets().get(p.id) != null) {
            p.id = plugin.presets().uniqueId(p.name);
        }
        plugin.presets().put(p.copy());
        plugin.presets().save();
        // The draft exists now. Without this, saving again (e.g. after
        // "Get Preset Item", which stays in the editor) would treat it as
        // new, mint a fresh id and leave a duplicate preset behind.
        holder.isNew = false;
        return true;
    }

    private void clickEffects(Player player, EffectsHolder holder, int slot,
                              InventoryClickEvent event) {
        if (slot == 49) {
            later(() -> openEditor(player, holder.draft, holder.isNew));
            return;
        }
        if (slot >= EFFECTS.size()) {
            return;
        }
        EffectOption option = EFFECTS.get(slot);
        Preset.EffectData current = holder.draft.findEffect(option.key());
        if (event.isShiftClick()) {
            if (current == null) {
                current = new Preset.EffectData(option.key(), 30, 0);
                holder.draft.effects.add(current);
            }
            int delta = event.isRightClick() ? -10 : 10;
            current.seconds = Math.max(5, Math.min(600, current.seconds + delta));
        } else if (event.isRightClick()) {
            if (current == null) {
                holder.draft.effects.add(new Preset.EffectData(option.key(), 30, 0));
            } else {
                current.amplifier = (current.amplifier + 1) % 5;
            }
        } else if (current != null) {
            holder.draft.effects.remove(current);
        } else {
            holder.draft.effects.add(new Preset.EffectData(option.key(), 30, 0));
        }
        later(() -> openEffects(player, holder.draft, holder.isNew));
    }

    private boolean isCustomSound(String sound) {
        if (sound.isEmpty()) {
            return false;
        }
        for (SoundOption option : SOUNDS) {
            if (option.key().equals(sound)) {
                return false;
            }
        }
        return true;
    }

    private String soundLabel(String key) {
        for (SoundOption option : SOUNDS) {
            if (option.key().equals(key)) {
                return option.label();
            }
        }
        return key;
    }

    private String timeLabel(long time) {
        for (int i = 0; i < TIMES.length; i++) {
            if (TIMES[i] == time) {
                return TIME_LABELS[i];
            }
        }
        return "Time " + time;
    }

}
