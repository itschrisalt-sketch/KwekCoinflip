package xyz.kweknation.coinflip.gui;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.SoundCategory;
import org.bukkit.entity.Player;
import org.bukkit.event.inventory.ClickType;
import org.bukkit.inventory.ItemStack;
import xyz.kweknation.coinflip.KwekCoinflip;
import xyz.kweknation.coinflip.Side;
import xyz.kweknation.coinflip.Text;

import java.util.List;

/**
 * The coin-flip animation. The result and payout are already decided and paid before this
 * opens, so closing the menu, disconnecting or a crash can never change or lose anything.
 */
public final class FlipMenu extends Menu {
    private static final int COIN = 13, LEFT = 11, RIGHT = 15;

    private final List<Player> viewers;
    private final Side result;
    private final Player winner;
    private final Player owner;
    private final Player joiner;
    private final Side ownerSide;
    private final long payout;
    private final Runnable onFinish;
    private final int steps;

    public FlipMenu(KwekCoinflip plugin, Player owner, Side ownerSide, Player joiner, Side result,
                    Player winner, long payout, Runnable onFinish) {
        super(plugin);
        this.viewers = List.of(owner, joiner);
        this.owner = owner;
        this.joiner = joiner;
        this.ownerSide = ownerSide;
        this.result = result;
        this.winner = winner;
        this.payout = payout;
        this.onFinish = onFinish;
        this.steps = Math.max(6, plugin.getConfig().getInt("animation.steps", 18));

        inv = Bukkit.createInventory(this, 27, Text.parse("<" + Text.GOLD + "><bold>" + Text.sc("coinflip")));
        paintBorder(Material.ORANGE_STAINED_GLASS_PANE);
        inv.setItem(LEFT, playerHead(owner, ownerSide, false));
        inv.setItem(RIGHT, playerHead(joiner, ownerSide.other(), false));
        inv.setItem(COIN, plugin.coinItem(Side.HEADS, false));
    }

    private void paintBorder(Material m) {
        for (int i = 0; i < 27; i++) {
            if (i == LEFT || i == RIGHT || i == COIN) continue;
            inv.setItem(i, Items.filler(i < 9 || i >= 18 ? m : Material.BLACK_STAINED_GLASS_PANE));
        }
    }

    private ItemStack playerHead(Player p, Side side, boolean win) {
        ItemStack it = Items.head(p, "<" + Text.GOLD + "><bold>" + p.getName(),
                "<" + Text.GRAY + ">" + Text.sc("side:") + " " + side.tag(),
                win ? "<" + Text.GREEN + "><bold>" + Text.sc("winner!") : "<" + Text.GRAY + ">" + Text.sc("good luck!"));
        return win ? Items.glow(it) : it;
    }

    public void start() {
        for (Player p : viewers) if (p.isOnline()) p.openInventory(inv);
        step(0);
    }

    private void step(int i) {
        if (!plugin.isEnabled()) return;
        if (i >= steps) {
            finish();
            return;
        }
        Side shown = (i % 2 == 0) ? Side.HEADS : Side.TAILS;
        inv.setItem(COIN, plugin.coinItem(shown, false));
        float pitch = 0.7f + (i / (float) steps) * 1.1f;
        sound("minecraft:ui.button.click", 0.8f, pitch);
        long delay = 2 + i / 3;
        Bukkit.getScheduler().runTaskLater(plugin, () -> step(i + 1), delay);
    }

    private void finish() {
        inv.setItem(COIN, plugin.coinItem(result, true));
        boolean ownerWon = winner.getUniqueId().equals(owner.getUniqueId());
        inv.setItem(LEFT, playerHead(owner, ownerSide, ownerWon));
        inv.setItem(RIGHT, playerHead(joiner, ownerSide.other(), !ownerWon));
        paintBorder(Material.LIME_STAINED_GLASS_PANE);

        if (winner.isOnline()) playTo(winner, "minecraft:entity.player.levelup", 1f, 1f);
        Player loser = ownerWon ? joiner : owner;
        if (loser.isOnline()) playTo(loser, "minecraft:entity.villager.no", 1f, 1f);

        onFinish.run();

        long close = plugin.getConfig().getLong("animation.close-after-ticks", 60);
        Bukkit.getScheduler().runTaskLater(plugin, () -> {
            for (Player p : viewers) {
                if (p.isOnline() && p.getOpenInventory().getTopInventory().getHolder(false) == this) p.closeInventory();
            }
        }, Math.max(20L, close));
    }

    private void sound(String key, float vol, float pitch) {
        for (Player p : viewers) if (p.isOnline()) playTo(p, key, vol, pitch);
    }

    private void playTo(Player p, String key, float vol, float pitch) {
        p.playSound(p.getLocation(), key, SoundCategory.MASTER, vol, pitch);
    }

    @Override
    public void click(Player p, int slot, ClickType type) {
        // Nothing clickable; MenuListener already cancels the event.
    }
}
