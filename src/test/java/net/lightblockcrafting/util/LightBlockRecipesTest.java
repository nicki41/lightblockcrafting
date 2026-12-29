package net.lightblockcrafting.util;

import org.bukkit.Server;
import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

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

    /** The API of the oldest supported version has no such method, so only its name can be used. */
    @Test
    void recipesAreSentAgainWhereTheServerCanDoThat() {
        NewerServer newer = mock(NewerServer.class);
        LightBlockRecipes.sendToPlayers(newer);
        verify(newer).updateRecipes();

        Server older = mock(Server.class);
        LightBlockRecipes.sendToPlayers(older);
        verify(older, never()).getLogger();
    }

    public interface NewerServer extends Server {
        void updateRecipes();
    }
}
