package xyz.kweknation.coinflip;

import net.milkbowl.vault.economy.Economy;
import net.milkbowl.vault.economy.EconomyResponse;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.plugin.RegisteredServiceProvider;

/**
 * Talks to whatever economy is registered with Vault (CMI, EssentialsX, etc.).
 * The provider is looked up on every call so late-loading economies just work.
 */
public final class EconomyHook {

    private Economy get() {
        RegisteredServiceProvider<Economy> rsp = Bukkit.getServicesManager().getRegistration(Economy.class);
        return rsp == null ? null : rsp.getProvider();
    }

    public boolean available() {
        return get() != null;
    }

    public String providerName() {
        Economy e = get();
        return e == null ? "none" : e.getName();
    }

    public boolean has(OfflinePlayer p, long amount) {
        Economy e = get();
        return e != null && e.has(p, (double) amount);
    }

    public boolean withdraw(OfflinePlayer p, long amount) {
        Economy e = get();
        if (e == null) return false;
        EconomyResponse r = e.withdrawPlayer(p, (double) amount);
        return r != null && r.transactionSuccess();
    }

    public boolean deposit(OfflinePlayer p, long amount) {
        Economy e = get();
        if (e == null) return false;
        EconomyResponse r = e.depositPlayer(p, (double) amount);
        return r != null && r.transactionSuccess();
    }
}
