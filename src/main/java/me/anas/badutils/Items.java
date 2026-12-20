package me.anas.badutils;

import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Registry;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.enchantments.Enchantment;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

// Item looks come from config.yml (items.<type>): material, name, lore,
// model data, glow. Default lore is flavor only so items look like real
// artifacts on camera. The hidden persistent-data marker is what makes
// an item work - renamed vanilla items do nothing.
public class Items {

    public static final String CHUNK_REMOVER = "chunk_remover";
    public static final String FREEZE_CLOCK = "freeze_clock";
    public static final String DIRECTOR_REMOTE = "director_remote";
    public static final String PRESET = "preset";
    public static final String CHUNK_RESTORER = "chunk_restorer";
    public static final String EXPLOSION_REMOTE = "explosion_remote";
    public static final String EXPLOSION_PRESET = "explosion_preset";
    public static final String MOB_CONTROLLER = "mob_controller";
    public static final String EXPLOSION_RESTORER = "explosion_restorer";
    public static final String SCENE = "scene";

    private final BadUtilsPlugin plugin;
    private final NamespacedKey itemKey;
    private final NamespacedKey presetKey;

    public Items(BadUtilsPlugin plugin) {
        this.plugin = plugin;
        this.itemKey = new NamespacedKey(plugin, "item");
        this.presetKey = new NamespacedKey(plugin, "preset_id");
    }

    public ItemStack chunkRemover() {
        return build(CHUNK_REMOVER, Material.CLOCK,
                "<red><bold>Chunk Remover</bold></red>",
                List.of("<gray>Erases the land beneath your gaze,",
                        "<gray>down to the last stone.",
                        "",
                        "<dark_gray><italic>\"The ground remembers being whole.\"</italic>"),
                2001);
    }

    public ItemStack chunkRestorer() {
        return build(CHUNK_RESTORER, Material.CLOCK,
                "<green><bold>Chunk Restorer</bold></green>",
                List.of("<gray>Calls back what was erased,",
                        "<gray>exactly as it stood.",
                        "",
                        "<dark_gray><italic>\"Nothing is ever truly gone.\"</italic>"),
                2004);
    }

    public ItemStack freezeClock() {
        return build(FREEZE_CLOCK, Material.CLOCK,
                "<aqua><bold>Freeze Clock</bold></aqua>",
                List.of("<gray>Stops a single moment,",
                        "<gray>and whoever is standing in it.",
                        "",
                        "<dark_gray><italic>\"Time waits for no one. Except you.\"</italic>"),
                2002);
    }

    public ItemStack directorRemote() {
        return build(DIRECTOR_REMOTE, Material.NETHER_STAR,
                "<gold><bold>Director Remote</bold></gold>",
                List.of("<gray>Every scene, held in one hand.",
                        "",
                        "<dark_gray><italic>\"Places, everyone.\"</italic>"),
                2003);
    }

    public ItemStack explosionRemote() {
        return build(EXPLOSION_REMOTE, Material.TNT,
                "<red><bold>Explosion Remote</bold></red>",
                List.of("<gray>Thunder, on command.",
                        "",
                        "<dark_gray><italic>\"Handle with intent.\"</italic>"),
                2005);
    }

    public ItemStack mobController() {
        return build(MOB_CONTROLLER, Material.LEAD,
                "<yellow><bold>Mob Controller</bold></yellow>",
                List.of("<gray>Beasts follow where this leads.",
                        "",
                        "<dark_gray><italic>\"They were never wild. Just waiting.\"</italic>"),
                2006);
    }

    public ItemStack explosionRestorer() {
        return build(EXPLOSION_RESTORER, Material.CLOCK,
                "<gold><bold>Explosion Restorer</bold></gold>",
                List.of("<gray>Unmakes the last thunder,",
                        "<gray>stone by stone.",
                        "",
                        "<dark_gray><italic>\"The scene, as it was.\"</italic>"),
                2007);
    }

