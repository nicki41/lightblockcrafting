package net.lightblockcrafting.util;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.TextDecoration;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import net.lightblockcrafting.config.Messages;
import org.bukkit.Material;
import org.bukkit.block.data.BlockData;
import org.bukkit.block.data.Levelled;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.BlockDataMeta;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;

import java.util.List;

/**
 * Creates and reads the light block items (Material.LIGHT with level 0-15).
 */
public final class LightBlockItem {

    public static final int MIN_LEVEL = 0;
    public static final int MAX_LEVEL = 15;

    private static Messages messages;

    private LightBlockItem() {
    }

    /** Sets the texts used for the name and description of new items. */
    public static void init(Messages texts) {
        messages = texts;
    }

    public static ItemStack create(int level) {
        int clamped = clamp(level);
        ItemStack item = new ItemStack(Material.LIGHT);
        ItemMeta meta = item.getItemMeta();

        meta.displayName(text("item.name", clamped));
        meta.lore(List.of(text("item.lore", clamped)));
        meta.getPersistentDataContainer().set(LightBlockKeys.ITEM_LEVEL, PersistentDataType.INTEGER, clamped);
        // The block state makes the client draw the icon of this level instead of always level 15.
        if (meta instanceof BlockDataMeta blockDataMeta) {
            blockDataMeta.setBlockData(blockData(clamped));
        }
        item.setItemMeta(meta);
        return item;
    }

    private static Component text(String key, int level) {
        return messages.get(key, "level", level).decorationIfAbsent(TextDecoration.ITALIC, TextDecoration.State.FALSE);
    }

    private static BlockData blockData(int level) {
        BlockData data = Material.LIGHT.createBlockData();
        if (data instanceof Levelled levelled) {
            levelled.setLevel(level);
        }
        return data;
    }

    public static boolean isLightBlockItem(ItemStack item) {
        if (item == null || item.getType() != Material.LIGHT || !item.hasItemMeta()) {
            return false;
        }
        return item.getItemMeta().getPersistentDataContainer().has(LightBlockKeys.ITEM_LEVEL, PersistentDataType.INTEGER);
    }

    public static int getLevel(ItemStack item) {
        if (!isLightBlockItem(item)) {
            return MAX_LEVEL;
        }
        Integer level = item.getItemMeta().getPersistentDataContainer().get(LightBlockKeys.ITEM_LEVEL, PersistentDataType.INTEGER);
        return level == null ? MAX_LEVEL : clamp(level);
    }

    /**
     * Brings the light blocks in an inventory that were made by version 1.0 to the current format,
     * so that they show the icon of their level and stack with new ones.
     */
    public static void upgradeAll(Inventory inventory) {
        ItemStack[] contents = inventory.getContents();
        for (int slot = 0; slot < contents.length; slot++) {
            ItemStack item = contents[slot];
            if (!isLightBlockItem(item) || !(item.getItemMeta() instanceof BlockDataMeta meta) || meta.hasBlockData()) {
                continue;
            }
            int level = getLevel(item);
            upgrade(meta, level, blockData(level));
            item.setItemMeta(meta);
            inventory.setItem(slot, item);
        }
    }

    /**
     * Adds the block state and replaces the name and description that version 1.0 gave its items.
     * Everything else belongs to the player or other plugins: names given in an anvil, other
     * descriptions, enchantments and stored data.
     */
    static void upgrade(BlockDataMeta meta, int level, BlockData blockData) {
        meta.setBlockData(blockData);
        if (hasText(meta.displayName(), "Light Block [Level " + level + "]")) {
            meta.displayName(text("item.name", level));
        }
        List<Component> lore = meta.lore();
        if (lore != null && lore.size() == 1 && hasText(lore.get(0), "Light level: " + level)) {
            meta.lore(List.of(text("item.lore", level)));
        }
    }

    private static boolean hasText(Component component, String text) {
        return component != null && PlainTextComponentSerializer.plainText().serialize(component).equals(text);
    }

    public static int clamp(int level) {
        return Math.max(MIN_LEVEL, Math.min(MAX_LEVEL, level));
    }
}
