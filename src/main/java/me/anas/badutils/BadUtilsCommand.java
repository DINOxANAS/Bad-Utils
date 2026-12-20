package me.anas.badutils;

import org.bukkit.Bukkit;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;

import java.util.ArrayList;
import java.util.List;

public class BadUtilsCommand implements CommandExecutor, TabCompleter {

    private final BadUtilsPlugin plugin;

    public BadUtilsCommand(BadUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (args.length > 0 && args[0].equalsIgnoreCase("help")) {
            help(sender);
            return true;
        }
        // Admin does everything; specific subcommands can also be
        // granted alone via badutils.command.<subcommand> (op default).
        String sub = args.length == 0 ? "" : args[0].toLowerCase();
        boolean nodeAllowed = switch (sub) {
            case "give", "reload", "toggle", "undo", "undo-explosion", "list", "frozen" ->
                    sender.hasPermission("badutils.command." + sub);
            default -> false;
        };
        if (!sender.hasPermission("badutils.admin") && !nodeAllowed) {
            TextUtil.msg(sender, "<red>You need the badutils.admin permission (op by default)"
                    + (sub.isEmpty() ? "." : ", or badutils.command." + sub + "."));
            return true;
        }
        if (args.length == 0) {
            // /badutils, /badutil and /bu open the items GUI.
            if (sender instanceof Player player) {
                plugin.gui().openItemsGui(player);
            } else {
                help(sender);
            }
            return true;
        }
        switch (args[0].toLowerCase()) {
            case "give" -> give(sender, args);
            case "items", "gui", "menu" -> {
                if (sender instanceof Player player) {
                    plugin.gui().openItemsGui(player);
                } else {
                    TextUtil.msg(sender, "<red>Only players can open the items GUI.");
                }
            }
            case "settings" -> {
                if (sender instanceof Player player) {
                    plugin.gui().openEffectsSettings(player);
                } else {
                    TextUtil.msg(sender, "<red>Only players can open the settings GUI. "
                            + "Use /badutils toggle from console.");
                }
            }
            case "toggle" -> toggle(sender, args);
            case "undo" -> {
                if (sender instanceof Player player) {
                    if (args.length > 1 && args[1].equalsIgnoreCase("list")) {
                        plugin.gui().openUndoHistory(player);
                    } else {
                        plugin.chunkUndo().restoreLatest(player);
                    }
                } else {
                    TextUtil.msg(sender, "<red>Only players can undo chunks.");
                }
            }
            case "undo-explosion" -> {
                if (sender instanceof Player player) {
                    if (args.length > 1 && args[1].equalsIgnoreCase("list")) {
                        plugin.gui().openExplosionUndoHistory(player);
                    } else {
                        plugin.explosionUndo().restoreLatest(player);
                    }
                } else {
                    TextUtil.msg(sender, "<red>Only players can undo explosions.");
                }
            }
            case "scenes" -> {
                if (sender instanceof Player player) {
                    plugin.gui().openSceneList(player);
                } else {
                    TextUtil.msg(sender, "<red>Only players can open the scene GUI.");
                }
            }
            case "presets" -> {
                if (sender instanceof Player player) {
                    plugin.gui().openPresetList(player, 0);
                } else {
                    TextUtil.msg(sender, "<red>Only players can open the preset GUI.");
                }
            }
            case "list" -> {
                if (args.length > 1 && args[1].equalsIgnoreCase("scenes")) {
                    List<Scene> scenes = plugin.scenes().all();
                    if (scenes.isEmpty()) {
                        TextUtil.msg(sender, "<gray>No scenes yet.");
                    } else {
                        TextUtil.msg(sender, "<gold>Scenes (" + scenes.size() + "):");
                        for (Scene scene : scenes) {
                            TextUtil.msg(sender, "<gray>- <white>" + scene.id
                                    + "</white> <dark_gray>(" + TextUtil.plain(scene.name)
                                    + ", " + scene.steps.size() + " step(s))");
                        }
                    }
                    return true;
                }
                List<Preset> all = plugin.presets().all();
                if (all.isEmpty()) {
                    TextUtil.msg(sender, "<gray>No presets yet.");
                } else {
                    TextUtil.msg(sender, "<gold>Director presets (" + all.size() + "):");
                    for (Preset preset : all) {
                        TextUtil.msg(sender, "<gray>- <white>" + preset.id
                                + "</white> <dark_gray>(" + TextUtil.plain(preset.name) + ")");
                    }
                }
            }
            case "reload" -> {
                plugin.reloadAll();
                TextUtil.msg(sender, "<green>BAD Utils reloaded (config + presets).");
            }
            case "unfreezeall" -> {
                plugin.freeze().unfreezeAll();
                TextUtil.msg(sender, "<aqua>Unfroze everyone.");
            }
            case "frozen" -> {
                List<Entity> frozen = plugin.freeze().frozenEntities();
                if (frozen.isEmpty()) {
                    TextUtil.msg(sender, "<gray>Nobody is frozen.");
                } else {
                    TextUtil.msg(sender, "<aqua>Frozen (" + frozen.size() + "):");
                    for (Entity entity : frozen) {
                        TextUtil.msg(sender, "<gray>- <white>" + FreezeManager.displayName(entity));
                    }
                }
            }
            default -> help(sender);
        }
        return true;
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 3) {
            TextUtil.msg(sender, "<red>Usage: /badutils give [player] "
                    + "[chunk_remover|chunk_restorer|freeze_clock|director_remote|"
                    + "explosion_remote|explosion_restorer|mob_controller|preset|scene] [id]");
            return;
        }
        Player target = Bukkit.getPlayerExact(args[1]);
        if (target == null) {
            TextUtil.msg(sender, "<red>Player not found: " + args[1]);
            return;
        }
        ItemStack stack = switch (args[2].toLowerCase()) {
            case Items.CHUNK_REMOVER -> plugin.items().chunkRemover();
            case Items.CHUNK_RESTORER -> plugin.items().chunkRestorer();
            case Items.FREEZE_CLOCK -> plugin.items().freezeClock();
            case Items.DIRECTOR_REMOTE -> plugin.items().directorRemote();
            case Items.EXPLOSION_REMOTE -> plugin.items().explosionRemote();
            case Items.MOB_CONTROLLER -> plugin.items().mobController();
            case Items.EXPLOSION_RESTORER -> plugin.items().explosionRestorer();
            case Items.SCENE -> {
                if (args.length < 4) {
                    TextUtil.msg(sender, "<red>Usage: /badutils give [player] scene <scene-id>");
                    yield null;
                }
                Scene scene = plugin.scenes().get(args[3]);
                if (scene == null) {
                    TextUtil.msg(sender, "<red>No scene with id: " + args[3]
                            + " <gray>(see /badutils list scenes)");
                    yield null;
                }
                yield plugin.items().sceneItem(scene);
            }
            case Items.PRESET -> {
                if (args.length < 4) {
                    TextUtil.msg(sender, "<red>Usage: /badutils give [player] preset <preset-id>");
                    yield null;
                }
                Preset preset = plugin.presets().get(args[3]);
                if (preset == null) {
                    TextUtil.msg(sender, "<red>No preset with id: " + args[3]
                            + " <gray>(see /badutils list)");
                    yield null;
                }
                yield plugin.items().presetItem(preset);
            }
            default -> {
                TextUtil.msg(sender, "<red>Unknown item: " + args[2]);
                yield null;
            }
        };
        if (stack == null) {
            return;
        }
        target.getInventory().addItem(stack).values()
                .forEach(leftover -> target.getWorld()
                        .dropItemNaturally(target.getLocation(), leftover));
        TextUtil.msg(sender, "<green>Gave <white>" + args[2] + "</white> to <white>"
                + target.getName() + "</white>.");
    }

    private static final java.util.Map<String, String> TOGGLES = java.util.Map.ofEntries(
            java.util.Map.entry("particles", "effects.particles"),
            java.util.Map.entry("sounds", "effects.sounds"),
            java.util.Map.entry("chunk-particles", "chunk-remover.particles"),
            java.util.Map.entry("chunk-sound", "chunk-remover.sound"),
            java.util.Map.entry("freeze-particles", "freeze-clock.particles"),
            java.util.Map.entry("freeze-sound", "freeze-clock.sound"),
            java.util.Map.entry("preset-particles", "director.preset-particles"),
            java.util.Map.entry("preset-sounds", "director.preset-sounds"),
            java.util.Map.entry("gui-sounds", "gui.click-sounds"),
            java.util.Map.entry("explosion-particles", "explosion.particles"),
            java.util.Map.entry("explosion-sound", "explosion.sound"),
            java.util.Map.entry("mob-particles", "mob-controller.particles"),
            java.util.Map.entry("mob-sound", "mob-controller.sound"),
            java.util.Map.entry("mob-glow", "mob-controller.glow-controlled"));

    private void toggle(CommandSender sender, String[] args) {
        if (args.length < 2 || !TOGGLES.containsKey(args[1].toLowerCase())) {
            TextUtil.msg(sender, "<red>Usage: /badutils toggle <"
                    + String.join("|", TOGGLES.keySet()) + "> [on|off]");
            return;
        }
        String name = args[1].toLowerCase();
        String path = TOGGLES.get(name);
        boolean now;
        if (args.length >= 3) {
            now = args[2].equalsIgnoreCase("on") || args[2].equalsIgnoreCase("true");
        } else {
            now = !plugin.getConfig().getBoolean(path, true);
        }
        plugin.getConfig().set(path, now);
        plugin.saveConfig();
        if (name.equals("mob-glow")) {
            plugin.mobControl().refreshGlow();
        }
        TextUtil.msg(sender, "<light_purple>" + name + ": " + (now ? "<green>ON" : "<red>OFF"));
    }

    private void help(CommandSender sender) {
        TextUtil.msg(sender, "<gold><bold>BAD Utils</bold></gold> <gray>- recording tools");
        TextUtil.msg(sender, "<white>/bu</white> <gray>- open the items GUI (also /badutil, /badutils)");
        TextUtil.msg(sender, "<white>/bu settings</white> <gray>- particle/sound toggles GUI");
        TextUtil.msg(sender, "<white>/bu toggle [name] [on|off]</white> "
                + "<gray>- toggle particles/sounds by command");
        TextUtil.msg(sender, "<white>/badutils give [player] chunk_remover</white> "
                + "<gray>- right-click a block, delete its chunk");
        TextUtil.msg(sender, "<white>/badutils give [player] freeze_clock</white> "
                + "<gray>- right-click a player/mob to freeze them");
        TextUtil.msg(sender, "<white>/badutils give [player] chunk_restorer</white> "
                + "<gray>- right-click to undo the last deleted chunk");
        TextUtil.msg(sender, "<white>/badutils give [player] director_remote</white> "
                + "<gray>- right-click for the preset GUI");
        TextUtil.msg(sender, "<white>/badutils give [player] explosion_remote</white> "
                + "<gray>- left-click explode where you aim, right-click presets");
        TextUtil.msg(sender, "<white>/badutils give [player] mob_controller</white> "
                + "<gray>- right-click mobs to control them");
        TextUtil.msg(sender, "<white>/bu undo</white> <gray>- restore last deleted chunk "
                + "(/bu undo list for history GUI)");
        TextUtil.msg(sender, "<white>/bu undo-explosion</white> <gray>- undo last explosion "
                + "(/bu undo-explosion list for history GUI)");
        TextUtil.msg(sender, "<white>/badutils give [player] explosion_restorer</white> "
                + "<gray>- right-click to undo the last explosion");
        TextUtil.msg(sender, "<white>/bu scenes</white> <gray>- scene sequences GUI "
                + "(also Director Remote -> Scenes)");
        TextUtil.msg(sender, "<white>/badutils give [player] scene [id]</white> "
                + "<gray>- a scene as a right-click item");
        TextUtil.msg(sender, "<white>/badutils give [player] preset [id]</white> "
                + "<gray>- a preset as a right-click item");
        TextUtil.msg(sender, "<white>/badutils presets</white> <gray>- open the preset GUI");
        TextUtil.msg(sender, "<white>/badutils list</white> <gray>- list preset ids");
        TextUtil.msg(sender, "<white>/badutils frozen</white> <gray>- who is frozen");
        TextUtil.msg(sender, "<white>/badutils unfreezeall</white> <gray>- unfreeze everyone");
        TextUtil.msg(sender, "<white>/badutils reload</white> <gray>- reload config + presets");
    }

    @Override
    public List<String> onTabComplete(CommandSender sender, Command command,
                                      String alias, String[] args) {
        List<String> out = new ArrayList<>();
        if (args.length == 1) {
            for (String sub : List.of("give", "items", "presets", "scenes", "list", "settings",
                    "toggle", "undo", "undo-explosion", "reload", "unfreezeall", "frozen", "help")) {
                if (sub.startsWith(args[0].toLowerCase())) out.add(sub);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("toggle")) {
            for (String name : TOGGLES.keySet()) {
                if (name.startsWith(args[1].toLowerCase())) out.add(name);
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("toggle")) {
            for (String value : List.of("on", "off")) {
                if (value.startsWith(args[2].toLowerCase())) out.add(value);
            }
        } else if (args.length == 2 && args[0].equalsIgnoreCase("give")) {
            for (Player player : Bukkit.getOnlinePlayers()) {
                if (player.getName().toLowerCase().startsWith(args[1].toLowerCase())) {
                    out.add(player.getName());
                }
            }
        } else if (args.length == 3 && args[0].equalsIgnoreCase("give")) {
            for (String item : List.of(Items.CHUNK_REMOVER, Items.CHUNK_RESTORER,
                    Items.FREEZE_CLOCK, Items.DIRECTOR_REMOTE, Items.EXPLOSION_REMOTE,
                    Items.EXPLOSION_RESTORER, Items.MOB_CONTROLLER, Items.PRESET, Items.SCENE)) {
                if (item.startsWith(args[2].toLowerCase())) out.add(item);
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("give")
                && args[2].equalsIgnoreCase(Items.PRESET)) {
            for (Preset preset : plugin.presets().all()) {
                if (preset.id.startsWith(args[3].toLowerCase())) out.add(preset.id);
            }
        } else if (args.length == 4 && args[0].equalsIgnoreCase("give")
                && args[2].equalsIgnoreCase(Items.SCENE)) {
            for (Scene scene : plugin.scenes().all()) {
                if (scene.id.startsWith(args[3].toLowerCase())) out.add(scene.id);
            }
        } else if (args.length == 2 && (args[0].equalsIgnoreCase("undo")
                || args[0].equalsIgnoreCase("undo-explosion"))) {
            if ("list".startsWith(args[1].toLowerCase())) out.add("list");
        }
        return out;
    }
}
