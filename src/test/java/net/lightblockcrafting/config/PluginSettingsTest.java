package net.lightblockcrafting.config;

import net.lightblockcrafting.config.PluginSettings.NumberVisibility;
import org.bukkit.Material;
import org.bukkit.configuration.InvalidConfigurationException;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class PluginSettingsTest {

    private final List<String> warnings = new ArrayList<>();

    @Test
    void bundledConfigKeepsTheRecipesOfEarlierVersions() throws IOException, InvalidConfigurationException {
        String bundled = new String(getClass().getResourceAsStream("/config.yml").readAllBytes(), StandardCharsets.UTF_8);
        PluginSettings expected = new PluginSettings("en", true, Material.GLASS, Material.GLOWSTONE_DUST, Material.GLOWSTONE,
                1, true, NumberVisibility.HOLDING, 0);

        assertEquals(expected, parse(bundled));
        assertEquals(expected, parse("telemetry: {enabled: true}"));
        assertTrue(warnings.isEmpty(), warnings.toString());
    }

    @Test
    void invalidValuesFallBackWithWarning() throws InvalidConfigurationException {
        PluginSettings settings = parse("""
                crafting: {base-ingredient: glas, low-level-ingredient: air, result-amount: 900}
                level-number: {show: sometimes}
                limits: {max-per-chunk: -5}
                """);

        assertEquals(Material.GLASS, settings.baseIngredient());
        assertEquals(Material.GLOWSTONE_DUST, settings.lowLevelIngredient());
        assertEquals(64, settings.resultAmount());
        assertEquals(NumberVisibility.HOLDING, settings.numberVisibility());
        assertEquals(0, settings.maxPerChunk());
        assertEquals(3, warnings.size(), warnings.toString());
    }

    @Test
    void identicalIngredientsWouldMakeRecipesAmbiguous() throws InvalidConfigurationException {
        PluginSettings settings = parse("crafting: {low-level-ingredient: torch, high-level-ingredient: TORCH}");

        assertEquals(Material.GLOWSTONE_DUST, settings.lowLevelIngredient());
        assertEquals(Material.GLOWSTONE, settings.highLevelIngredient());
        assertEquals(1, warnings.size());
    }

    private PluginSettings parse(String yaml) throws InvalidConfigurationException {
        YamlConfiguration config = new YamlConfiguration();
        config.loadFromString(yaml);
        return PluginSettings.from(config, warnings::add);
    }
}
