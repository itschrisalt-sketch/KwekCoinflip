package xyz.kweknation.coinflip.gui;

import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import xyz.kweknation.coinflip.KwekCoinflip;

/** Base class for every KwekCoinflip inventory. All clicks are cancelled by {@link MenuListener}. */
public abstract class Menu implements InventoryHolder {
    protected final KwekCoinflip plugin;
    protected Inventory inv;

    protected Menu(KwekCoinflip plugin) {
        this.plugin = plugin;
    }

    @Override
    public Inventory getInventory() {
        return inv;
    }

    public void open(Player p) {
        p.openInventory(inv);
    }

    public abstract void click(Player p, int slot, ClickType type);
}
