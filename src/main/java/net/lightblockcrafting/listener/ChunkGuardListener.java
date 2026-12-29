package net.lightblockcrafting.listener;

import net.lightblockcrafting.util.LightBlockMarker;
import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.World;
import org.bukkit.entity.Entity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.ChunkLoadEvent;
import org.bukkit.event.world.EntitiesLoadEvent;
import org.bukkit.plugin.Plugin;

import java.util.List;

/**
 * Self-healing on every chunk load: if a light block was removed or changed outside the normal
 * ways (e.g. by WorldEdit or another plugin), its marker entities are cleaned up, and a light
 * block that lost one of its two markers gets it back.
 */
public class ChunkGuardListener implements Listener {

    private final Plugin plugin;

    public ChunkGuardListener(Plugin plugin) {
        this.plugin = plugin;
    }

    /** Checks the chunks that were loaded before the plugin was enabled, such as the spawn area. */
    public void checkLoadedChunks() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                checkLater(chunk, List.of(chunk.getEntities()));
            }
        }
    }

    @EventHandler
    public void onChunkLoad(ChunkLoadEvent event) {
        checkLater(event.getChunk(), List.of(event.getChunk().getEntities()));
    }

    // Entities can arrive after their chunk.
    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        checkLater(event.getChunk(), event.getEntities());
    }

    // Deferred by a tick: entities can't be added or removed safely while their chunk is loading.
    private void checkLater(Chunk chunk, List<Entity> entities) {
        if (entities.stream().noneMatch(LightBlockMarker::isMarker)) {
            return;
        }
        World world = chunk.getWorld();
        int x = chunk.getX();
        int z = chunk.getZ();
        Bukkit.getScheduler().runTask(plugin, () -> {
            if (world.isChunkLoaded(x, z)) {
                LightBlockMarker.repairMarkers(world.getChunkAt(x, z));
            }
        });
    }
}
