package net.lightblockcrafting.util;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class LightBlockRecipesTest {

    @Test
    void everyLevelHasItsOwnRecipeThatFitsTheCraftingGrid() {
        Set<String> recipes = new HashSet<>();
        for (int level = 1; level <= LightBlockItem.MAX_LEVEL; level++) {
            int count = LightBlockRecipes.ingredientCount(level);
            assertTrue(count >= 1 && count <= 8, "level " + level + ": " + count);
            recipes.add((level <= LightBlockRecipes.LAST_LOW_LEVEL ? "dust " : "block ") + count);
        }
        assertEquals(15, recipes.size());
        assertEquals(2, LightBlockRecipes.ingredientCount(9));
        assertEquals(8, LightBlockRecipes.ingredientCount(15));
    }
}
