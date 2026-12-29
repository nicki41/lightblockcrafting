package net.lightblockcrafting.util;

import org.bukkit.NamespacedKey;
import org.bukkit.plugin.Plugin;

/**
 * Central PersistentDataContainer keys used by the plugin.
 */
public final class LightBlockKeys {

    public static NamespacedKey ITEM_LEVEL;
    public static NamespacedKey MARKER;
    public static NamespacedKey ENTITY_LEVEL;
    /** On players: set if they want to see all level numbers without holding a light block. */
    public static NamespacedKey SHOW_NUMBERS;

    private LightBlockKeys() {
    }

    public static void init(Plugin plugin) {
        ITEM_LEVEL = new NamespacedKey(plugin, "lightblock_item_level");
        MARKER = new NamespacedKey(plugin, "lightblock_marker");
        ENTITY_LEVEL = new NamespacedKey(plugin, "lightblock_entity_level");
        SHOW_NUMBERS = new NamespacedKey(plugin, "lightblock_show_numbers");
    }
}
