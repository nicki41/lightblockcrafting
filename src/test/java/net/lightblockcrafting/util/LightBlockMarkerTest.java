package net.lightblockcrafting.util;

import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Interaction;
import org.bukkit.entity.TextDisplay;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class LightBlockMarkerTest {

    private final World world = mock(World.class);

    @BeforeEach
    void setUp() {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getName()).thenReturn("LightBlockCrafting");
        LightBlockKeys.init(plugin);
        when(world.getBlockAt(anyInt(), anyInt(), anyInt()))
                .thenAnswer(call -> block(call.getArgument(0), call.getArgument(1), call.getArgument(2)));
    }

    /** The click area of a neighbour starts 0.01 blocks behind the shared side and is found by the search. */
    @Test
    void removingALightBlockKeepsTheNeighbours() {
        Entity own = marker(Interaction.class, 10.5, 70, 10.5);
        Entity ownNumber = marker(TextDisplay.class, 10.5, 70.35, 10.5);
        Entity beside = marker(Interaction.class, 11.5, 70, 10.5);
        Entity above = marker(Interaction.class, 10.5, 71, 10.5);
        Entity below = marker(Interaction.class, 10.5, 69, 10.5);
        when(world.getNearbyEntities(any(Location.class), anyDouble(), anyDouble(), anyDouble()))
                .thenReturn(List.of(own, ownNumber, beside, above, below));

        LightBlockMarker.removeAllAt(block(10, 70, 10));

        verify(own).remove();
        verify(ownNumber).remove();
        verify(beside, never()).remove();
        verify(above, never()).remove();
        verify(below, never()).remove();
    }

    /** Version 1.0 calculated the position as y + 0.35 - 0.35, which is less than y for y=64 and y=4. */
    @ParameterizedTest
    @ValueSource(ints = {-64, -1, 0, 4, 63, 64, 65, 319})
    void markersOfVersion10BelongToTheirBlock(int y) {
        Entity marker = marker(Interaction.class, -2.5, y + 0.35 - 0.35, 3.5);

        Block block = LightBlockMarker.blockOf(marker);

        assertEquals(-3, block.getX());
        assertEquals(y, block.getY());
        assertEquals(3, block.getZ());
    }

    private <T extends Entity> T marker(Class<T> type, double x, double y, double z) {
        T entity = mock(type);
        PersistentDataContainer data = mock(PersistentDataContainer.class);
        when(data.has(any(), any())).thenReturn(true);
        when(entity.getPersistentDataContainer()).thenReturn(data);
        when(entity.getWorld()).thenReturn(world);
        when(entity.getLocation()).thenReturn(new Location(world, x, y, z));
        return entity;
    }

    private Block block(int x, int y, int z) {
        Block block = mock(Block.class);
        when(block.getWorld()).thenReturn(world);
        when(block.getX()).thenReturn(x);
        when(block.getY()).thenReturn(y);
        when(block.getZ()).thenReturn(z);
        when(block.getLocation()).thenReturn(new Location(world, x, y, z));
        return block;
    }
}
