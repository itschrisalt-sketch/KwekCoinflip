package xyz.kweknation.coinflip.gui;

import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import xyz.kweknation.coinflip.Game;
import xyz.kweknation.coinflip.KwekCoinflip;
import xyz.kweknation.coinflip.StatsManager;
import xyz.kweknation.coinflip.Text;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** Main /cf menu: paginated list of open coinflips. */
public final class BrowseMenu extends Menu {
    private static final int[] SLOTS = buildSlots();
    private static final int PREV = 45, CREATE = 47, STATS = 49, REFRESH = 51, NEXT = 53;

    private final UUID viewer;
    private final Map<Integer, Integer> slotToGame = new HashMap<>();
    private int page;

    public BrowseMenu(KwekCoinflip plugin, Player viewer, int page) {
        super(plugin);
        this.viewer = viewer.getUniqueId();
        this.page = page;
        this.inv = org.bukkit.Bukkit.createInventory(this, 54,
                Text.parse("<" + Text.GOLD + "><bold>" + Text.sc("kwek coinflip")));
        render();
    }

    private static int[] buildSlots() {
        int[] s = new int[28];
        int i = 0;
        for (int row = 1; row <= 4; row++) for (int col = 1; col <= 7; col++) s[i++] = row * 9 + col;
        return s;
    }

    public void render() {
        inv.clear();
        slotToGame.clear();
        ItemStack bg = Items.filler(Material.BLACK_STAINED_GLASS_PANE);
        ItemStack border = Items.filler(Material.ORANGE_STAINED_GLASS_PANE);
        for (int i = 0; i < 54; i++) inv.setItem(i, (i < 9 || i >= 45) ? border : bg);

        List<Game> list = plugin.games().sorted();
        int per = SLOTS.length;
        int pages = Math.max(1, (int) Math.ceil(list.size() / (double) per));
        page = Math.max(0, Math.min(page, pages - 1));

        for (int i = 0; i < per; i++) {
            int idx = page * per + i;
            if (idx >= list.size()) break;
            Game g = list.get(idx);
            inv.setItem(SLOTS[i], gameItem(g));
            slotToGame.put(SLOTS[i], g.id());
        }
        if (list.isEmpty()) {
            inv.setItem(22, Items.of(Material.PAPER, "<" + Text.ORANGE + "><bold>" + Text.sc("no active coinflips"),
                    "<" + Text.GRAY + ">" + Text.sc("be the first! click create below.")));
        }

        String g = Text.GRAY;
        if (page > 0) {
            inv.setItem(PREV, Items.of(Material.ARROW, "<" + Text.GOLD + "><bold>" + Text.sc("previous page"),
                    "<" + g + ">" + Text.sc("page") + " " + page + "/" + pages));
        }
        if (page < pages - 1) {
            inv.setItem(NEXT, Items.of(Material.ARROW, "<" + Text.GOLD + "><bold>" + Text.sc("next page"),
                    "<" + g + ">" + Text.sc("page") + " " + (page + 2) + "/" + pages));
        }
        inv.setItem(CREATE, Items.of(Material.NETHER_STAR, "<" + Text.GREEN + "><bold>" + Text.sc("create coinflip"),
                "<" + g + ">" + Text.sc("pick a side and set your wager."),
                "",
                "<" + Text.ORANGE + ">" + Text.sc("click to create")));
        inv.setItem(REFRESH, Items.of(Material.CLOCK, "<" + Text.GOLD + "><bold>" + Text.sc("refresh"),
                "<" + g + ">" + Text.sc("active games:") + " <" + Text.GREEN + ">" + list.size()));

        org.bukkit.OfflinePlayer op = org.bukkit.Bukkit.getOfflinePlayer(viewer);
        StatsManager.Stat st = plugin.stats().get(viewer);
        if (st == null) {
            inv.setItem(STATS, Items.head(op, "<" + Text.GOLD + "><bold>" + Text.sc("your stats"),
                    "<" + g + ">" + Text.sc("no games played yet.")));
        } else {
            long total = st.wins() + st.losses();
            String rate = Text.num(total == 0 ? 0 : Math.round(st.wins() * 1000.0 / total) / 10.0);
            inv.setItem(STATS, Items.head(op, "<" + Text.GOLD + "><bold>" + Text.sc("your stats"),
                    "<" + g + ">" + Text.sc("wins:") + " <" + Text.GREEN + ">" + st.wins(),
                    "<" + g + ">" + Text.sc("losses:") + " <" + Text.RED + ">" + st.losses(),
                    "<" + g + ">" + Text.sc("win rate:") + " <" + Text.GOLD + ">" + rate + "%",
                    "<" + g + ">" + Text.sc("profit:") + " " + Text.signed(st.profit())));
        }
    }

    private ItemStack gameItem(Game g) {
        boolean own = g.owner().equals(viewer);
        String gr = Text.GRAY;
        long payout = plugin.games().payoutOf(g.amount());
        String name = "<" + Text.GOLD + "><bold>" + g.ownerName() + "<reset><" + gr + "> " + Text.sc("coinflip");
        return Items.head(org.bukkit.Bukkit.getOfflinePlayer(g.owner()), name,
                "",
                "<" + gr + ">" + Text.sc("side:") + " " + g.side().tag(),
                "<" + gr + ">" + Text.sc("wager:") + " <" + Text.GREEN + ">" + Text.moneyFull(g.amount()),
                "<" + gr + ">" + Text.sc("winner gets:") + " <" + Text.GREEN + ">" + Text.moneyFull(payout),
                "<" + gr + ">" + Text.sc("listed:") + " <white>" + Text.ago(System.currentTimeMillis() - g.created()),
                "",
                own ? "<" + Text.RED + ">" + Text.sc("click to cancel & refund")
                        : "<" + Text.GREEN + ">" + Text.sc("click to join") + " <" + Text.GRAY + ">(" + g.side().other().tag() + "<" + Text.GRAY + ">)");
    }

    @Override
    public void click(Player p, int slot, ClickType type) {
        Integer gameId = slotToGame.get(slot);
        if (gameId != null) {
            Game g = plugin.games().get(gameId);
            if (g == null) {
                Text.send(p, "game-gone");
                render();
            } else if (g.owner().equals(p.getUniqueId())) {
                plugin.games().remove(g, "cancelled");
            } else {
                new ConfirmMenu(plugin, g).open(p);
            }
            return;
        }
        switch (slot) {
            case PREV -> {
                page--;
                render();
            }
            case NEXT -> {
                page++;
                render();
            }
            case REFRESH -> render();
            case CREATE -> new SideMenu(plugin).open(p);
            default -> {
            }
        }
    }
}
