package xyz.kweknation.bounty;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.title.Title;
import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.entity.PlayerDeathEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;

import java.net.InetSocketAddress;

public final class BountyListener implements Listener {
    private final KwekBountyPlugin plugin;
    private final BountyCommand command;

    public BountyListener(KwekBountyPlugin plugin, BountyCommand command) {
        this.plugin = plugin;
        this.command = command;
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onDeath(PlayerDeathEvent event) {
        Player victim = event.getEntity();
        Player killer = victim.getKiller();
        if (killer == null || killer.equals(victim)) return;

        Bounty bounty = plugin.manager().get(victim.getUniqueId());
        if (bounty == null) return;

        Messages m = plugin.messages();

        if (plugin.getConfig().getBoolean("block-same-ip-claim", false) && sameIp(killer, victim)) {
            m.send(killer, "same-ip");
            return;
        }

        Economy eco = plugin.economy();
        if (eco == null) return;

        long total = bounty.total();
        double taxPercent = Math.max(0, Math.min(100, plugin.getConfig().getDouble("claim-tax-percent", 0)));
        long payout = total - Math.round(total * taxPercent / 100.0);

        plugin.manager().remove(victim.getUniqueId());
        eco.depositPlayer(killer, (double) payout);
        plugin.manager().recordClaim(killer.getUniqueId(), payout);

        String amount = m.money(payout);
        if (plugin.getConfig().getBoolean("broadcast-on-claim", true)) {
            Bukkit.broadcast(m.msg("broadcast-claimed", "killer", killer.getName(),
                    "player", victim.getName(), "amount", amount));
        } else {
            m.send(killer, "broadcast-claimed", "killer", killer.getName(),
                    "player", victim.getName(), "amount", amount);
        }
        m.send(victim, "claimed-victim", "killer", killer.getName(), "amount", m.money(total));

        killer.showTitle(Title.title(
                m.plain("claimed-title"),
                m.plain("claimed-subtitle", "amount", amount)));
        Fx.play(killer, "entity.player.levelup", 1f, 1f);
        Fx.play(killer, "entity.experience_orb.pickup", 1f, 1.3f);

        if (plugin.getConfig().getBoolean("reward-head", true)) {
            ItemStack head = new ItemStack(Material.PLAYER_HEAD);
            SkullMeta meta = (SkullMeta) head.getItemMeta();
            meta.setOwningPlayer(victim);
            meta.displayName(m.plain("head-name", "player", victim.getName())
                    .decorationIfAbsent(net.kyori.adventure.text.format.TextDecoration.ITALIC,
                            net.kyori.adventure.text.format.TextDecoration.State.FALSE));
            head.setItemMeta(meta);
            killer.getInventory().addItem(head).values()
                    .forEach(left -> killer.getWorld().dropItemNaturally(killer.getLocation(), left));
        }

        for (String cmd : plugin.getConfig().getStringList("claim-commands")) {
            String run = cmd.replace("{killer}", killer.getName())
                    .replace("{victim}", victim.getName())
                    .replace("{amount}", String.valueOf(payout));
            Bukkit.dispatchCommand(Bukkit.getConsoleSender(), run);
        }
    }

    private static boolean sameIp(Player a, Player b) {
        InetSocketAddress x = a.getAddress();
        InetSocketAddress y = b.getAddress();
        if (x == null || y == null || x.getAddress() == null || y.getAddress() == null) return false;
        return x.getAddress().getHostAddress().equals(y.getAddress().getHostAddress());
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        if (!plugin.getConfig().getBoolean("notify-on-join", true)) return;
        Player p = event.getPlayer();
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (!p.isOnline()) return;
            Bounty b = plugin.manager().get(p.getUniqueId());
            if (b == null) return;
            plugin.messages().send(p, "join-notify", "total", plugin.messages().money(b.total()));
            Fx.play(p, "block.note_block.bass", 1f, 0.7f);
        }, 60L);
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        command.forget(event.getPlayer().getUniqueId());
    }
}
