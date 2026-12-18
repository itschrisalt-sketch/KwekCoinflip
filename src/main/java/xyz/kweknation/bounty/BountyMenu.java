package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.format.TextDecoration;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.InventoryHolder;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.inventory.meta.SkullMeta;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

public final class BountyMenu implements InventoryHolder {
    static final int PAGE_SIZE = 45;
    private static final int PREV = 45, SORT = 46, STATS = 47, POOL = 48, INFO = 49, TOP = 50, CLOSE = 52, NEXT = 53;

    private final KwekBountyPlugin plugin;
    private final Player viewer;
    private final Map<Integer, UUID> slots = new HashMap<>();
    private final int page;
    private final int pages;
    private final BountyManager.Sort sort;
    private final Inventory inventory;

    public BountyMenu(KwekBountyPlugin plugin, Player viewer, int requestedPage, BountyManager.Sort sort) {
        this.plugin = plugin;
        this.viewer = viewer;
        this.sort = sort;
        List<Bounty> all = plugin.manager().sorted(sort);
        this.pages = Math.max(1, (all.size() + PAGE_SIZE - 1) / PAGE_SIZE);
        this.page = Math.max(0, Math.min(requestedPage, pages - 1));
        Messages m = plugin.messages();
        this.inventory = Bukkit.createInventory(this, 54,
                m.plain("gui-title", "page", String.valueOf(page + 1), "pages", String.valueOf(pages)));
        build(all);
    }

    @Override
    public Inventory getInventory() {
        return inventory;
    }

    private Material material(String path, Material fallback) {
        String name = plugin.getConfig().getString(path, fallback.name());
        Material mat = Material.matchMaterial(name);
        return mat == null ? fallback : mat;
    }

    private void build(List<Bounty> all) {
        Messages m = plugin.messages();

        // bottom bar: pink / yellow checker
        Material border = material("gui.border", Material.PINK_STAINED_GLASS_PANE);
        Material accent = material("gui.accent", Material.YELLOW_STAINED_GLASS_PANE);
        for (int i = 45; i < 54; i++) {
            inventory.setItem(i, named(i % 2 == 0 ? border : accent, Component.text(" "), List.of()));
        }

        int start = page * PAGE_SIZE;
        for (int i = 0; i < PAGE_SIZE && start + i < all.size(); i++) {
            Bounty b = all.get(start + i);
            inventory.setItem(i, head(b));
            slots.put(i, b.target());
        }

        if (all.isEmpty()) {
            inventory.setItem(22, named(Material.BARRIER, m.plain("gui-empty-name"), m.list("gui-empty-lore")));
        }

        if (page > 0) {
            inventory.setItem(PREV, named(Material.ARROW, m.plain("gui-prev"), List.of()));
        }
        if (page < pages - 1) {
            inventory.setItem(NEXT, named(Material.ARROW, m.plain("gui-next"), List.of()));
        }

        inventory.setItem(SORT, sortItem(m));
        inventory.setItem(STATS, statsItem(m));

        inventory.setItem(POOL, named(Material.GOLD_INGOT, m.plain("gui-pool-name"), m.list("gui-pool-lore",
                "active", String.valueOf(plugin.manager().size()),
                "pool", m.money(plugin.manager().pool()))));

        inventory.setItem(INFO, named(Material.OAK_SIGN, m.plain("gui-info-name"), m.list("gui-info-lore")));
        inventory.setItem(TOP, topItem(m));
        inventory.setItem(CLOSE, named(Material.BARRIER, m.plain("gui-close"), List.of()));
    }

    private ItemStack sortItem(Messages m) {
        List<Component> lore = new ArrayList<>();
        for (BountyManager.Sort s : BountyManager.Sort.values()) {
            String label = m.raw("sort-" + s.name().toLowerCase(java.util.Locale.ROOT));
            String line = (s == sort ? "<secondary>▸ " : "<muted>   ") + label;
            lore.add(m.parse(line));
        }
        lore.add(Component.empty());
        lore.addAll(m.list("gui-sort-hint"));
        return named(Material.COMPARATOR, m.plain("gui-sort-name"), lore);
    }

