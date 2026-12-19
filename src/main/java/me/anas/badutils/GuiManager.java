package me.anas.badutils;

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
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;

public class GuiManager implements Listener {

    private abstract static class BaseHolder implements InventoryHolder {
        Inventory inventory;

        @Override
        public Inventory getInventory() {
            return inventory;
        }
    }

    private static class PresetListHolder extends BaseHolder {
        final int page;
        PresetListHolder(int page) { this.page = page; }
    }

    private static class PickerHolder extends BaseHolder {
        final Preset preset;
        final Set<UUID> selected = new HashSet<>();
        PickerHolder(Preset preset) { this.preset = preset; }
    }

    private static class EditorHolder extends BaseHolder {
        final Preset draft;
        boolean isNew;
        EditorHolder(Preset draft, boolean isNew) { this.draft = draft; this.isNew = isNew; }
    }

    private static class EffectsHolder extends BaseHolder {
        final Preset draft;
        final boolean isNew;
        EffectsHolder(Preset draft, boolean isNew) { this.draft = draft; this.isNew = isNew; }
    }

    private static class ConfirmDeleteHolder extends BaseHolder {
        final String presetId;
        ConfirmDeleteHolder(String presetId) { this.presetId = presetId; }
    }

    private static class FrozenHolder extends BaseHolder {
    }

    private static class ChunkSettingsHolder extends BaseHolder {
    }

    private static class ItemsHolder extends BaseHolder {
    }

    private static class EffectsSettingsHolder extends BaseHolder {
    }

    private static class UndoHolder extends BaseHolder {
    }

    private static class ExplosionListHolder extends BaseHolder {
    }

    private static class ExplosionEditorHolder extends BaseHolder {
        final ExplosionPreset draft;
        final boolean isNew;
        ExplosionEditorHolder(ExplosionPreset draft, boolean isNew) {
            this.draft = draft;
            this.isNew = isNew;
        }
    }

    private static class ExplosionConfirmHolder extends BaseHolder {
        final String presetId;
        ExplosionConfirmHolder(String presetId) { this.presetId = presetId; }
    }

    private static class MobControlHolder extends BaseHolder {
        final java.util.UUID focusMobId;
        MobControlHolder(java.util.UUID focusMobId) { this.focusMobId = focusMobId; }
    }

    private static class ControlledListHolder extends BaseHolder {
    }

    private record SoundOption(String key, String label) {}
    private record EffectOption(String key, String label, Material icon) {}

    private static final List<Material> ICONS = List.of(
            Material.PAPER, Material.NETHER_STAR, Material.CLOCK, Material.COMPASS,
            Material.TNT, Material.LIGHTNING_ROD, Material.ENDER_EYE, Material.DRAGON_HEAD,
            Material.WITHER_SKELETON_SKULL, Material.BELL, Material.FIREWORK_ROCKET,
            Material.TOTEM_OF_UNDYING, Material.COMMAND_BLOCK, Material.BARRIER,
            Material.REDSTONE_TORCH, Material.BOOK, Material.DIAMOND_SWORD,
            Material.GOLDEN_APPLE, Material.BEACON, Material.END_CRYSTAL,
            Material.HEART_OF_THE_SEA, Material.SKELETON_SKULL, Material.ZOMBIE_HEAD,
            Material.CREEPER_HEAD, Material.ENDER_PEARL, Material.BLAZE_ROD);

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

    private final BadUtilsPlugin plugin;

