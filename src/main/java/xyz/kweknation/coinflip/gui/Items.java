package xyz.kweknation.coinflip.gui;

import net.kyori.adventure.text.Component;
import org.bukkit.Material;
import org.bukkit.OfflinePlayer;
import org.bukkit.inventory.ItemFlag;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.SkullMeta;
import xyz.kweknation.coinflip.Text;

import java.util.ArrayList;
import java.util.List;

public final class Items {
    private Items() {
    }

    private static List<Component> lore(String... lines) {
        List<Component> l = new ArrayList<>();
        for (String s : lines) l.add(Text.parse(s));
        return l;
    }

    public static ItemStack of(Material m, String name, String... lore) {
        ItemStack it = new ItemStack(m);
        it.editMeta(meta -> {
            meta.displayName(Text.parse(name));
            if (lore.length > 0) meta.lore(lore(lore));
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        });
        return it;
    }

    public static ItemStack head(OfflinePlayer owner, String name, String... lore) {
        ItemStack it = new ItemStack(Material.PLAYER_HEAD);
        it.editMeta(SkullMeta.class, meta -> {
            meta.setOwningPlayer(owner);
            meta.displayName(Text.parse(name));
            if (lore.length > 0) meta.lore(lore(lore));
        });
        return it;
    }

    public static ItemStack filler(Material m) {
        ItemStack it = new ItemStack(m);
        it.editMeta(meta -> {
            meta.displayName(Component.empty());
            meta.addItemFlags(ItemFlag.HIDE_ATTRIBUTES, ItemFlag.HIDE_ADDITIONAL_TOOLTIP);
        });
        return it;
    }

    public static ItemStack glow(ItemStack it) {
        it.editMeta(meta -> meta.setEnchantmentGlintOverride(true));
        return it;
    }
}
