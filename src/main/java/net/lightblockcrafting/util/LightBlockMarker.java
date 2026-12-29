package net.lightblockcrafting.util;

import net.kyori.adventure.text.Component;
import net.lightblockcrafting.config.Messages;
import net.lightblockcrafting.config.PluginSettings.NumberVisibility;
import org.bukkit.Chunk;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.entity.Display;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.Player;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.Plugin;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/**
 * Manages the visible TextDisplay (shows the light level as a number) and the
 * clickable Interaction entity, which together form a light block. The
 * Interaction entity is always visible to everyone - it's what makes the
 * block breakable without holding anything. The TextDisplay number, however,
 * is by default only shown to players who are currently holding a light block
 * themselves, mirroring vanilla's own level-indicator behaviour.
 */
public final class LightBlockMarker {

    private static final double NUMBER_HEIGHT = 0.35;

    /** The number entities in all loaded chunks. */
    private static final Map<UUID, TextDisplay> DISPLAY_MARKERS = new HashMap<>();

    private static Plugin plugin;
    private static Messages messages;
    private static NumberVisibility visibility = NumberVisibility.HOLDING;

    private LightBlockMarker() {
    }

    public static void init(Plugin owningPlugin, Messages texts, NumberVisibility numberVisibility) {
        plugin = owningPlugin;
        messages = texts;
        visibility = numberVisibility;
    }

    public static NumberVisibility visibility() {
        return visibility;
    }

    /**
     * Spawns the display and click entities for a light block, replacing any it already has.
     */
    public static void spawn(Block block, int level) {
        removeAllAt(block);
        Location bottom = block.getLocation().add(0.5, 0, 0.5);

        // Set up after spawning: spawn(Location, Class, Consumer) has a different signature
        // before and after Minecraft 1.20.5, this one works on every version.
        TextDisplay display = block.getWorld().spawn(bottom.clone().add(0, NUMBER_HEIGHT, 0), TextDisplay.class);
        // Hidden by default - only shown to the players who should see it, see register().
        display.setVisibleByDefault(false);
        display.getPersistentDataContainer().set(LightBlockKeys.MARKER, PersistentDataType.STRING, "display");
        display.text(messages.get("number", "level", level));
        display.setBillboard(Display.Billboard.CENTER);
        display.setBrightness(new Display.Brightness(15, 15));
        display.setBackgroundColor(Color.fromARGB(0, 0, 0, 0));
        display.setSeeThrough(false);
        display.setShadowed(false);
        display.setAlignment(TextDisplay.TextAlignment.CENTER);
        display.setPersistent(true);
        register(display);

        Interaction interaction = block.getWorld().spawn(bottom, Interaction.class);
        interaction.getPersistentDataContainer().set(LightBlockKeys.MARKER, PersistentDataType.STRING, "interaction");
        interaction.getPersistentDataContainer().set(LightBlockKeys.ENTITY_LEVEL, PersistentDataType.INTEGER, level);
        interaction.setInteractionWidth(0.98f);
        interaction.setInteractionHeight(0.98f);
        interaction.setResponsive(false);
        interaction.setPersistent(true);
    }

    public static boolean isMarker(Entity entity) {
        return (entity instanceof Interaction || entity instanceof TextDisplay)
                && entity.getPersistentDataContainer().has(LightBlockKeys.MARKER, PersistentDataType.STRING);
    }

    /** The block a marker entity belongs to. */
    public static Block blockOf(Entity marker) {
        Location location = marker.getLocation();
        return marker.getWorld().getBlockAt(location.getBlockX(), blockY(location), location.getBlockZ());
    }

    /**
     * Version 1.0 placed the click entity a rounding error below its block at some heights, sea
     * level (y=64) among them, so the exact position can be in the block underneath.
     */
    private static int blockY(Location location) {
        return (int) Math.floor(location.getY() + 0.1);
    }

    /** The level of a light block; the block itself is the truth, not its marker. */
    public static int levelOf(BlockData light) {
        return light instanceof Levelled levelled ? levelled.getLevel() : LightBlockItem.MAX_LEVEL;
    }

    public static boolean isHoldingLightBlock(Player player) {
        return player.getInventory().getItemInMainHand().getType() == Material.LIGHT
                || player.getInventory().getItemInOffHand().getType() == Material.LIGHT;
    }

    /** Whether the player switched the numbers on with /lightblock numbers. */
    public static boolean hasNumbersSwitchedOn(Player player) {
        return player.getPersistentDataContainer().has(LightBlockKeys.SHOW_NUMBERS, PersistentDataType.BYTE);
    }

