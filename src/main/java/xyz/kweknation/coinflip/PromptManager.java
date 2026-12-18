package xyz.kweknation.coinflip;

import io.papermc.paper.event.player.AsyncChatEvent;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import xyz.kweknation.coinflip.gui.BrowseMenu;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/** "Type your wager in chat" flow used by the create menu. */
public final class PromptManager implements Listener {

    private record Prompt(Side side, long expires) {
    }

    private final KwekCoinflip plugin;
    private final Map<UUID, Prompt> prompts = new HashMap<>();

    public PromptManager(KwekCoinflip plugin) {
        this.plugin = plugin;
    }

    public void start(Player p, Side side) {
        long ms = plugin.getConfig().getLong("limits.prompt-seconds", 30) * 1000L;
        synchronized (prompts) {
            prompts.put(p.getUniqueId(), new Prompt(side, System.currentTimeMillis() + ms));
        }
        Text.send(p, "prompt", Text.side("side", side));
    }

    public void clear(UUID id) {
        synchronized (prompts) {
            prompts.remove(id);
        }
    }

    @EventHandler(priority = EventPriority.LOWEST)
    public void onChat(AsyncChatEvent e) {
        Prompt pr;
        synchronized (prompts) {
            pr = prompts.get(e.getPlayer().getUniqueId());
            if (pr == null) return;
            if (System.currentTimeMillis() > pr.expires()) {
                prompts.remove(e.getPlayer().getUniqueId());
                return; // expired: let the message through as normal chat
            }
        }
        e.setCancelled(true);
        final String text = PlainTextComponentSerializer.plainText().serialize(e.message()).trim();
        final Player player = e.getPlayer();
        final Prompt prompt = pr;
        Bukkit.getScheduler().runTask(plugin, () -> handle(player, prompt, text));
    }

    private void handle(Player p, Prompt pr, String text) {
        synchronized (prompts) {
            if (prompts.get(p.getUniqueId()) != pr) return;
            if (text.equalsIgnoreCase("cancel")) {
                prompts.remove(p.getUniqueId());
                Text.send(p, "prompt-cancelled");
                return;
            }
            long amount = Text.parseAmount(text);
            if (amount < 1) {
                Text.send(p, "invalid-amount"); // keep the prompt open so they can retry
                return;
            }
            prompts.remove(p.getUniqueId());
            plugin.games().create(p, pr.side(), amount);
        }
        new BrowseMenu(plugin, p, 0).open(p);
    }
}
