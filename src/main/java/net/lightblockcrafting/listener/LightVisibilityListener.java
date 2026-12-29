package net.lightblockcrafting.listener;

import com.destroystokyo.paper.event.entity.EntityAddToWorldEvent;
import com.destroystokyo.paper.event.entity.EntityRemoveFromWorldEvent;
import net.lightblockcrafting.util.LightBlockMarker;
import org.bukkit.Bukkit;
import org.bukkit.World;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerSwapHandItemsEvent;
import org.bukkit.plugin.Plugin;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * Keeps each player's light-level numbers in sync with whether they are
 * currently holding a light block. The item-held/swap-hands events cover the
 * common cases instantly; a periodic sweep (see {@link #tick()}) catches
 * everything else (dropping, consuming, creative-inventory edits, ...) within
 * half a second.
 */
public class LightVisibilityListener implements Listener {

    private final Plugin plugin;
    private final Map<UUID, Boolean> lastVisible = new HashMap<>();

    public LightVisibilityListener(Plugin plugin) {
        this.plugin = plugin;
    }

    public void tick() {
        Bukkit.getOnlinePlayers().forEach(this::updatePlayer);
    }

    /** Forgets what everyone saw and applies the current settings, after enabling and after a reload. */
    public void refreshAll() {
        lastVisible.clear();
        for (World world : Bukkit.getWorlds()) {
            world.getEntitiesByClass(TextDisplay.class).stream()
                    .filter(LightBlockMarker::isMarker)
                    .forEach(LightBlockMarker::register);
        }
        tick();
    }

    public void updatePlayer(Player player) {
        boolean visible = LightBlockMarker.shouldSeeNumbers(player);
        Boolean previous = lastVisible.put(player.getUniqueId(), visible);
        if (previous == null || previous != visible) {
            LightBlockMarker.applyVisibility(player, visible);
        }
    }

    // Numbers that are loaded with their chunk; a new one registers itself in LightBlockMarker.spawn.
    @EventHandler
    public void onEntityAdd(EntityAddToWorldEvent event) {
        if (event.getEntity() instanceof TextDisplay display && LightBlockMarker.isMarker(display)) {
            LightBlockMarker.register(display);
        }
    }

    @EventHandler
    public void onEntityRemove(EntityRemoveFromWorldEvent event) {
        if (event.getEntity() instanceof TextDisplay) {
            LightBlockMarker.unregister(event.getEntity());
        }
    }

    @EventHandler
    public void onJoin(PlayerJoinEvent event) {
        updatePlayer(event.getPlayer());
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        lastVisible.remove(event.getPlayer().getUniqueId());
    }

    // What a player sees is kept per world, so the new world needs a full update.
    @EventHandler
    public void onChangedWorld(PlayerChangedWorldEvent event) {
        lastVisible.remove(event.getPlayer().getUniqueId());
        updatePlayer(event.getPlayer());
    }

    // The inventory hasn't actually changed slot yet at event time, so the
    // check is deferred to the next tick rather than read from the event.
    @EventHandler
    public void onItemHeld(PlayerItemHeldEvent event) {
        updateNextTick(event.getPlayer());
    }

    @EventHandler
    public void onSwapHands(PlayerSwapHandItemsEvent event) {
        updateNextTick(event.getPlayer());
    }

    private void updateNextTick(Player player) {
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (player.isOnline()) {
                updatePlayer(player);
            }
        });
    }
}
