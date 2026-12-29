package net.lightblockcrafting.listener;

import net.lightblockcrafting.config.Messages;
import net.lightblockcrafting.util.LightBlockItem;
import net.lightblockcrafting.util.LightBlockMarker;
import org.bukkit.Bukkit;
import org.bukkit.GameMode;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.Sound;
import org.bukkit.SoundCategory;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.block.BlockState;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.block.data.Waterlogged;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.block.BlockBreakEvent;
import org.bukkit.event.block.BlockDamageEvent;
import org.bukkit.event.block.BlockExplodeEvent;
import org.bukkit.event.block.BlockMultiPlaceEvent;
import org.bukkit.event.block.BlockPlaceEvent;
import org.bukkit.event.entity.EntityChangeBlockEvent;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityExplodeEvent;
import org.bukkit.event.player.PlayerBucketEmptyEvent;
import org.bukkit.event.player.PlayerInteractEntityEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.Plugin;

import java.util.List;

/**
 * Handles placing light blocks (including spawning the visible markers)
 * as well as every way a light block can be removed again.
 *
 * <p>Everything that changes the world or gives items runs at MONITOR priority, after every
 * protection plugin had its say.
 */
public class PlaceBreakListener implements Listener {

    public static final String BYPASS_LIMIT_PERMISSION = "lightblockcrafting.bypass-limit";

    private final Plugin plugin;
    private Messages messages;
    private int maxPerChunk;

    public PlaceBreakListener(Plugin plugin) {
        this.plugin = plugin;
    }

    public void configure(Messages messages, int maxPerChunk) {
        this.messages = messages;
        this.maxPerChunk = maxPerChunk;
    }

    @EventHandler(ignoreCancelled = true)
    public void onPlaceLimit(BlockPlaceEvent event) {
        Player player = event.getPlayer();
        if (maxPerChunk <= 0 || !isPlacedLightBlock(event) || player.hasPermission(BYPASS_LIMIT_PERMISSION)) {
            return;
        }
        if (LightBlockMarker.countIn(event.getBlock().getChunk()) >= maxPerChunk) {
            event.setCancelled(true);
            player.sendActionBar(messages.get("limit-reached", "limit", maxPerChunk));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onPlace(BlockPlaceEvent event) {
        if (!event.canBuild()) {
            return;
        }
        returnReplacedLights(event);
        if (!isPlacedLightBlock(event)) {
            return;
        }

        Block block = event.getBlock();
        int level = LightBlockItem.getLevel(event.getItemInHand());
        BlockData data = block.getBlockData();
        if (data instanceof Levelled levelled) {
            levelled.setLevel(Math.min(level, levelled.getMaximumLevel()));
        }
        if (data instanceof Waterlogged waterlogged && isWaterSource(event.getBlockReplacedState().getBlockData())) {
            waterlogged.setWaterlogged(true);
        }
        block.setBlockData(data);

        LightBlockMarker.spawn(block, level);
    }

    private static boolean isPlacedLightBlock(BlockPlaceEvent event) {
        return event.getBlock().getType() == Material.LIGHT && LightBlockItem.isLightBlockItem(event.getItemInHand());
    }

    private static boolean isWaterSource(BlockData data) {
        return data.getMaterial() == Material.WATER && data instanceof Levelled levelled && levelled.getLevel() == 0;
    }

    /**
     * Any other block can be placed right into a light block, just like into tall grass. The
     * player gets the replaced light block back instead of losing it.
     */
    private void returnReplacedLights(BlockPlaceEvent event) {
        List<BlockState> replacedStates = event instanceof BlockMultiPlaceEvent multiPlace
                ? multiPlace.getReplacedBlockStates()
                : List.of(event.getBlockReplacedState());
        for (BlockState replaced : replacedStates) {
            if (replaced.getType() == Material.LIGHT) {
                returnLight(event.getPlayer(), replaced.getBlock(), replaced.getBlockData());
            }
        }
    }

    private void returnLight(Player player, Block block, BlockData light) {
        if (!LightBlockMarker.hasMarkerAt(block)) {
            return;
        }
        LightBlockMarker.removeAllAt(block);
        if (player.getGameMode() != GameMode.CREATIVE) {
            // Without the usual scatter, so that a player who stands still picks it up.
            player.getWorld().dropItem(player.getLocation(), LightBlockItem.create(LightBlockMarker.levelOf(light)));
        }
    }

    // Water keeps the light block and waterlogs it, lava replaces it.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEmptyBucket(PlayerBucketEmptyEvent event) {
        Block block = event.getBlock();
        if (block.getType() == Material.LIGHT && event.getBucket() == Material.LAVA_BUCKET) {
            returnLight(event.getPlayer(), block, block.getBlockData());
        }
    }

    // Falling sand or gravel that lands in a light block replaces it.
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityChangeBlock(EntityChangeBlockEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.LIGHT || event.getTo() == Material.LIGHT || !LightBlockMarker.hasMarkerAt(block)) {
            return;
        }
        int level = LightBlockMarker.levelOf(block.getBlockData());
        LightBlockMarker.removeAllAt(block);
        drop(block.getLocation().add(0.5, 1.1, 0.5), level);
    }

