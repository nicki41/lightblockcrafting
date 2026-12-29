package net.lightblockcrafting.config;

import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.configuration.file.YamlConfiguration;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class MessagesTest {

    private static final Pattern PLACEHOLDER = Pattern.compile("<(level|limit|amount|max|player|found|repaired)>");

    @Test
    void languagesHaveTheSameTextsAndPlaceholders() {
        YamlConfiguration english = bundled("en");
        for (String language : Messages.BUNDLED_LANGUAGES) {
            YamlConfiguration other = bundled(language);
            assertEquals(texts(english), texts(other), language);
            for (String key : texts(english)) {
                assertEquals(placeholders(english.getString(key)), placeholders(other.getString(key)), language + " " + key);
            }
        }
    }

    /** YAML reads some words, such as on and off, as booleans - a text with such a key is never found. */
    @Test
    void everyTextUsedInTheCodeExists() throws IOException {
        Set<String> known = texts(bundled("en"));
        Pattern key = Pattern.compile("\"((?:item|numbers|command)\\.[a-z-]+|number|level-info|limit-reached)\"");
        Set<String> used = new TreeSet<>();
        try (Stream<Path> files = Files.walk(Path.of("src/main/java"))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".java")).toList()) {
                Matcher matcher = key.matcher(Files.readString(file));
                while (matcher.find()) {
                    used.add(matcher.group(1));
                }
            }
        }
        assertEquals(known, used);
    }

    @ParameterizedTest
    @ValueSource(strings = {"en", "de"})
    void formatsPlaceholdersAndKeepsBracketsInHelp(String language) {
        Messages messages = new Messages(bundled(language));

        assertTrue(plain(messages, "item.name", "level", 7).endsWith(" 7]"));
        assertTrue(plain(messages, "command.help-give").contains("0-15>"), plain(messages, "command.help-give"));
        assertTrue(plain(messages, "command.player-not-found", "player", "<red>x").endsWith("<red>x"));
    }

    @Test
    void textWithOldColorCodesIsShownInsteadOfFailing() {
        YamlConfiguration texts = new YamlConfiguration();
        texts.set("number", "§e<level>");

        assertEquals("§e<level>", plain(new Messages(texts), "number", "level", 3));
    }

    private static String plain(Messages messages, String key, Object... placeholders) {
        return PlainTextComponentSerializer.plainText().serialize(messages.get(key, placeholders));
    }

    private static YamlConfiguration bundled(String language) {
        return YamlConfiguration.loadConfiguration(new InputStreamReader(
                MessagesTest.class.getResourceAsStream("/lang/" + language + ".yml"), StandardCharsets.UTF_8));
    }

    private static Set<String> texts(YamlConfiguration yaml) {
        Set<String> keys = new TreeSet<>(yaml.getKeys(true));
        keys.removeIf(yaml::isConfigurationSection);
        return keys;
    }

    private static Set<String> placeholders(String text) {
        Set<String> names = new TreeSet<>();
        Matcher matcher = PLACEHOLDER.matcher(text);
        while (matcher.find()) {
            names.add(matcher.group(1));
        }
        return names;
    }
}
