package net.lightblockcrafting.listener;

import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.lang.reflect.Method;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlaceBreakListenerTest {

    /**
     * A protection plugin may cancel these events at any priority below MONITOR. Reacting earlier
     * leaves markers without a block, or gives out items for a block that stays.
     */
    @ParameterizedTest
    @ValueSource(strings = {"onPlace", "onBreak", "onEmptyBucket", "onEntityChangeBlock", "onBlockExplode", "onEntityExplode"})
    void reactsOnlyAfterProtectionPlugins(String name) {
        Method method = Arrays.stream(PlaceBreakListener.class.getMethods())
                .filter(candidate -> candidate.getName().equals(name)).findFirst().orElseThrow();
        EventHandler handler = method.getAnnotation(EventHandler.class);

        assertEquals(EventPriority.MONITOR, handler.priority());
        assertTrue(handler.ignoreCancelled());
    }
}