    public GuiManager(BadUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    private boolean adminOnly(Player player) {
        if (plugin.isAdmin(player)) {
            return true;
        }
        TextUtil.actionBar(player, "<red>You need the badutils.admin permission for that.");
        return false;
    }

    private void noPerm(Player player, String what) {
        TextUtil.actionBar(player, "<red>You don't have permission for " + what + ".");
    }

    public void openItemsGui(Player player) {
        if (!adminOnly(player)) {
            return;
        }
        ItemsHolder holder = new ItemsHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<gold><bold>BAD Utils Items</bold></gold>"));
        holder.inventory = inv;
        fill(inv);

        inv.setItem(4, TextUtil.item(Material.BOOK, "<gold><bold>BAD Utils</bold></gold>", List.of(
                "<gray>Recording tools. Click an item",
                "<gray>below to get it.")));
        inv.setItem(10, withGetLore(plugin.items().chunkRemover()));
        inv.setItem(12, withGetLore(plugin.items().chunkRestorer()));
        inv.setItem(14, withGetLore(plugin.items().freezeClock()));
        inv.setItem(16, withGetLore(plugin.items().directorRemote()));

        inv.setItem(18, withGetLore(plugin.items().explosionRemote()));
        inv.setItem(20, withGetLore(plugin.items().mobController()));
        inv.setItem(22, TextUtil.item(Material.NETHER_STAR, "<gold>Director Presets</gold>",
                List.of("<gray>Open the preset GUI.")));
        inv.setItem(24, TextUtil.item(Material.ICE, "<aqua>Frozen List</aqua>",
                List.of("<gray>See and unfreeze frozen players/mobs.")));
        inv.setItem(26, TextUtil.item(Material.FIREWORK_STAR, "<light_purple>Effects Settings</light_purple>",
                List.of("<gray>Toggle every particle and sound.")));

        List<Preset> all = plugin.presets().all();
        for (int i = 0; i < Math.min(18, all.size()); i++) {
            inv.setItem(27 + i, withGetLore(plugin.items().presetItem(all.get(i))));
        }
        if (all.isEmpty()) {
            inv.setItem(35, TextUtil.item(Material.BARRIER, "<red>No presets yet", List.of(
                    "<gray>Create one in Director Presets.")));
        } else if (all.size() > 18) {
            inv.setItem(44, TextUtil.item(Material.PAPER, "<gray>+" + (all.size() - 18) + " more presets",
                    List.of("<gray>See them all in Director Presets.")));
        }

        inv.setItem(47, TextUtil.item(Material.REPEATER, "<white>Reload</white>",
                List.of("<gray>Reload config + presets.")));
        inv.setItem(51, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private ItemStack withGetLore(ItemStack stack) {
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            List<net.kyori.adventure.text.Component> lore = new ArrayList<>();
            if (meta.lore() != null) {
                lore.addAll(meta.lore());
            }
            lore.add(TextUtil.parse("").decoration(
                    net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            lore.add(TextUtil.parse("<green>Click to get this item").decoration(
                    net.kyori.adventure.text.format.TextDecoration.ITALIC, false));
            meta.lore(lore);
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public void openEffectsSettings(Player player) {
        if (!adminOnly(player)) {
            return;
        }
        EffectsSettingsHolder holder = new EffectsSettingsHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<light_purple><bold>Particles & Sounds</bold></light_purple>"));
        holder.inventory = inv;
        fill(inv);

        inv.setItem(11, toggle(Material.FIREWORK_STAR, "ALL Particles (master)",
                plugin.getConfig().getBoolean("effects.particles", true)));
        inv.setItem(15, toggle(Material.NOTE_BLOCK, "ALL Sounds (master)",
                plugin.getConfig().getBoolean("effects.sounds", true)));

        inv.setItem(19, toggle(Material.TNT, "Chunk Remover Particles",
                plugin.getConfig().getBoolean("chunk-remover.particles", true)));
        inv.setItem(21, toggle(Material.TNT, "Chunk Remover Sound",
                plugin.getConfig().getBoolean("chunk-remover.sound", true)));
        inv.setItem(23, toggle(Material.SNOWBALL, "Freeze Particles",
                plugin.getConfig().getBoolean("freeze-clock.particles", true)));
        inv.setItem(25, toggle(Material.ICE, "Freeze Sound",
                plugin.getConfig().getBoolean("freeze-clock.sound", true)));

        inv.setItem(28, toggle(Material.FIREWORK_ROCKET, "Preset Particles",
                plugin.getConfig().getBoolean("director.preset-particles", true)));
        inv.setItem(30, toggle(Material.JUKEBOX, "Preset Sounds",
                plugin.getConfig().getBoolean("director.preset-sounds", true)));
        inv.setItem(32, toggle(Material.LEVER, "GUI Click Sounds",
                plugin.getConfig().getBoolean("gui.click-sounds", true)));

        inv.setItem(37, toggle(Material.FIRE_CHARGE, "Explosion Particles",
                plugin.getConfig().getBoolean("explosion.particles", true)));
        inv.setItem(39, toggle(Material.TNT, "Explosion Sound",
                plugin.getConfig().getBoolean("explosion.sound", true)));
        inv.setItem(41, toggle(Material.HEART_OF_THE_SEA, "Mob Control Particles",
                plugin.getConfig().getBoolean("mob-controller.particles", true)));
        inv.setItem(43, toggle(Material.LEAD, "Mob Control Sound",
                plugin.getConfig().getBoolean("mob-controller.sound", true)));
        inv.setItem(34, toggle(Material.GLOWSTONE_DUST, "Controlled Mob Glow",
                plugin.mobControl().glowEnabled()));

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back", List.of()));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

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
        inv.setItem(49, TextUtil.item(Material.EMERALD, "<green><bold>Run Preset</bold></green>",
                List.of("<gray>Selected: <white>" + holder.selected.size() + "</white> player(s)",
                        "<gray>Preset: <white>" + TextUtil.plain(holder.preset.name))));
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

    private ItemStack field(Material material, String label, String value, String... help) {
        List<String> lore = new ArrayList<>();
        lore.add("<gray>Current: " + value);
        lore.add("");
        lore.addAll(List.of(help));
        return TextUtil.item(material, "<gold>" + label, lore);
    }

    private ItemStack textField(Material material, String label, String value, String... extra) {
        List<String> lore = new ArrayList<>();
        lore.add(value.isEmpty()
                ? "<gray>Current: <dark_gray>Not set"
                : "<gray>Current: <white>" + TextUtil.truncate(value, 36));
        lore.add("");
        lore.add("<green>Left-click: <gray>type in chat (MiniMessage)");
        lore.add("<red>Right-click: <gray>clear");
        lore.add("<gray>Placeholders: <white>%player%</white><gray>, <white>%executor%</white>");
        lore.addAll(List.of(extra));
        return TextUtil.item(material, "<gold>" + label, lore);
    }

    private ItemStack toggle(Material material, String label, boolean on) {
        return TextUtil.item(material, "<gold>" + label, List.of(
                on ? "<green>✔ ON" : "<red>✘ OFF",
                "",
                "<green>Left-click: <gray>toggle"));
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
                        List.of("<gray>Player", "", "<green>Left-click: <gray>unfreeze"));
                ItemMeta meta = stack.getItemMeta();
                if (meta instanceof SkullMeta skull) {
                    skull.setOwningPlayer(target);
                    stack.setItemMeta(meta);
                }
            } else {
                Material egg = Material.matchMaterial(entity.getType().name() + "_SPAWN_EGG");
                stack = TextUtil.item(egg == null ? Material.NAME_TAG : egg,
                        "<aqua>" + FreezeManager.displayName(entity),
                        List.of("<gray>Mob", "", "<green>Left-click: <gray>unfreeze"));
            }
            inv.setItem(i, stack);
        }
        if (frozen.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.ICE, "<aqua>Nobody is frozen", List.of(
                    "<gray>Right-click a player or mob with",
                    "<gray>the Freeze Clock to freeze them.")));
        }
        inv.setItem(47, TextUtil.item(Material.LAVA_BUCKET, "<red>Unfreeze All", List.of()));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    public void openChunkSettings(Player player) {
        if (!adminOnly(player)) {
            return;
        }
        ChunkSettingsHolder holder = new ChunkSettingsHolder();
        Inventory inv = Bukkit.createInventory(holder, 27,
                TextUtil.parse("<red><bold>Chunk Remover Settings</bold></red>"));
        holder.inventory = inv;
        fill(inv);

        inv.setItem(1, toggle(Material.BEDROCK, "Delete Bedrock",
                plugin.getConfig().getBoolean("chunk-remover.delete-bedrock", true)));
        inv.setItem(3, toggle(Material.ZOMBIE_HEAD, "Clear Entities In Chunk",
                plugin.getConfig().getBoolean("chunk-remover.clear-entities", true)));
        inv.setItem(5, toggle(Material.FIREWORK_ROCKET, "Particles",
                plugin.getConfig().getBoolean("chunk-remover.particles", true)));
        inv.setItem(7, toggle(Material.NOTE_BLOCK, "Sound",
                plugin.getConfig().getBoolean("chunk-remover.sound", true)));
        int columns = plugin.getConfig().getInt("chunk-remover.columns-per-tick", 0);
        inv.setItem(13, field(Material.CLOCK, "Deletion Speed",
                columns <= 0 ? "<white>Instant" : "<white>" + columns + " columns/tick",
                "<green>Left-click: <gray>cycle speed",
                "<gray>Slower = the chunk visibly",
                "<gray>sweeps away column by column."));
        inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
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
        } else if (holder instanceof FrozenHolder) {
            List<Entity> frozen = plugin.freeze().frozenEntities();
            if (!plugin.canUseItem(player, Items.FREEZE_CLOCK) && slot != 49) {
                noPerm(player, "the Freeze Clock");
            } else if (slot < 45 && slot < frozen.size()) {
                plugin.freeze().unfreeze(frozen.get(slot));
                later(() -> openFrozenList(player));
            } else if (slot == 47) {
                plugin.freeze().unfreezeAll();
                TextUtil.actionBar(player, "<aqua>Unfroze everyone.");
                later(() -> openFrozenList(player));
            } else if (slot == 49) {
                player.closeInventory();
            }
        } else if (holder instanceof ChunkSettingsHolder) {
            clickChunkSettings(player, slot);
        } else if (holder instanceof ItemsHolder) {
            clickItemsGui(player, slot);
        } else if (holder instanceof EffectsSettingsHolder) {
            clickEffectsSettings(player, slot);
        } else if (holder instanceof UndoHolder) {
            clickUndo(player, slot, event);
        } else if (holder instanceof ExplosionListHolder) {
            clickExplosionList(player, slot, event);
        } else if (holder instanceof ExplosionEditorHolder editor) {
            clickExplosionEditor(player, editor, slot, event);
        } else if (holder instanceof ExplosionConfirmHolder confirm) {
            if (slot == 11 && adminOnly(player)) {
                plugin.explosions().remove(confirm.presetId);
                plugin.explosions().save();
                TextUtil.actionBar(player, "<red>Explosion preset deleted.");
                later(() -> openExplosionList(player));
            } else if (slot == 15) {
                later(() -> openExplosionList(player));
            }
        } else if (holder instanceof MobControlHolder mobControl) {
            clickMobControl(player, mobControl, slot);
        } else if (holder instanceof ControlledListHolder) {
            clickControlledList(player, slot, event);
        }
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
            case 45 -> later(() -> openPresetList(player, 0));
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
                if (!plugin.canUsePreset(player, holder.preset)) {
                    noPerm(player, "this preset");
                } else if (targets.isEmpty()) {
                    TextUtil.actionBar(player, "<red>Select at least one player first.");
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

    // Item lore is typed as lines separated by |  (MiniMessage per line).
    private void loreInput(Player player, boolean clear,
                           java.util.function.Consumer<List<String>> setter,
                           Runnable refresh) {
        if (clear) {
            setter.accept(new ArrayList<>());
            refresh.run();
            return;
        }
        plugin.chatInput().request(player,
                "<gold>Type the item lore. Separate lines with <white>|</white><gold>, "
                        + "MiniMessage works. Type <white>none</white><gold> for the default line.</gold>",
                text -> {
                    if (text.equalsIgnoreCase("none")) {
                        setter.accept(new ArrayList<>());
                    } else if (!text.equalsIgnoreCase("cancel")) {
                        List<String> lines = new ArrayList<>();
                        for (String line : text.split("\\|")) {
                            lines.add(line.trim());
                        }
                        setter.accept(lines);
                    }
                    refresh.run();
                });
    }

    private void permissionInput(Player player, boolean clear,
                                 java.util.function.Consumer<String> setter,
                                 Runnable refresh) {
        if (clear) {
            setter.accept("");
            refresh.run();
            return;
        }
        plugin.chatInput().request(player,
                "<gold>Type the permission node for this preset, e.g. "
                        + "<white>badutils.preset.boss_fight</white><gold>. "
                        + "Type <white>none</white><gold> for the default node.</gold>",
                text -> {
                    if (text.equalsIgnoreCase("none")) {
                        setter.accept("");
                    } else if (!text.equalsIgnoreCase("cancel")) {
                        String node = text.trim().toLowerCase();
                        if (node.matches("[a-z0-9._*\\-]+")) {
                            setter.accept(node);
                        } else {
                            TextUtil.actionBar(player,
                                    "<red>Invalid permission node: " + node);
                        }
                    }
                    refresh.run();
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

    private void clickItemsGui(Player player, int slot) {
        switch (slot) {
            case 10 -> giveAndTell(player, plugin.items().chunkRemover(), "Chunk Remover");
            case 12 -> giveAndTell(player, plugin.items().chunkRestorer(), "Chunk Restorer");
            case 14 -> giveAndTell(player, plugin.items().freezeClock(), "Freeze Clock");
            case 16 -> giveAndTell(player, plugin.items().directorRemote(), "Director Remote");
            case 18 -> giveAndTell(player, plugin.items().explosionRemote(), "Explosion Remote");
            case 20 -> giveAndTell(player, plugin.items().mobController(), "Mob Controller");
            case 22 -> later(() -> openPresetList(player, 0));
            case 24 -> later(() -> openFrozenList(player));
            case 26 -> later(() -> openEffectsSettings(player));
            case 47 -> {
                plugin.reloadAll();
                TextUtil.actionBar(player, "<green>BAD Utils reloaded (config + presets).");
                later(() -> openItemsGui(player));
            }
            case 51 -> player.closeInventory();
            default -> {
                if (slot >= 27 && slot < 45) {
                    List<Preset> all = plugin.presets().all();
                    int index = slot - 27;
                    if (index < all.size()) {
                        giveAndTell(player, plugin.items().presetItem(all.get(index)),
                                TextUtil.plain(all.get(index).name));
                    }
                }
            }
        }
    }

    private void giveAndTell(Player player, ItemStack stack, String name) {
        give(player, stack);
        TextUtil.actionBar(player, "<gold>Given: <white>" + name);
    }

    private void clickEffectsSettings(Player player, int slot) {
        String path = switch (slot) {
            case 11 -> "effects.particles";
            case 15 -> "effects.sounds";
            case 19 -> "chunk-remover.particles";
            case 21 -> "chunk-remover.sound";
            case 23 -> "freeze-clock.particles";
            case 25 -> "freeze-clock.sound";
            case 28 -> "director.preset-particles";
            case 30 -> "director.preset-sounds";
            case 32 -> "gui.click-sounds";
            case 37 -> "explosion.particles";
            case 39 -> "explosion.sound";
            case 41 -> "mob-controller.particles";
            case 43 -> "mob-controller.sound";
            case 34 -> "mob-controller.glow-controlled";
            default -> null;
        };
        if (path != null) {
            boolean now = !plugin.getConfig().getBoolean(path, true);
            plugin.getConfig().set(path, now);
            plugin.saveConfig();
            if (path.equals("mob-controller.glow-controlled")) {
                plugin.mobControl().refreshGlow();
            }
            TextUtil.actionBar(player, "<light_purple>" + path + ": "
                    + (now ? "<green>ON" : "<red>OFF"));
            later(() -> openEffectsSettings(player));
        } else if (slot == 45) {
            later(() -> openItemsGui(player));
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

    private void clickChunkSettings(Player player, int slot) {
        switch (slot) {
            case 1 -> toggleConfig(player, "chunk-remover.delete-bedrock");
            case 3 -> toggleConfig(player, "chunk-remover.clear-entities");
            case 5 -> toggleConfig(player, "chunk-remover.particles");
            case 7 -> toggleConfig(player, "chunk-remover.sound");
            case 13 -> {
                int[] speeds = {0, 1, 2, 4, 8, 16};
                int current = plugin.getConfig().getInt("chunk-remover.columns-per-tick", 0);
                int index = 0;
                for (int i = 0; i < speeds.length; i++) {
                    if (speeds[i] == current) index = i;
                }
                plugin.getConfig().set("chunk-remover.columns-per-tick",
                        speeds[(index + 1) % speeds.length]);
                plugin.saveConfig();
                later(() -> openChunkSettings(player));
            }
            case 22 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void toggleConfig(Player player, String path) {
        plugin.getConfig().set(path, !plugin.getConfig().getBoolean(path, true));
        plugin.saveConfig();
        later(() -> openChunkSettings(player));
    }

    public void openUndoHistory(Player player) {
        UndoHolder holder = new UndoHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<green><bold>Chunk Undo History</bold></green>"));
        holder.inventory = inv;
        fill(inv);

        List<ChunkUndoManager.Entry> history = plugin.chunkUndo().history();
        java.text.SimpleDateFormat format = new java.text.SimpleDateFormat("MMM d, HH:mm");
        for (int i = 0; i < Math.min(45, history.size()); i++) {
            ChunkUndoManager.Entry e = history.get(i);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>World: <white>" + e.worldName);
            lore.add("<gray>Chunk: <white>" + e.chunkX + ", " + e.chunkZ
                    + "</white> <dark_gray>(blocks " + (e.chunkX << 4) + " to "
                    + ((e.chunkX << 4) + 15) + ", " + (e.chunkZ << 4) + " to "
                    + ((e.chunkZ << 4) + 15) + ")");
            lore.add("<gray>Deleted: <white>" + format.format(new java.util.Date(e.timeMillis))
                    + (e.deletedBy.isEmpty() ? "" : "</white> <gray>by <white>" + e.deletedBy));
            if (e.blockCount >= 0) {
                lore.add("<gray>Blocks removed: <white>" + e.blockCount);
            }
            lore.add("");
            lore.add("<green>Left-click: <gray>restore this chunk");
            lore.add("<red>Shift + right-click: <gray>delete snapshot");
            lore.add("<dark_gray>Restoring overwrites whatever is");
            lore.add("<dark_gray>in the chunk right now.");
            inv.setItem(i, TextUtil.item(Material.CLOCK,
                    "<green>Chunk " + e.chunkX + ", " + e.chunkZ
                            + (i == 0 ? " <gold>(latest)</gold>" : ""), lore));
        }
        if (history.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No snapshots yet", List.of(
                    "<gray>Delete a chunk with the Chunk",
                    "<gray>Remover and it will show up here.")));
        }
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickUndo(Player player, int slot, InventoryClickEvent event) {
        List<ChunkUndoManager.Entry> history = plugin.chunkUndo().history();
        if (slot < 45 && slot < history.size()) {
            ChunkUndoManager.Entry entry = history.get(slot);
            if (!plugin.canUseItem(player, Items.CHUNK_RESTORER)) {
                noPerm(player, "the Chunk Restorer");
                return;
            }
            if (event.isShiftClick() && event.isRightClick()) {
                if (!adminOnly(player)) {
                    return;
                }
                plugin.chunkUndo().deleteSnapshot(entry);
                TextUtil.actionBar(player, "<red>Snapshot deleted.");
                later(() -> openUndoHistory(player));
            } else if (event.isLeftClick()) {
                player.closeInventory();
                plugin.chunkUndo().restore(player, entry);
            }
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

    public void openExplosionList(Player player) {
        ExplosionListHolder holder = new ExplosionListHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<red><bold>Explosion Presets</bold></red>"));
        holder.inventory = inv;
        fill(inv);

        List<ExplosionPreset> all = plugin.explosions().all();
        for (int i = 0; i < Math.min(45, all.size()); i++) {
            ExplosionPreset p = all.get(i);
            Material icon = Material.matchMaterial(p.icon);
            if (icon == null) icon = Material.TNT;
            boolean armed = plugin.explosions().isArmed(player, p);
            List<String> lore = new ArrayList<>();
            lore.add("<gray>Radius: <white>" + p.radius
                    + "</white> <gray>Fuse: <white>" + p.fuseSeconds + "s");
            List<String> flags = new ArrayList<>();
            if (p.blockDamage) flags.add("Block damage");
            if (p.fire) flags.add("Fire");
            if (p.entityDamage) flags.add("Entity damage");
            if (p.knockback) flags.add("Knockback");
            if (p.particles) flags.add("Particles");
            if (p.sound) flags.add("Sound");
            lore.add("<gray>" + (flags.isEmpty() ? "No effects" : String.join(", ", flags)));
            if (armed) {
                lore.add("<green>✔ Armed - left-click the remote to fire");
            }
            lore.add("<dark_gray>Permission: " + p.permissionNode());
            if (!plugin.canUseExplosion(player, p)) {
                lore.add("<red>✘ No permission to use this preset");
            }
            lore.add("");
            lore.add("<green>Left-click: <gray>arm this preset");
            lore.add("<yellow>Shift + left-click: <gray>edit");
            lore.add("<yellow>Q: <gray>get this preset as an item");
            lore.add("<red>Shift + right-click: <gray>delete");
            ItemStack stack = TextUtil.item(icon,
                    p.name.isEmpty() ? "<red>Explosion</red>" : p.name, lore);
            if (armed) {
                ItemMeta meta = stack.getItemMeta();
                if (meta != null) {
                    glow(meta);
                    stack.setItemMeta(meta);
                }
            }
            inv.setItem(i, stack);
        }
        if (all.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.BARRIER, "<red>No explosion presets yet",
                    List.of("<gray>Click <green>Create Preset</green><gray> below.")));
        }
        inv.setItem(47, TextUtil.item(Material.ANVIL, "<green><bold>Create Preset</bold></green>",
                List.of("<gray>Make a new explosion preset.")));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickExplosionList(Player player, int slot, InventoryClickEvent event) {
        List<ExplosionPreset> all = plugin.explosions().all();
        if (slot < 45 && slot < all.size()) {
            ExplosionPreset preset = all.get(slot);
            boolean admin = plugin.isAdmin(player);
            if (event.getClick() == ClickType.DROP) {
                if (!admin) { noPerm(player, "getting preset items"); return; }
                giveAndTell(player, plugin.items().explosionPresetItem(preset),
                        TextUtil.plain(preset.name));
            } else if (event.isShiftClick() && event.isLeftClick()) {
                if (!admin) { noPerm(player, "editing presets"); return; }
                later(() -> openExplosionEditor(player, preset.copy(), false));
            } else if (event.isShiftClick() && event.isRightClick()) {
                if (!admin) { noPerm(player, "deleting presets"); return; }
                later(() -> openExplosionConfirmDelete(player, preset.id));
            } else if (event.isLeftClick()) {
                if (!plugin.canUseExplosion(player, preset)) {
                    noPerm(player, "this preset");
                    return;
                }
                plugin.explosions().arm(player, preset);
                player.closeInventory();
            }
        } else if (slot == 47) {
            if (!adminOnly(player)) {
                return;
            }
            plugin.chatInput().request(player,
                    "<gold>Type a name for the new explosion preset.</gold>",
                    text -> {
                        if (text.equalsIgnoreCase("cancel") || text.equalsIgnoreCase("none")
                                || text.isBlank()) {
                            openExplosionList(player);
                            return;
                        }
                        ExplosionPreset draft = new ExplosionPreset(
                                plugin.explosions().uniqueId(text));
                        draft.name = text;
                        openExplosionEditor(player, draft, true);
                    });
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

    private void openExplosionConfirmDelete(Player player, String presetId) {
        ExplosionConfirmHolder holder = new ExplosionConfirmHolder(presetId);
        Inventory inv = Bukkit.createInventory(holder, 27,
                TextUtil.parse("<red><bold>Delete Explosion Preset?</bold></red>"));
        holder.inventory = inv;
        fill(inv);
        ExplosionPreset preset = plugin.explosions().get(presetId);
        String name = preset == null ? presetId : TextUtil.plain(preset.name);
        inv.setItem(11, TextUtil.item(Material.RED_WOOL, "<red><bold>Yes, delete</bold></red>",
                List.of("<gray>Delete <white>" + name + "</white><gray> forever.")));
        inv.setItem(15, TextUtil.item(Material.GREEN_WOOL, "<green><bold>No, keep it</bold></green>",
                List.of()));
        player.openInventory(inv);
    }

    public void openExplosionEditor(Player player, ExplosionPreset draft, boolean isNew) {
        if (!adminOnly(player)) {
            return;
        }
        ExplosionEditorHolder holder = new ExplosionEditorHolder(draft, isNew);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<red><bold>Edit Explosion Preset</bold></red>"));
        holder.inventory = inv;
        fill(inv);
        ExplosionPreset p = draft;

        inv.setItem(0, field(Material.NAME_TAG, "Preset Name", p.name,
                "<green>Left-click: <gray>type a name in chat",
                "<gray>MiniMessage works."));
        Material icon = Material.matchMaterial(p.icon);
        inv.setItem(1, field(icon == null ? Material.TNT : icon, "Icon",
                "<white>" + pretty(p.icon),
                "<green>Left / right-click: <gray>cycle icons",
                "<yellow>Shift + left-click: <gray>type a material name"));
        inv.setItem(2, field(Material.TNT, "Radius / Power",
                "<white>" + p.radius,
                "<green>Left / right-click: <gray>+/- 0.5",
                "<yellow>Shift + click: <gray>+/- 5",
                "<gray>TNT is 4. Big radius = lag spike."));
        inv.setItem(3, field(Material.CLOCK, "Fuse Delay",
                "<white>" + p.fuseSeconds + "s",
                "<green>Left / right-click: <gray>+/- 1 second"));
        inv.setItem(4, toggle(Material.GRASS_BLOCK, "Block Damage", p.blockDamage));
        inv.setItem(5, toggle(Material.FLINT_AND_STEEL, "Set Fire", p.fire));
        inv.setItem(6, toggle(Material.IRON_SWORD, "Entity Damage", p.entityDamage));
        inv.setItem(7, toggle(Material.FEATHER, "Knockback", p.knockback));
        inv.setItem(8, toggle(Material.FIREWORK_STAR, "Particles", p.particles));
        inv.setItem(9, toggle(Material.NOTE_BLOCK, "Sound", p.sound));
        inv.setItem(10, field(Material.NAME_TAG, "Item Name",
                p.itemName.isBlank() ? "<dark_gray>Same as preset name" : p.itemName,
                "<green>Left-click: <gray>type in chat (MiniMessage)",
                "<red>Right-click: <gray>use preset name"));
        inv.setItem(11, field(Material.WRITABLE_BOOK, "Item Lore",
                p.itemLore.isEmpty() ? "<dark_gray>Default line"
                        : "<white>" + p.itemLore.size() + " line(s)",
                "<green>Left-click: <gray>type lore, lines split with |",
                "<red>Right-click: <gray>default lore"));
        inv.setItem(12, toggle(Material.GLOWSTONE_DUST, "Item Glow", p.itemGlow));
        inv.setItem(13, field(Material.PAINTING, "Item Model Data",
                "<white>" + p.itemModelData,
                "<green>Left / right-click: <gray>+/- 1 (resource packs)",
                "<yellow>Shift + click: <gray>+/- 100"));
        inv.setItem(14, field(Material.TRIPWIRE_HOOK, "Permission",
                "<white>" + p.permissionNode(),
                "<gray>Who may use this preset / its item.",
                "<gray>Op by default. Give this node to let",
                "<gray>someone use only this preset.",
                "<green>Left-click: <gray>custom node",
                "<red>Right-click: <gray>default node"));
        inv.setItem(20, TextUtil.item(Material.FIRE_CHARGE, "<red>Test Fire</red>",
                List.of("<gray>Close and explode where you aim",
                        "<gray>with these settings (unsaved ok).")));
        inv.setItem(22, TextUtil.item(Material.CHEST, "<gold>Get Preset Item</gold>",
                List.of("<gray>Saves and gives you an item for",
                        "<gray>this preset. Right-click it to fire.")));

        inv.setItem(45, TextUtil.item(Material.ARROW, "<white>Back",
                List.of("<gray>Discard unsaved changes.")));
        inv.setItem(49, TextUtil.item(Material.EMERALD_BLOCK, "<green><bold>Save Preset</bold></green>",
                List.of("<gray>Saves to explosion-presets.yml.")));
        if (!isNew) {
            inv.setItem(53, TextUtil.item(Material.TNT, "<red>Delete Preset", List.of()));
        }
        player.openInventory(inv);
    }

    private void clickExplosionEditor(Player player, ExplosionEditorHolder holder, int slot,
                                      InventoryClickEvent event) {
        ExplosionPreset p = holder.draft;
        boolean shift = event.isShiftClick();
        boolean right = event.isRightClick();
        Runnable refresh = () -> later(() -> openExplosionEditor(player, p, holder.isNew));

        switch (slot) {
            case 0 -> {
                if (right) {
                    p.name = "";
                    refresh.run();
                } else {
                    plugin.chatInput().request(player, "<gold>Type the preset name.</gold>",
                            text -> {
                                if (text.equalsIgnoreCase("none")) {
                                    p.name = "";
                                } else if (!text.equalsIgnoreCase("cancel")) {
                                    p.name = text;
                                }
                                openExplosionEditor(player, p, holder.isNew);
                            });
                }
            }
            case 1 -> {
                if (shift) {
                    plugin.chatInput().request(player,
                            "<gold>Type a material name for the icon, e.g. <white>TNT</white><gold>.</gold>",
                            text -> {
                                if (!text.equalsIgnoreCase("cancel")) {
                                    Material material = Material.matchMaterial(text.trim());
                                    if (material != null && material.isItem()) {
                                        p.icon = material.name();
                                    } else {
                                        TextUtil.actionBar(player, "<red>Unknown material: " + text);
                                    }
                                }
                                openExplosionEditor(player, p, holder.isNew);
                            });
                } else {
                    Material current = Material.matchMaterial(p.icon);
                    int index = current == null ? 0 : ICONS.indexOf(current);
                    index = Math.floorMod(index + (right ? -1 : 1), ICONS.size());
                    p.icon = ICONS.get(index).name();
                    refresh.run();
                }
            }
            case 2 -> {
                double delta = (shift ? 5.0 : 0.5) * (right ? -1 : 1);
                p.radius = Math.max(0.5, Math.min(30.0, p.radius + delta));
                refresh.run();
            }
            case 3 -> {
                p.fuseSeconds = Math.max(0, Math.min(30, p.fuseSeconds + (right ? -1 : 1)));
                refresh.run();
            }
            case 4 -> { p.blockDamage = !p.blockDamage; refresh.run(); }
            case 5 -> { p.fire = !p.fire; refresh.run(); }
            case 6 -> { p.entityDamage = !p.entityDamage; refresh.run(); }
            case 7 -> { p.knockback = !p.knockback; refresh.run(); }
            case 8 -> { p.particles = !p.particles; refresh.run(); }
            case 9 -> { p.sound = !p.sound; refresh.run(); }
            case 10 -> {
                if (right) {
                    p.itemName = "";
                    refresh.run();
                } else {
                    plugin.chatInput().request(player,
                            "<gold>Type the item name (MiniMessage).</gold>",
                            text -> {
                                if (text.equalsIgnoreCase("none")) {
                                    p.itemName = "";
                                } else if (!text.equalsIgnoreCase("cancel")) {
                                    p.itemName = text;
                                }
                                openExplosionEditor(player, p, holder.isNew);
                            });
                }
            }
            case 11 -> loreInput(player, right, lines -> p.itemLore = lines, refresh);
            case 12 -> { p.itemGlow = !p.itemGlow; refresh.run(); }
            case 13 -> {
                int delta = (shift ? 100 : 1) * (right ? -1 : 1);
                p.itemModelData = Math.max(0, p.itemModelData + delta);
                refresh.run();
            }
            case 14 -> permissionInput(player, right,
                    value -> p.permission = value, refresh);
            case 20 -> {
                player.closeInventory();
                plugin.explosions().fire(player, p);
            }
            case 22 -> {
                if (saveExplosionDraft(player, holder)) {
                    giveAndTell(player, plugin.items().explosionPresetItem(p),
                            TextUtil.plain(p.name));
                    refresh.run();
                }
            }
            case 45 -> later(() -> openExplosionList(player));
            case 49 -> {
                if (saveExplosionDraft(player, holder)) {
                    TextUtil.actionBar(player, "<green>Explosion preset saved: <white>"
                            + TextUtil.plain(p.name));
                    later(() -> openExplosionList(player));
                }
            }
            case 53 -> {
                if (!holder.isNew) {
                    later(() -> openExplosionConfirmDelete(player, p.id));
                }
            }
            default -> {
            }
        }
    }

    private boolean saveExplosionDraft(Player player, ExplosionEditorHolder holder) {
        ExplosionPreset p = holder.draft;
        if (TextUtil.plain(p.name).isEmpty()) {
            TextUtil.actionBar(player, "<red>Give the preset a name first.");
            return false;
        }
        if (holder.isNew && plugin.explosions().get(p.id) != null) {
            p.id = plugin.explosions().uniqueId(p.name);
        }
        plugin.explosions().put(p.copy());
        plugin.explosions().save();
        return true;
    }

    public void openMobControl(Player player, java.util.UUID focusMobId) {
        MobControlHolder holder = new MobControlHolder(focusMobId);
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<yellow><bold>Mob Controller</bold></yellow>"));
        holder.inventory = inv;
        fill(inv);

        List<org.bukkit.entity.Mob> controlled = plugin.mobControl().controlledBy(player);
        org.bukkit.entity.Entity focus = focusMobId == null ? null : Bukkit.getEntity(focusMobId);
        String focusName = focus == null ? "No mob selected"
                : FreezeManager.displayName(focus);
        Material egg = focus == null ? Material.LEAD
                : Material.matchMaterial(focus.getType().name() + "_SPAWN_EGG");
        inv.setItem(4, TextUtil.item(egg == null ? Material.NAME_TAG : egg,
                "<yellow>" + focusName, List.of(
                        "<gray>Controlling <white>" + controlled.size() + "</white> mob(s).",
                        "<gray>Buttons below apply to <white>all</white><gray> of them.",
                        "",
                        "<gray>Left-click a block with the controller:",
                        "<gray>mobs move there. Left-click a mob/player:",
                        "<gray>mobs attack it.")));

        inv.setItem(10, TextUtil.item(Material.LEAD, "<green>Follow Me</green>", List.of()));
        inv.setItem(12, TextUtil.item(Material.BARRIER, "<gold>Stay Here</gold>", List.of()));
        inv.setItem(14, TextUtil.item(Material.COMPASS, "<white>Wander Freely</white>", List.of()));
        inv.setItem(16, TextUtil.item(Material.IRON_SWORD, "<red>Attack Target...</red>",
                List.of("<gray>Then right-click the mob/player",
                        "<gray>you want them to attack.")));
        inv.setItem(19, TextUtil.item(Material.OAK_SIGN, "<aqua>Move To Point...</aqua>",
                List.of("<gray>Then right-click the block",
                        "<gray>you want them to move to.")));
        inv.setItem(21, TextUtil.item(Material.ENDER_PEARL, "<light_purple>Come To Me</light_purple>",
                List.of("<gray>Teleport them to you.")));
        inv.setItem(23, TextUtil.item(Material.SADDLE, "<yellow>Ride</yellow>",
                List.of("<gray>Ride the selected mob.")));
        inv.setItem(25, TextUtil.item(Material.GOLDEN_APPLE, "<green>Heal</green>", List.of()));
        inv.setItem(28, TextUtil.item(Material.ICE, "<aqua>Freeze / Unfreeze</aqua>", List.of()));
        inv.setItem(30, TextUtil.item(Material.WITHER_SKELETON_SKULL, "<red>Kill</red>", List.of()));
        inv.setItem(32, TextUtil.item(Material.NAME_TAG, "<white>Controlled List</white>",
                List.of("<gray>See every mob you control.")));
        inv.setItem(34, TextUtil.item(Material.SHEARS, "<gray>Release All</gray>",
                List.of("<gray>Stop controlling them.")));
        inv.setItem(37, toggle(Material.GLOWSTONE_DUST, "Controlled Mob Glow",
                plugin.mobControl().glowEnabled()));
        inv.setItem(39, field(Material.GLOW_INK_SAC, "Glow Colour",
                "<white>" + pretty(plugin.mobControl().glowColor()),
                "<green>Left / right-click: <gray>cycle colour",
                "<gray>Outline colour of controlled mobs."));

        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickMobControl(Player player, MobControlHolder holder, int slot) {
        if (!plugin.canUseItem(player, Items.MOB_CONTROLLER)) {
            noPerm(player, "the Mob Controller");
            return;
        }
        switch (slot) {
            case 10 -> { plugin.mobControl().orderFollow(player); refreshMobControl(player, holder); }
            case 12 -> { plugin.mobControl().orderStay(player); refreshMobControl(player, holder); }
            case 14 -> { plugin.mobControl().orderWander(player); refreshMobControl(player, holder); }
            case 16 -> {
                plugin.mobControl().setPending(player, MobControlManager.PendingOrder.ATTACK);
                player.closeInventory();
                TextUtil.actionBar(player, "<red>Right-click the mob/player to attack.");
            }
            case 19 -> {
                plugin.mobControl().setPending(player, MobControlManager.PendingOrder.MOVE);
                player.closeInventory();
                TextUtil.actionBar(player, "<aqua>Right-click the block to move to.");
            }
            case 21 -> { plugin.mobControl().comeToMe(player); refreshMobControl(player, holder); }
            case 23 -> {
                org.bukkit.entity.Entity focus = holder.focusMobId == null
                        ? null : Bukkit.getEntity(holder.focusMobId);
                if (focus != null && focus.isValid()) {
                    focus.addPassenger(player);
                    player.closeInventory();
                } else {
                    TextUtil.actionBar(player, "<red>That mob is gone.");
                }
            }
            case 25 -> { plugin.mobControl().healAll(player); refreshMobControl(player, holder); }
            case 28 -> { plugin.mobControl().toggleFreezeAll(player); refreshMobControl(player, holder); }
            case 30 -> { plugin.mobControl().killAll(player); refreshMobControl(player, holder); }
            case 32 -> later(() -> openControlledList(player));
            case 34 -> { plugin.mobControl().releaseAll(player); refreshMobControl(player, holder); }
            case 37 -> {
                if (!adminOnly(player)) {
                    return;
                }
                plugin.getConfig().set("mob-controller.glow-controlled",
                        !plugin.mobControl().glowEnabled());
                plugin.saveConfig();
                plugin.mobControl().refreshGlow();
                refreshMobControl(player, holder);
            }
            case 39 -> {
                if (!adminOnly(player)) {
                    return;
                }
                String[] colours = {"WHITE", "YELLOW", "GOLD", "RED", "DARK_RED",
                        "GREEN", "DARK_GREEN", "AQUA", "DARK_AQUA", "BLUE",
                        "DARK_BLUE", "LIGHT_PURPLE", "DARK_PURPLE", "GRAY",
                        "DARK_GRAY", "BLACK"};
                int index = 0;
                for (int i = 0; i < colours.length; i++) {
                    if (colours[i].equals(plugin.mobControl().glowColor())) index = i;
                }
                plugin.getConfig().set("mob-controller.glow-color",
                        colours[Math.floorMod(index + 1, colours.length)]);
                plugin.saveConfig();
                plugin.mobControl().refreshGlow();
                refreshMobControl(player, holder);
            }
            case 49 -> player.closeInventory();
            default -> {
            }
        }
    }

    private void refreshMobControl(Player player, MobControlHolder holder) {
        later(() -> openMobControl(player, holder.focusMobId));
    }

    public void openControlledList(Player player) {
        ControlledListHolder holder = new ControlledListHolder();
        Inventory inv = Bukkit.createInventory(holder, 54,
                TextUtil.parse("<yellow><bold>Controlled Mobs</bold></yellow>"));
        holder.inventory = inv;
        fill(inv);

        List<org.bukkit.entity.Mob> controlled = plugin.mobControl().controlledBy(player);
        for (int i = 0; i < Math.min(45, controlled.size()); i++) {
            org.bukkit.entity.Mob mob = controlled.get(i);
            Material egg = Material.matchMaterial(mob.getType().name() + "_SPAWN_EGG");
            inv.setItem(i, TextUtil.item(egg == null ? Material.NAME_TAG : egg,
                    "<yellow>" + FreezeManager.displayName(mob), List.of(
                            "<gray>Health: <white>" + String.format("%.0f", mob.getHealth()),
                            "",
                            "<green>Left-click: <gray>control GUI",
                            "<red>Shift + right-click: <gray>release")));
        }
        if (controlled.isEmpty()) {
            inv.setItem(22, TextUtil.item(Material.LEAD, "<yellow>No mobs controlled", List.of(
                    "<gray>Right-click a mob with the",
                    "<gray>Mob Controller to control it.")));
        }
        inv.setItem(47, TextUtil.item(Material.SHEARS, "<gray>Release All</gray>", List.of()));
        inv.setItem(49, TextUtil.item(Material.BARRIER, "<red>Close", List.of()));
        player.openInventory(inv);
    }

    private void clickControlledList(Player player, int slot, InventoryClickEvent event) {
        if (!plugin.canUseItem(player, Items.MOB_CONTROLLER)) {
            noPerm(player, "the Mob Controller");
            return;
        }
        List<org.bukkit.entity.Mob> controlled = plugin.mobControl().controlledBy(player);
        if (slot < 45 && slot < controlled.size()) {
            org.bukkit.entity.Mob mob = controlled.get(slot);
            if (event.isShiftClick() && event.isRightClick()) {
                plugin.mobControl().release(player, mob);
                TextUtil.actionBar(player, "<yellow>Released <white>"
                        + FreezeManager.displayName(mob) + "</white>.");
                later(() -> openControlledList(player));
            } else if (event.isLeftClick()) {
                later(() -> openMobControl(player, mob.getUniqueId()));
            }
        } else if (slot == 47) {
            plugin.mobControl().releaseAll(player);
            later(() -> openControlledList(player));
        } else if (slot == 49) {
            player.closeInventory();
        }
    }

    private void fill(Inventory inv) {
        ItemStack filler = TextUtil.item(Material.GRAY_STAINED_GLASS_PANE, " ", List.of());
        for (int i = 0; i < inv.getSize(); i++) {
            inv.setItem(i, filler);
        }
    }

    private void glow(ItemMeta meta) {
        Enchantment enchant = Registry.ENCHANTMENT.get(NamespacedKey.minecraft("unbreaking"));
        if (enchant != null) {
            meta.addEnchant(enchant, 1, true);
            meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
        }
    }

    private void give(Player player, ItemStack stack) {
        player.getInventory().addItem(stack).values()
                .forEach(leftover -> player.getWorld().dropItemNaturally(player.getLocation(), leftover));
    }

    private void clickSound(Player player) {
        if (plugin.guiSounds()) {
            player.playSound(player.getLocation(), "ui.button.click", 0.4f, 1.0f);
        }
    }

    private void later(Runnable runnable) {
        Bukkit.getScheduler().runTask(plugin, runnable);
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

    private String cycle(List<String> options, String current, boolean backwards) {
        int index = Math.max(0, options.indexOf(current));
        return options.get(Math.floorMod(index + (backwards ? -1 : 1), options.size()));
    }

    private float clamp(float value, float min, float max) {
        return Math.max(min, Math.min(max, value));
    }

    static String pretty(String raw) {
        if (raw == null || raw.isEmpty()) {
            return "";
        }
        String[] parts = raw.toLowerCase().replace('-', '_').split("_");
        StringBuilder out = new StringBuilder();
        for (String part : parts) {
            if (part.isEmpty()) continue;
            if (!out.isEmpty()) out.append(' ');
            out.append(Character.toUpperCase(part.charAt(0))).append(part.substring(1));
        }
        return out.toString();
    }

    static String roman(int number) {
        return switch (number) {
            case 1 -> "I";
            case 2 -> "II";
            case 3 -> "III";
            case 4 -> "IV";
            case 5 -> "V";
            default -> String.valueOf(number);
        };
    }
}
