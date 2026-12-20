package me.anas.badutils;

import io.papermc.paper.event.player.AsyncChatEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerQuitEvent;

import java.util.concurrent.ConcurrentHashMap;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

public class ChatInput implements Listener {

    private final BadUtilsPlugin plugin;
    private record Pending(Consumer<String> callback, long expiresAt) {}

    private static final long TIMEOUT_MS = 60_000;

    // Written on the main thread, removed from the async chat thread.
    private final Map<UUID, Pending> pending = new ConcurrentHashMap<>();

    public ChatInput(BadUtilsPlugin plugin) {
        this.plugin = plugin;
    }

    public void request(Player player, String prompt, Consumer<String> callback) {
        UUID id = player.getUniqueId();
        long expiresAt = System.currentTimeMillis() + TIMEOUT_MS;
        pending.put(id, new Pending(callback, expiresAt));
        // Expire after ~60s so a later chat message isn't swallowed.
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            Pending p = pending.get(id);
            if (p != null && p.expiresAt() == expiresAt && pending.remove(id, p)) {
                if (player.isOnline()) {
                    TextUtil.msg(player, "<gray>Input timed out - click the field again to retry.");
                }
            }
        }, TIMEOUT_MS / 50);
        player.closeInventory();
        TextUtil.msg(player, prompt);
        TextUtil.msg(player, "<gray>Type it in chat. MiniMessage colours and formatting work. "
                + "Type <white>none</white><gray> to clear, <white>cancel</white><gray> to go back.");
    }

    @EventHandler
    public void onChat(AsyncChatEvent event) {
        Pending p = pending.remove(event.getPlayer().getUniqueId());
        if (p == null || System.currentTimeMillis() > p.expiresAt()) {
            return;
        }
        Consumer<String> callback = p.callback();
        event.setCancelled(true);
        String text = TextUtil.plainComponent(event.message());
        Bukkit.getScheduler().runTask(plugin, () -> callback.accept(text));
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        pending.remove(event.getPlayer().getUniqueId());
    }
}