    public ItemStack sceneItem(Scene scene) {
        Material material = Material.matchMaterial(scene.icon);
        String name = !scene.itemName.isBlank() ? scene.itemName
                : !scene.name.isBlank() ? scene.name : "<gold>Scene</gold>";
        List<String> lore = scene.itemLore.isEmpty()
                ? List.of("<gray>And... action.")
                : scene.itemLore;
        ItemStack stack = TextUtil.item(
                material == null ? Material.NETHER_STAR : material, name, lore);
        return finish(stack, SCENE, scene.id, scene.itemModelData,
                scene.itemGlow, false);
    }

    public ItemStack presetItem(Preset preset) {
        Material material = Material.matchMaterial(preset.icon);
        String name = !preset.itemName.isBlank() ? preset.itemName
                : !preset.name.isBlank() ? preset.name : "<gold>Preset</gold>";
        List<String> lore = preset.itemLore.isEmpty()
                ? List.of("<gray>Speak, and the scene obeys.")
                : preset.itemLore;
        ItemStack stack = TextUtil.item(
                material == null ? Material.PAPER : material, name, lore);
        return finish(stack, PRESET, preset.id, preset.itemModelData,
                preset.itemGlow, false);
    }

    public ItemStack explosionPresetItem(ExplosionPreset preset) {
        Material material = Material.matchMaterial(preset.icon);
        String name = !preset.itemName.isBlank() ? preset.itemName
                : !preset.name.isBlank() ? preset.name : "<red>Explosion</red>";
        List<String> lore = preset.itemLore.isEmpty()
                ? List.of("<gray>Thunder, on command.")
                : preset.itemLore;
        ItemStack stack = TextUtil.item(
                material == null ? Material.TNT : material, name, lore);
        return finish(stack, EXPLOSION_PRESET, preset.id, preset.itemModelData,
                preset.itemGlow, false);
    }

    // Config overrides win over the defaults passed in. An empty lore
    // list in config means no lore at all.
    private ItemStack build(String type, Material defMaterial, String defName,
                            List<String> defLore, int defModelData) {
        ConfigurationSection cfg = plugin.getConfig()
                .getConfigurationSection("items." + type);
        Material material = defMaterial;
        String name = defName;
        List<String> lore = defLore;
        int modelData = defModelData;
        boolean glow = false;
        boolean unbreakable = false;
        if (cfg != null) {
            Material configured = Material.matchMaterial(
                    cfg.getString("material", ""));
            if (configured != null && configured.isItem()) {
                material = configured;
            }
            if (!cfg.getString("name", "").isBlank()) {
                name = cfg.getString("name");
            }
            if (cfg.isList("lore")) {
                lore = cfg.getStringList("lore");
            }
            modelData = cfg.getInt("custom-model-data", defModelData);
            glow = cfg.getBoolean("glow", false);
            unbreakable = cfg.getBoolean("unbreakable", false);
        }
        return finish(TextUtil.item(material, name, lore), type, null,
                modelData, glow, unbreakable);
    }

    private ItemStack finish(ItemStack stack, String type, String presetId,
                             int modelData, boolean glow, boolean unbreakable) {
        ItemMeta meta = stack.getItemMeta();
        if (meta == null) {
            return stack;
        }
        meta.getPersistentDataContainer().set(itemKey, PersistentDataType.STRING, type);
        if (presetId != null) {
            meta.getPersistentDataContainer().set(presetKey, PersistentDataType.STRING, presetId);
        }
        if (modelData > 0) {
            meta.setCustomModelData(modelData);
        }
        if (glow) {
            Enchantment enchant = Registry.ENCHANTMENT.get(
                    NamespacedKey.minecraft("unbreaking"));
            if (enchant != null) {
                meta.addEnchant(enchant, 1, true);
                meta.addItemFlags(ItemFlag.HIDE_ENCHANTS);
            }
        }
        if (unbreakable) {
            meta.setUnbreakable(true);
            meta.addItemFlags(ItemFlag.HIDE_UNBREAKABLE);
        }
        meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES);
        stack.setItemMeta(meta);
        return stack;
    }

    public String typeOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer()
                .get(itemKey, PersistentDataType.STRING);
    }

    public String presetIdOf(ItemStack stack) {
        if (stack == null || !stack.hasItemMeta()) {
            return null;
        }
        return stack.getItemMeta().getPersistentDataContainer()
                .get(presetKey, PersistentDataType.STRING);
    }
}
