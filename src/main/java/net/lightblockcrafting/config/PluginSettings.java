package net.lightblockcrafting.config;

import org.bukkit.Material;
import org.bukkit.configuration.ConfigurationSection;

import java.util.Locale;
import java.util.function.Consumer;

/**
 * The validated values of config.yml. A value that makes no sense is reported once and replaced by
 * its default, so a typo never stops the plugin.
 */
public record PluginSettings(
        String language,
        boolean craftingEnabled,
        Material baseIngredient,
        Material lowLevelIngredient,
        Material highLevelIngredient,
        int resultAmount,
        boolean unlockRecipes,
        NumberVisibility numberVisibility,
        int maxPerChunk
) {

    /** Who sees the floating level numbers. */
    public enum NumberVisibility {
        HOLDING, ALWAYS, NEVER
    }

    public static PluginSettings from(ConfigurationSection config, Consumer<String> warn) {
        Material base = ingredient(config, "crafting.base-ingredient", Material.GLASS, warn);
        Material low = ingredient(config, "crafting.low-level-ingredient", Material.GLOWSTONE_DUST, warn);
        Material high = ingredient(config, "crafting.high-level-ingredient", Material.GLOWSTONE, warn);
        if (low == high) {
            warn.accept("crafting.low-level-ingredient and crafting.high-level-ingredient are both " + low
                    + ", which makes the recipes of level 2-8 and 9-15 identical. Using glowstone dust and glowstone.");
            low = Material.GLOWSTONE_DUST;
            high = Material.GLOWSTONE;
        }
        return new PluginSettings(
                config.getString("language", "en").trim().toLowerCase(Locale.ROOT),
                config.getBoolean("crafting.enabled", true),
                base,
                low,
                high,
                Math.max(1, Math.min(64, config.getInt("crafting.result-amount", 1))),
                config.getBoolean("crafting.unlock-recipes", true),
                numberVisibility(config.getString("level-number.show", "holding"), warn),
                Math.max(0, config.getInt("limits.max-per-chunk", 0)));
    }

    private static Material ingredient(ConfigurationSection config, String path, Material fallback, Consumer<String> warn) {
        String name = config.getString(path, fallback.name());
        Material material = Material.matchMaterial(name);
        if (material == null || material.isAir() || !material.isItem()) {
            warn.accept(path + ": '" + name + "' is not an item. Using " + fallback + ".");
            return fallback;
        }
        return material;
    }

    private static NumberVisibility numberVisibility(String name, Consumer<String> warn) {
        try {
            return NumberVisibility.valueOf(name.trim().toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            warn.accept("level-number.show: '" + name + "' is not one of holding, always, never. Using holding.");
            return NumberVisibility.HOLDING;
        }
    }
}
