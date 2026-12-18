package xyz.kweknation.coinflip.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import xyz.kweknation.coinflip.Game;
import xyz.kweknation.coinflip.KwekCoinflip;
import xyz.kweknation.coinflip.Text;

/** "Are you sure?" screen shown before joining someone's coinflip. */
public final class ConfirmMenu extends Menu {
    private final int gameId;

    public ConfirmMenu(KwekCoinflip plugin, Game g) {
        super(plugin);
        this.gameId = g.id();
        inv = Bukkit.createInventory(this, 27, Text.parse("<" + Text.GOLD + "><bold>" + Text.sc("confirm coinflip")));
        for (int i = 0; i < 27; i++) {
            inv.setItem(i, Items.filler(i < 9 || i >= 18 ? Material.ORANGE_STAINED_GLASS_PANE : Material.BLACK_STAINED_GLASS_PANE));
        }
        String gr = Text.GRAY;
        inv.setItem(11, Items.of(Material.LIME_CONCRETE, "<" + Text.GREEN + "><bold>" + Text.sc("confirm"),
                "<" + gr + ">" + Text.sc("wager:") + " <" + Text.GREEN + ">" + Text.moneyFull(g.amount()),
                "<" + gr + ">" + Text.sc("you get:") + " " + g.side().other().tag()));
        inv.setItem(13, Items.head(Bukkit.getOfflinePlayer(g.owner()),
                "<" + Text.GOLD + "><bold>" + g.ownerName(),
                "<" + gr + ">" + Text.sc("their side:") + " " + g.side().tag(),
                "<" + gr + ">" + Text.sc("winner gets:") + " <" + Text.GREEN + ">" + Text.moneyFull(plugin.games().payoutOf(g.amount()))));
        inv.setItem(15, Items.of(Material.RED_CONCRETE, "<" + Text.RED + "><bold>" + Text.sc("cancel")));
    }

    @Override
    public void click(Player p, int slot, ClickType type) {
        if (slot == 11) {
            p.closeInventory();
            plugin.games().join(p, gameId);
        } else if (slot == 15) {
            new BrowseMenu(plugin, p, 0).open(p);
        }
    }
}
