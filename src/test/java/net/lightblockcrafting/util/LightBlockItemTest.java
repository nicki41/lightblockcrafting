package net.lightblockcrafting.util;

import net.kyori.adventure.text.Component;
import net.lightblockcrafting.config.Messages;
import org.bukkit.block.data.BlockData;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoMoreInteractions;
import static org.mockito.Mockito.when;

class LightBlockItemTest {

    private final BlockDataMeta meta = mock(BlockDataMeta.class);
    private final BlockData blockData = mock(BlockData.class);

    @BeforeEach
    void setUp() {
        Messages messages = mock(Messages.class);
        when(messages.get("item.name", "level", 7)).thenReturn(Component.text("new name"));
        when(messages.get("item.lore", "level", 7)).thenReturn(Component.text("new lore"));
        LightBlockItem.init(messages);
    }

    @Test
    void itemsOfTheFirstVersionGetTheCurrentTexts() {
        when(meta.displayName()).thenReturn(Component.text("Light Block").append(Component.text(" [Level 7]")));
        when(meta.lore()).thenReturn(List.of(Component.text("Light level: ").append(Component.text("7"))));
        LightBlockItem.upgrade(meta, 7, blockData);

        verify(meta).setBlockData(blockData);
        verify(meta).displayName(any(Component.class));
        verify(meta).lore(anyList());
    }

    /** Enchantments and the data of other plugins stay as well, because nothing else is touched. */
    @Test
    void whatPlayersAndOtherPluginsAddedStays() {
        when(meta.displayName()).thenReturn(Component.text("Hallway lamp"));
        when(meta.lore()).thenReturn(List.of(Component.text("Light level: 7"), Component.text("Shop: 10 coins")));
        LightBlockItem.upgrade(meta, 7, blockData);

        verify(meta).setBlockData(blockData);
        verify(meta, never()).displayName(any());
        verify(meta, never()).lore(any());
        verify(meta).displayName();
        verify(meta).lore();
        verifyNoMoreInteractions(meta);
    }
}
