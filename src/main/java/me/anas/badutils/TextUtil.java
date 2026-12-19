package me.anas.badutils;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Material;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public final class TextUtil {

    private static final MiniMessage MINI = MiniMessage.miniMessage();
    private static final LegacyComponentSerializer LEGACY = LegacyComponentSerializer.legacyAmpersand();

    private TextUtil() {
    }

    public static Component parse(String input) {
        return parse(input, null, null);
    }

    public static Component parse(String input, String playerName, String executorName) {
        if (input == null || input.isEmpty()) {
            return Component.empty();
        }
        String text = input;
        if (playerName != null) {
            text = text.replace("%player%", playerName);
        }
        if (executorName != null) {
            text = text.replace("%executor%", executorName);
        }
        try {
            if (text.contains("<") && text.contains(">")) {
                return MINI.deserialize(text,
                        Placeholder.unparsed("player", playerName == null ? "" : playerName),
                        Placeholder.unparsed("executor", executorName == null ? "" : executorName));
            }
            return LEGACY.deserialize(text);
        } catch (Exception ex) {
            // Broken MiniMessage should never crash a preset - show it raw.
            return Component.text(text);
        }
    }

    public static String plain(String input) {
        if (input == null) {
            return "";
        }
        String stripped;
        try {
            stripped = MINI.stripTags(input);
        } catch (Exception ex) {
            stripped = input;
        }
        return stripped.replaceAll("&[0-9a-fk-orA-FK-OR]", "").trim();
    }

    public static String plainComponent(Component component) {
        return PlainTextComponentSerializer.plainText().serialize(component);
    }

    public static void msg(CommandSender sender, String miniMessage) {
        sender.sendMessage(parse(miniMessage));
    }

    public static void actionBar(Player player, String miniMessage) {
        player.sendActionBar(parse(miniMessage));
    }

    public static ItemStack item(Material material, String name, List<String> lore) {
        ItemStack stack = new ItemStack(material);
        ItemMeta meta = stack.getItemMeta();
        if (meta != null) {
            meta.displayName(parse(name).decoration(TextDecoration.ITALIC, false));
            if (lore != null && !lore.isEmpty()) {
                List<Component> lines = new ArrayList<>();
                for (String line : lore) {
                    lines.add(parse(line).decoration(TextDecoration.ITALIC, false));
                }
                meta.lore(lines);
            }
            stack.setItemMeta(meta);
        }
        return stack;
    }

    public static String truncate(String text, int max) {
        String plain = plain(text);
        if (plain.length() <= max) {
            return plain;
        }
        return plain.substring(0, Math.max(0, max - 3)) + "...";
    }
}
