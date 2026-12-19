package xyz.kweknation.coinflip.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import xyz.kweknation.coinflip.KwekCoinflip;
import xyz.kweknation.coinflip.Side;
import xyz.kweknation.coinflip.Text;

/** Step 1 of creating a coinflip: choose heads or tails. */
public final class SideMenu extends Menu {

    public SideMenu(KwekCoinflip plugin) {
        super(plugin);
        inv = Bukkit.createInventory(this, 27, Text.parse("<" + Text.GOLD + "><bold>" + Text.sc("choose your side")));
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, Items.filler(i < 9 || i >= 18 ? Material.ORANGE_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE));
        }
        inv.setItem(11, side(Side.HEADS));
        inv.setItem(15, side(Side.TAILS));
        inv.setItem(22, Items.of(Material.BARRIER, "<" + Text.RED + "><bold>" + Text.sc("back")));
    }

    private org.bukkit.inventory.ItemStack side(Side s) {
        return Items.of(plugin.coinMaterial(s), "<bold><" + s.color() + ">" + Text.sc(s.name()),
                "<" + Text.GRAY + ">" + Text.sc("click, then type your wager in chat."),
                "",
                "<" + Text.ORANGE + ">" + Text.sc("your opponent gets") + " " + s.other().tag());
    }

    @Override
    public void click(Player p, int slot, ClickType type) {
        switch (slot) {
            case 11, 15 -> {
                Side s = slot == 11 ? Side.HEADS : Side.TAILS;
                p.closeInventory();
                plugin.prompts().start(p, s);
            }
            case 22 -> new BrowseMenu(plugin, p, 0).open(p);
            default -> {
            }
        }
    }
}
