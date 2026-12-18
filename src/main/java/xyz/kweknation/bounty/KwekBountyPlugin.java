package xyz.kweknation.bounty;

import net.milkbowl.vault.economy.Economy;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.command.PluginCommand;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.RegisteredServiceProvider;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.util.UUID;

public final class KwekBountyPlugin extends JavaPlugin {
    /** Bump this whenever config.yml changes in a way old configs can't follow. */
    private static final int CONFIG_VERSION = 2;

    /** Plain settings carried over from an old config when it is upgraded. */
    private static final String[] MIGRATE = {
            "currency-symbol", "min-amount", "max-amount", "allow-self", "claim-tax-percent",
            "broadcast-on-place", "broadcast-on-claim", "reward-head", "notify-on-join"
    };

    private BountyManager manager;
    private Messages messages;

    @Override
    public void onEnable() {
        prepareConfig();
        messages = new Messages(this);
        manager = new BountyManager(this);
        manager.load();

        BountyCommand command = new BountyCommand(this);
        PluginCommand pc = getCommand("bounty");
        if (pc != null) {
            pc.setExecutor(command);
            pc.setTabCompleter(command);
        }
        Bukkit.getPluginManager().registerEvents(new BountyListener(this, command), this);
        Bukkit.getPluginManager().registerEvents(new MenuListener(), this);

        // Economy providers can register slightly after us, so check on the first tick.
        Bukkit.getScheduler().runTask(this, () -> {
            if (economy() == null) {
                getLogger().severe("No Vault economy found! Install Vault + an economy plugin (EssentialsX, CMI, ...).");
            }
        });
        getLogger().info("KwekBounty enabled with " + manager.size() + " active bounties.");
    }

    @Override
    public void onDisable() {
        if (manager != null) manager.saveNow();
    }

    /** Creates config.yml, or upgrades an outdated one (the old file is kept as a backup). */
    private void prepareConfig() {
        File file = new File(getDataFolder(), "config.yml");
        if (file.exists()) {
            YamlConfiguration old = YamlConfiguration.loadConfiguration(file);
            int version = old.getInt("config-version", 1);
            if (version < CONFIG_VERSION) {
                File backup = new File(getDataFolder(), "config-old-v" + version + ".yml");
                try {
                    Files.move(file.toPath(), backup.toPath(), StandardCopyOption.REPLACE_EXISTING);
                    getLogger().warning("Old config.yml upgraded to the new theme. Backup saved as " + backup.getName());
                    saveDefaultConfig();
                    reloadConfig();
                    for (String key : MIGRATE) {
                        if (old.contains(key)) getConfig().set(key, old.get(key));
                    }
                    saveConfig();
                } catch (IOException ex) {
                    getLogger().warning("Could not upgrade config.yml: " + ex.getMessage());
                }
            }
        }
        saveDefaultConfig();
        reloadConfig();
    }

    public void reloadAll() {
        reloadConfig();
        messages.reload();
    }

    public BountyManager manager() {
        return manager;
    }

    public Messages messages() {
        return messages;
    }

    public Economy economy() {
        RegisteredServiceProvider<Economy> rsp = getServer().getServicesManager().getRegistration(Economy.class);
        return rsp == null ? null : rsp.getProvider();
    }

    public String nameOf(UUID id) {
        if (id.equals(Bounty.SERVER)) return messages.raw("server-name");
        OfflinePlayer op = Bukkit.getOfflinePlayer(id);
        String n = op.getName();
        return n == null ? "Unknown" : n;
    }

    /** Name to show for a contributor of a bounty (hides anonymous placers). */
    public String contributorName(Bounty b, UUID placer) {
        if (placer.equals(Bounty.SERVER)) return messages.raw("server-name");
        if (b.isAnonymous(placer)) return messages.raw("anonymous-name");
        return nameOf(placer);
    }
}