    @EventHandler(ignoreCancelled = true)
    public void onAttackMarker(EntityDamageByEntityEvent event) {
        if (!(event.getEntity() instanceof Interaction interaction) || !LightBlockMarker.isMarker(interaction)) {
            return;
        }
        event.setCancelled(true);

        if (event.getDamager() instanceof Player player) {
            breakLightBlock(player, LightBlockMarker.blockOf(interaction));
        }
    }

    @EventHandler(ignoreCancelled = true)
    public void onInteractMarker(PlayerInteractEntityEvent event) {
        if (!(event.getRightClicked() instanceof Interaction interaction) || !LightBlockMarker.isMarker(interaction)) {
            return;
        }
        event.setCancelled(true);
        Block block = LightBlockMarker.blockOf(interaction);
        if (block.getType() == Material.LIGHT && event.getHand() == EquipmentSlot.HAND) {
            event.getPlayer().sendActionBar(messages.get("level-info", "level", LightBlockMarker.levelOf(block.getBlockData())));
        }
    }

    // Operators in creative mode change the level of a light block by right-clicking it with
    // another one. There is no event for that, so the marker is checked right after the click.
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClickLightBlock(PlayerInteractEvent event) {
        Block block = event.getClickedBlock();
        if (block != null && event.getAction() == Action.RIGHT_CLICK_BLOCK && block.getType() == Material.LIGHT
                && LightBlockMarker.hasMarkerAt(block)) {
            Bukkit.getScheduler().runTask(plugin, () -> LightBlockMarker.repair(block));
        }
    }

    // While holding a light block, the client targets the light block itself instead of its click
    // area - and vanilla light blocks are unbreakable in survival mode.
    @EventHandler(ignoreCancelled = true)
    public void onDamageBlock(BlockDamageEvent event) {
        if (event.getBlock().getType() == Material.LIGHT && LightBlockMarker.hasMarkerAt(event.getBlock())) {
            event.setInstaBreak(true);
        }
    }

    /**
     * Every way a player breaks a light block ends here: directly, or through its click area
     * (see {@link #breakLightBlock}).
     */
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBreak(BlockBreakEvent event) {
        Block block = event.getBlock();
        if (block.getType() != Material.LIGHT || !LightBlockMarker.hasMarkerAt(block)) {
            return;
        }

        LightBlockMarker.removeAllAt(block);
        Location center = block.getLocation().add(0.5, 0.1, 0.5);
        block.getWorld().playSound(center, Sound.BLOCK_GLASS_BREAK, SoundCategory.BLOCKS, 1.0f, 1.0f);
        if (event.isDropItems() && event.getPlayer().getGameMode() != GameMode.CREATIVE) {
            drop(center, LightBlockMarker.levelOf(block.getBlockData()));
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onBlockExplode(BlockExplodeEvent event) {
        cleanupExploded(event.blockList());
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onEntityExplode(EntityExplodeEvent event) {
        cleanupExploded(event.blockList());
    }

    private void cleanupExploded(List<Block> blocks) {
        for (Block block : blocks) {
            if (block.getType() == Material.LIGHT) {
                LightBlockMarker.removeAllAt(block);
            }
        }
    }

    /**
     * Breaks a light block whose click area was hit. The server does not know that as breaking a
     * block, so the checks it would make are made here, and protection plugins are asked with a
     * regular BlockBreakEvent.
     */
    private void breakLightBlock(Player player, Block block) {
        if (block.getType() != Material.LIGHT) {
            LightBlockMarker.removeAllAt(block);
            return;
        }
        if (player.getGameMode() == GameMode.ADVENTURE || player.getGameMode() == GameMode.SPECTATOR || isSpawnProtected(player, block)) {
            return;
        }

        BlockBreakEvent breakEvent = new BlockBreakEvent(block, player);
        Bukkit.getPluginManager().callEvent(breakEvent);
        if (breakEvent.isCancelled() || block.getType() != Material.LIGHT) {
            return;
        }
        boolean inWater = block.getBlockData() instanceof Waterlogged waterlogged && waterlogged.isWaterlogged();
        block.setType(inWater ? Material.WATER : Material.AIR);
    }

    /** The spawn-protection of server.properties, with the same rules as for regular blocks. */
    private static boolean isSpawnProtected(Player player, Block block) {
        int radius = Bukkit.getSpawnRadius();
        World world = block.getWorld();
        if (radius <= 0 || player.isOp() || Bukkit.getOperators().isEmpty() || !world.equals(Bukkit.getWorlds().get(0))) {
            return false;
        }
        Location spawn = world.getSpawnLocation();
        return Math.max(Math.abs(block.getX() - spawn.getBlockX()), Math.abs(block.getZ() - spawn.getBlockZ())) <= radius;
    }

    private static void drop(Location location, int level) {
        location.getWorld().dropItemNaturally(location, LightBlockItem.create(level));
    }
}
