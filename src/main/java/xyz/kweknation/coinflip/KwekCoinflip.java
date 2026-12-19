package xyz.kweknation.coinflip;

import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.command.PluginCommand;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import xyz.kweknation.coinflip.gui.Items;
import xyz.kweknation.coinflip.gui.Menu;
import xyz.kweknation.coinflip.gui.MenuListener;

public final class KwekCoinflip extends JavaPlugin {

    private EconomyHook economy;
    private StatsManager stats;
    private GameManager games;
    private PromptManager prompts;

    @Override
    public void onEnable() {
        saveDefaultConfig();
        Text.init(this);
        economy = new EconomyHook();
        stats = new StatsManager(this);
        games = new GameManager(this);
        prompts = new PromptManager(this);

        CoinflipCommand cmd = new CoinflipCommand(this);
        PluginCommand pc = getCommand("coinflip");
        if (pc != null) {
            pc.setExecutor(cmd);
            pc.setTabCompleter(cmd);
        }
        Bukkit.getPluginManager().registerEvents(new MenuListener(this), this);
        Bukkit.getPluginManager().registerEvents(prompts, this);

        // Check the economy once every plugin has finished enabling.
        Bukkit.getScheduler().runTask(this, () -> {
            if (economy.available()) {
                getLogger().info("Hooked into economy via Vault: " + economy.providerName());
            } else {
                getLogger().warning("No Vault economy found yet! Make sure CMI/EssentialsX economy is enabled.");
            }
        });
        games.start();
    }

    @Override
    public void onDisable() {
        for (Player p : Bukkit.getOnlinePlayers()) {
            if (p.getOpenInventory().getTopInventory().getHolder(false) instanceof Menu) p.closeInventory();
        }
        if (games != null) games.shutdown();
        if (stats != null) stats.saveNow();
    }

    public EconomyHook economy() {
        return economy;
    }

    public StatsManager stats() {
        return stats;
    }

    public GameManager games() {
        return games;
    }

    public PromptManager prompts() {
        return prompts;
    }

    public Material coinMaterial(Side side) {
        String key = side == Side.HEADS ? "coin.heads-material" : "coin.tails-material";
        Material m = Material.matchMaterial(getConfig().getString(key, ""));
        if (m == null || !m.isItem()) m = side == Side.HEADS ? Material.GOLD_INGOT : Material.COPPER_INGOT;
        return m;
    }

    public ItemStack coinItem(Side side, boolean glow) {
        ItemStack it = Items.of(coinMaterial(side), "<bold><" + side.color() + ">" + Text.sc(side.name()),
                "<" + Text.GRAY + ">" + Text.sc("the coin is flipping..."));
        return glow ? Items.glow(it) : it;
    }
}
