package xyz.kweknation.bounty;

import net.kyori.adventure.key.Key;
import net.kyori.adventure.sound.Sound;
import org.bukkit.entity.Player;

/** Tiny sound helper (uses Adventure so it keeps working across Minecraft versions). */
public final class Fx {
    private Fx() {}

    public static void play(Player p, String key, float volume, float pitch) {
        if (p == null || !p.isOnline()) return;
        p.playSound(Sound.sound(Key.key(key), Sound.Source.MASTER, volume, pitch));
    }

    public static void click(Player p) {
        play(p, "ui.button.click", 0.8f, 1.2f);
    }
}