    public static boolean shouldSeeNumbers(Player player) {
        return switch (visibility) {
            case ALWAYS -> true;
            case NEVER -> false;
            case HOLDING -> isHoldingLightBlock(player) || hasNumbersSwitchedOn(player);
        };
    }

    /**
     * Shows or hides every light-level number in the player's world for this player.
     */
    public static void applyVisibility(Player player, boolean visible) {
        for (Iterator<TextDisplay> iterator = DISPLAY_MARKERS.values().iterator(); iterator.hasNext(); ) {
            TextDisplay display = iterator.next();
            if (!display.isValid()) {
                iterator.remove();
            } else if (display.getWorld().equals(player.getWorld())) {
                show(player, display, visible);
            }
        }
    }

    private static void show(Player player, TextDisplay display, boolean visible) {
        if (visible) {
            player.showEntity(plugin, display);
        } else {
            player.hideEntity(plugin, display);
        }
    }

    /**
     * Registers a number that appeared in a loaded chunk - new or loaded with the chunk - and
     * shows it to every player in its world who should see it.
     */
    public static void register(TextDisplay display) {
        DISPLAY_MARKERS.put(display.getUniqueId(), display);
        for (Player player : display.getWorld().getPlayers()) {
            show(player, display, shouldSeeNumbers(player));
        }
    }

    public static void unregister(Entity display) {
        DISPLAY_MARKERS.remove(display.getUniqueId());
    }

    public static void unregisterAll() {
        DISPLAY_MARKERS.clear();
    }

    /**
     * All marker entities (Interaction + TextDisplay) of exactly this block. The entities of
     * neighbouring light blocks reach into the searched area and must not be included.
     */
    public static List<Entity> markersAt(Block block) {
        Location center = block.getLocation().add(0.5, 0.5, 0.5);
        List<Entity> markers = new ArrayList<>();
        for (Entity entity : block.getWorld().getNearbyEntities(center, 0.5, 0.5, 0.5)) {
            if (!isMarker(entity)) {
                continue;
            }
            Location location = entity.getLocation();
            if (location.getBlockX() == block.getX() && blockY(location) == block.getY() && location.getBlockZ() == block.getZ()) {
                markers.add(entity);
            }
        }
        return markers;
    }

    public static boolean hasMarkerAt(Block block) {
        return !markersAt(block).isEmpty();
    }

    public static void removeAllAt(Block block) {
        for (Entity entity : markersAt(block)) {
            unregister(entity);
            entity.remove();
        }
    }

    /**
     * Makes the markers of a block match the block: removes them if the light block is gone, and
     * creates them again if one is missing or shows the wrong level.
     *
     * @return whether anything had to be changed
     */
    public static boolean repair(Block block) {
        List<Entity> markers = markersAt(block);
        if (block.getType() != Material.LIGHT) {
            removeAllAt(block);
            return !markers.isEmpty();
        }
        int level = levelOf(block.getBlockData());
        long numbers = markers.stream().filter(TextDisplay.class::isInstance).count();
        long clickAreas = markers.stream().filter(entity -> entity instanceof Interaction && level == storedLevel(entity)).count();
        if (numbers == 1 && clickAreas == 1 && markers.size() == 2) {
            markers.forEach(entity -> updateNumber(entity, level));
            return false;
        }
        spawn(block, level);
        return true;
    }

    private static int storedLevel(Entity interaction) {
        Integer level = interaction.getPersistentDataContainer().get(LightBlockKeys.ENTITY_LEVEL, PersistentDataType.INTEGER);
        return level == null ? -1 : level;
    }

    /** Applies the current text format to a number that was created with another one. */
    private static void updateNumber(Entity entity, int level) {
        if (entity instanceof TextDisplay display) {
            Component text = messages.get("number", "level", level);
            if (!text.equals(display.text())) {
                display.text(text);
            }
        }
    }

    /** Repairs every light block in a loaded chunk that has at least one marker. */
    public static void repairMarkers(Chunk chunk) {
        for (Entity entity : chunk.getEntities()) {
            if (isMarker(entity) && entity.isValid()) {
                repair(blockOf(entity));
            }
        }
    }

    /** The number of light blocks with a marker in a chunk. */
    public static int countIn(Chunk chunk) {
        int count = 0;
        for (Entity entity : chunk.getEntities()) {
            if (entity instanceof Interaction && isMarker(entity)) {
                count++;
            }
        }
        return count;
    }
}