    private ItemStack statsItem(Messages m) {
        Stats s = plugin.manager().statsOrEmpty(viewer.getUniqueId());
        Bounty own = plugin.manager().get(viewer.getUniqueId());
        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        meta.setOwningPlayer(viewer);
        meta.displayName(noItalic(m.plain("gui-stats-name")));
        List<Component> lore = new ArrayList<>();
        for (Component c : m.list("gui-stats-lore",
                "claims", String.valueOf(s.claims),
                "earned", m.money(s.earned),
                "placed", m.money(s.placed),
                "bounty", own == null ? m.raw("none") : m.money(own.total()))) {
            lore.add(noItalic(c));
        }
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private ItemStack topItem(Messages m) {
        List<Component> lore = new ArrayList<>();
        List<Map.Entry<UUID, Stats>> hunters = plugin.manager().topHunters(3);
        if (hunters.isEmpty()) {
            lore.add(m.plain("gui-top-empty"));
        } else {
            int rank = 1;
            for (Map.Entry<UUID, Stats> e : hunters) {
                lore.add(m.plain("gui-top-line", "rank", String.valueOf(rank++),
                        "player", plugin.nameOf(e.getKey()),
                        "earned", m.money(e.getValue().earned)));
            }
        }
        lore.add(Component.empty());
        lore.addAll(m.list("gui-top-hint"));
        return named(Material.NETHERITE_SWORD, m.plain("gui-top-name"), lore);
    }

    private ItemStack head(Bounty b) {
        Messages m = plugin.messages();
        OfflinePlayer op = Bukkit.getOfflinePlayer(b.target());
        String name = plugin.nameOf(b.target());
        Map.Entry<UUID, Long> top = b.top();
        String topName = top == null ? "-" : plugin.contributorName(b, top.getKey());
        String topAmount = top == null ? m.money(0) : m.money(top.getValue());
        String online = Bukkit.getPlayer(b.target()) != null ? m.raw("online") : m.raw("offline");

        String[] p = {
                "player", name,
                "total", m.money(b.total()),
                "placedby", Messages.players(b.contributors()),
                "top", topName,
                "topamount", topAmount,
                "online", online,
                "since", TimeUtil.ago(b.since())
        };

        ItemStack item = new ItemStack(Material.PLAYER_HEAD);
        SkullMeta meta = (SkullMeta) item.getItemMeta();
        meta.setOwningPlayer(op);
        meta.displayName(noItalic(m.plain("gui-name", p)));
        List<Component> lore = new ArrayList<>();
        for (Component c : m.list("gui-lore", p)) lore.add(noItalic(c));
        meta.lore(lore);
        item.setItemMeta(meta);
        return item;
    }

    private static ItemStack named(Material material, Component name, List<Component> lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(noItalic(name));
        List<Component> l = new ArrayList<>();
        for (Component c : lore) l.add(noItalic(c));
        meta.lore(l);
        item.setItemMeta(meta);
        return item;
    }

    private static Component noItalic(Component c) {
        return c.decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    // ------------------------------------------------------------------ clicks

    public void handleClick(Player player, int slot, ClickType click) {
        if (slot == PREV && page > 0) {
            open(player, page - 1, sort);
            return;
        }
        if (slot == NEXT && page < pages - 1) {
            open(player, page + 1, sort);
            return;
        }
        if (slot == SORT) {
            open(player, 0, sort.next());
            return;
        }
        if (slot == CLOSE) {
            Bukkit.getScheduler().runTask(plugin, player::closeInventory);
            return;
        }
        if (slot == TOP) {
            Bukkit.getScheduler().runTask(plugin, () -> {
                player.closeInventory();
                Fx.click(player);
                new BountyCommand(plugin).top(player);
            });
            return;
        }

        UUID target = slots.get(slot);
        if (target == null) return;

        Messages m = plugin.messages();
        String name = plugin.nameOf(target);
        boolean breakdown = click.isRightClick() || click.isShiftClick();
        Bukkit.getScheduler().runTask(plugin, () -> {
            player.closeInventory();
            Fx.click(player);
            if (breakdown) {
                sendBreakdown(player, target);
            } else {
                Component msg = m.msg("click-add", "player", name)
                        .clickEvent(ClickEvent.suggestCommand("/bounty " + name + " "));
                player.sendMessage(msg);
            }
        });
    }

    private void sendBreakdown(Player player, UUID target) {
        Messages m = plugin.messages();
        Bounty b = plugin.manager().get(target);
        String name = plugin.nameOf(target);
        if (b == null) {
            m.send(player, "no-bounty", "player", name);
            return;
        }
        m.sendPlain(player, "breakdown-header", "player", name, "total", m.money(b.total()));
        List<Map.Entry<UUID, Long>> entries = new ArrayList<>(b.contributions().entrySet());
        entries.sort((x, y) -> Long.compare(y.getValue(), x.getValue()));
        int shown = 0;
        for (Map.Entry<UUID, Long> e : entries) {
            if (shown++ >= 8) break;
            m.sendPlain(player, "breakdown-line",
                    "placer", plugin.contributorName(b, e.getKey()),
                    "amount", m.money(e.getValue()));
        }
        if (entries.size() > 8) {
            m.sendPlain(player, "breakdown-more", "count", String.valueOf(entries.size() - 8));
        }
    }

    private void open(Player player, int newPage, BountyManager.Sort newSort) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            Fx.click(player);
            player.openInventory(new BountyMenu(plugin, player, newPage, newSort).getInventory());
        });
    }
}
