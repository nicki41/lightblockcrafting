package net.lightblockcrafting.listener;

import net.lightblockcrafting.util.LightBlockItem;
import org.bukkit.Bukkit;
import org.bukkit.Keyed;
import org.bukkit.NamespacedKey;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryOpenEvent;
import org.bukkit.event.inventory.PrepareItemCraftEvent;
import org.bukkit.event.player.PlayerJoinEvent;

import java.util.List;

/**
 * Unlocks the light block recipes in the recipe book for all players, so they
 * show up there instead of only being discovered after crafting one manually, and
 * allows crafting them only with the permission. Also updates light block items
 * from earlier versions wherever a player gets to them.
 */
public class RecipeListener implements Listener {

    public static final String CRAFT_PERMISSION = "lightblockcrafting.craft";

    private List<NamespacedKey> recipeKeys = List.of();
    private boolean unlockRecipes;

    /** Sets the registered recipes and unlocks them for everyone who is online. */
    public void setRecipes(List<NamespacedKey> keys, boolean unlock) {
        recipeKeys = keys;
        unlockRecipes = unlock;
        Bukkit.getOnlinePlayers().forEach(this::unlockRecipes);
    }

    private void unlockRecipes(Player player) {
        if (unlockRecipes && player.hasPermission(CRAFT_PERMISSION)) {
            player.discoverRecipes(recipeKeys);
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        unlockRecipes(player);
        LightBlockItem.upgradeAll(player.getInventory());
        LightBlockItem.upgradeAll(player.getEnderChest());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onInventoryOpen(InventoryOpenEvent event) {
        LightBlockItem.upgradeAll(event.getInventory());
    }

    @EventHandler
    public void onPrepareCraft(PrepareItemCraftEvent event) {
        if (event.getRecipe() instanceof Keyed keyed && recipeKeys.contains(keyed.getKey())
                && !event.getViewers().stream().allMatch(viewer -> viewer.hasPermission(CRAFT_PERMISSION))) {
            event.getInventory().setResult(null);
        }
    }
}
