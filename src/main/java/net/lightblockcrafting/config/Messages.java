package net.lightblockcrafting.config;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.Plugin;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.function.Consumer;

/**
 * The texts of one language file, formatted with MiniMessage.
 */
public final class Messages {

    static final List<String> BUNDLED_LANGUAGES = List.of("en", "de");

    private static final MiniMessage MINI_MESSAGE = MiniMessage.miniMessage();

    private final YamlConfiguration texts;

    Messages(YamlConfiguration texts) {
        this.texts = texts;
    }

    /**
     * Loads the language {@code code} from the plugin's lang folder. The bundled languages are
     * created there if they are missing; an unknown language falls back to English.
     */
    public static Messages load(Plugin plugin, String code) {
        Consumer<String> warn = plugin.getLogger()::warning;
        Path folder = plugin.getDataFolder().toPath().resolve("lang");
        YamlConfiguration selected = null;
        YamlConfiguration english = null;
        for (String language : BUNDLED_LANGUAGES) {
            YamlConfiguration texts = loadOrBundled(folder.resolve(language + ".yml"), bundled(plugin, language), warn);
            if (language.equals("en")) {
                english = texts;
            }
            if (language.equals(code)) {
                selected = texts;
            }
        }
        if (selected == null) {
            Path custom = folder.resolve(code + ".yml");
            if (code.matches("[a-z0-9_-]+") && Files.exists(custom)) {
                selected = loadOrBundled(custom, bundled(plugin, "en"), warn);
            } else {
                warn.accept("There is no language file lang/" + code + ".yml. Using English.");
                selected = english;
            }
        }
        return new Messages(selected);
    }

    private static YamlConfiguration loadOrBundled(Path file, String bundledText, Consumer<String> warn) {
        return YamlFiles.loadAndComplete(file, bundledText, warn).orElseGet(() -> YamlFiles.parseBundled(bundledText));
    }

    private static String bundled(Plugin plugin, String language) {
        return YamlFiles.bundledText(plugin, "lang/" + language + ".yml");
    }

    /** The text at {@code key}; {@code placeholders} are name/value pairs, inserted as plain text. */
    public Component get(String key, Object... placeholders) {
        TagResolver.Builder resolver = TagResolver.builder();
        for (int i = 0; i + 1 < placeholders.length; i += 2) {
            resolver.resolver(Placeholder.unparsed(String.valueOf(placeholders[i]), String.valueOf(placeholders[i + 1])));
        }
        String text = texts.getString(key, key);
        try {
            return MINI_MESSAGE.deserialize(text, resolver.build());
        } catch (RuntimeException exception) {
            // MiniMessage refuses texts with old section-sign colors - show those as they are.
            return Component.text(text);
        }
    }
}
