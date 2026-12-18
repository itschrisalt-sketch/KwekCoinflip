package xyz.kweknation.coinflip.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import xyz.kweknation.coinflip.KwekCoinflip;

public final class MenuListener implements Listener {
    private final KwekCoinflip plugin;

    public MenuListener(KwekCoinflip plugin) {
        this.plugin = plugin;
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent e) {
        if (!(e.getInventory().getHolder(false) instanceof Menu menu)) return;
        e.setCancelled(true);
        if (!(e.getWhoClicked() instanceof Player p)) return;
        if (e.getClickedInventory() == null || !e.getClickedInventory().equals(e.getInventory())) return;
        menu.click(p, e.getSlot(), e.getClick());
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent e) {
        if (e.getInventory().getHolder(false) instanceof Menu) e.setCancelled(true);
    }

    /** Leaving the server cancels (and refunds) that player's open coinflips. */
    @EventHandler
    public void onQuit(PlayerQuitEvent e) {
        plugin.prompts().clear(e.getPlayer().getUniqueId());
        plugin.games().cancelAllOf(e.getPlayer().getUniqueId(), null);
    }
}
