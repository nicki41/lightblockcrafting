package net.lightblockcrafting.util;

import net.lightblockcrafting.config.PluginSettings;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Server;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.ShapelessRecipe;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.List;

/**
 * Registers one recipe per craftable light level (1-15, level 0 is deliberately
 * not craftable). Every recipe consists of 1x glass plus glowstone (the materials
 * can be changed in config.yml):
 * <ul>
 *     <li>Level 1-8: 1x glass + N x glowstone dust (N = level)</li>
 *     <li>Level 9-15: 1x glass + N x glowstone block (N = level - 7, i.e. 2-8 blocks)</li>
 * </ul>
 * This means every recipe fits in a regular 3x3 crafting grid (1 glass + up to 8
 * more ingredients) and every level has exactly one fixed recipe - no way to
 * adjust it afterwards.
 */
public final class LightBlockRecipes {

    /** The highest level made from the low-level ingredient. */
    static final int LAST_LOW_LEVEL = 8;

    private LightBlockRecipes() {
    }

    /** Registers the recipes and returns their keys - none if crafting is switched off. */
    public static List<NamespacedKey> registerAll(Plugin plugin, PluginSettings settings) {
        unregisterAll(plugin);
        List<NamespacedKey> keys = new ArrayList<>();
        if (!settings.craftingEnabled()) {
            return keys;
        }
        for (int level = 1; level <= LightBlockItem.MAX_LEVEL; level++) {
            Material ingredient = level <= LAST_LOW_LEVEL ? settings.lowLevelIngredient() : settings.highLevelIngredient();
            ItemStack result = LightBlockItem.create(level);
            result.setAmount(settings.resultAmount());
            ShapelessRecipe recipe = new ShapelessRecipe(key(plugin, level), result);
            recipe.addIngredient(1, settings.baseIngredient());
            recipe.addIngredient(ingredientCount(level), ingredient);
            plugin.getServer().addRecipe(recipe);
            keys.add(recipe.getKey());
        }
        return keys;
    }

    /** Removes the recipes, so that they can be registered again after a reload. */
    public static void unregisterAll(Plugin plugin) {
        for (int level = 1; level <= LightBlockItem.MAX_LEVEL; level++) {
            plugin.getServer().removeRecipe(key(plugin, level));
        }
    }

    /**
     * Sends the registered recipes to everyone who is online. Otherwise their recipe books keep the
     * old ones until they join again. The API for it is newer than the oldest supported version:
     * before Minecraft 1.20.1 nothing happens here.
     */
    public static void sendToPlayers(Server server) {
        try {
            server.getClass().getMethod("updateRecipes").invoke(server);
        } catch (NoSuchMethodException ignored) {
            // An older server.
        } catch (ReflectiveOperationException exception) {
            server.getLogger().warning("[LightBlockCrafting] Could not send the recipes to the players: " + exception);
        }
    }

    static int ingredientCount(int level) {
        return level <= LAST_LOW_LEVEL ? level : level - 7;
    }

    private static NamespacedKey key(Plugin plugin, int level) {
        return new NamespacedKey(plugin, "lightblock_level_" + level);
    }
}
