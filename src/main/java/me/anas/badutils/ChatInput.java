package me.anas.badutils;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class ChatInput implements Listener {

    private final BadUtilsPlugin plugin;
    private final Map<UUID, Consumer<String>> pending = new HashMap<>();

    public ChatInput(BadUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    public void request(Player player, String prompt, Consumer<String> callback) {
        pending.put(player.getUniqueId(), callback);
        player.closeInventory();
        TextUtil.msg(player, prompt);
        TextUtil.msg(player, "<gray>Type it in chat. MiniMessage colours and formatting work. "
                + "Type <white>none</white><gray> to clear, <white>cancel</white><gray> to go back.");
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Consumer<String> callback = pending.remove(event.getPlayer().getUniqueId());
        if (callback == null) {
            return;
        }
        event.setCancelled(true);
        String text = TextUtil.plainComponent(event.message());
        Bukkit.getScheduler().runTask(plugin, () -> callback.accept(text));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }
}
