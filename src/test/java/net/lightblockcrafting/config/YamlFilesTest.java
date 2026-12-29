package net.lightblockcrafting.config;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class YamlFilesTest {

    private static final String BUNDLED = """
            # Language of all texts.
            language: en

            crafting:
              # Switches the recipes off.
              enabled: true
              result-amount: 1

            telemetry:
              enabled: true
            """;

    @TempDir
    Path folder;
    private final List<String> warnings = new ArrayList<>();

    @Test
    void createsMissingFileExactlyAsBundled() throws IOException {
        Path file = folder.resolve("sub/config.yml");
        YamlConfiguration yaml = YamlFiles.loadAndComplete(file, BUNDLED, warnings::add).orElseThrow();

        assertEquals(BUNDLED, Files.readString(file));
        assertEquals("en", yaml.getString("language"));
    }

    @Test
    void addsMissingSettingsWithCommentsAndKeepsExistingOnes() throws IOException {
        Path file = write("""
                # my own note
                telemetry:
                  enabled: false
                """);
        YamlConfiguration yaml = YamlFiles.loadAndComplete(file, BUNDLED, warnings::add).orElseThrow();

        assertFalse(yaml.getBoolean("telemetry.enabled"));
        assertTrue(yaml.getBoolean("crafting.enabled"));
        String written = Files.readString(file);
        assertTrue(written.contains("# my own note"), written);
        assertTrue(written.contains("  # Switches the recipes off.\n  enabled: true"), written);
        assertTrue(written.contains("telemetry:\n  enabled: false"), written);
    }

    @Test
    void doesNotTouchCompleteFile() throws IOException {
        String content = "language:   'de'\ncrafting: {enabled: false, result-amount: 2}\ntelemetry: {enabled: true}\n";
        Path file = write(content);
        YamlFiles.loadAndComplete(file, BUNDLED, warnings::add);

        assertEquals(content, Files.readString(file));
    }

    @Test
    void reportsAndKeepsBrokenFile() throws IOException {
        String broken = "language: de\n\tcrafting: [\n";
        Path file = write(broken);
        Optional<YamlConfiguration> yaml = YamlFiles.loadAndComplete(file, BUNDLED, warnings::add);

        assertEquals(broken, Files.readString(file));
        assertTrue(yaml.isEmpty());
        assertEquals(1, warnings.size());
    }

    @Test
    void doesNotReplaceValueWithSection() throws IOException {
        Path file = write("crafting: false\n");
        YamlConfiguration yaml = YamlFiles.loadAndComplete(file, BUNDLED, warnings::add).orElseThrow();

        assertEquals("false", yaml.getString("crafting"));
    }

    /** Plugin managers disable and enable plugins without loading them again; their jar is closed then. */
    @Test
    void bundledTextsAreStillKnownWhenTheJarIsClosed() {
        Plugin plugin = mock(Plugin.class);
        when(plugin.getResource("some.yml")).thenReturn(new ByteArrayInputStream("a: 1".getBytes(StandardCharsets.UTF_8)), (InputStream) null);

        assertEquals("a: 1", YamlFiles.bundledText(plugin, "some.yml"));
        assertEquals("a: 1", YamlFiles.bundledText(plugin, "some.yml"));
    }

    private Path write(String content) throws IOException {
        Path file = folder.resolve("config.yml");
        Files.writeString(file, content);
        return file;
    }
}
