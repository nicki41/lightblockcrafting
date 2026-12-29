package net.lightblockcrafting;

import net.lightblockcrafting.command.LightBlockCommand;
import net.lightblockcrafting.config.Messages;
import net.lightblockcrafting.config.PluginSettings;
import net.lightblockcrafting.config.YamlFiles;
import net.lightblockcrafting.listener.ChunkGuardListener;
import net.lightblockcrafting.listener.LightVisibilityListener;
import net.lightblockcrafting.listener.PlaceBreakListener;
import net.lightblockcrafting.listener.RecipeListener;
import net.lightblockcrafting.telemetry.TelemetryReporter;
import net.lightblockcrafting.util.LightBlockItem;
import net.lightblockcrafting.util.LightBlockKeys;
import net.lightblockcrafting.util.LightBlockMarker;
import net.lightblockcrafting.util.LightBlockRecipes;
import org.bukkit.NamespacedKey;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.PluginManager;
import org.bukkit.plugin.java.JavaPlugin;

import java.util.List;
import java.util.Optional;

public final class LightBlockCraftingPlugin extends JavaPlugin {

    private static final long VISIBILITY_SWEEP_INTERVAL_TICKS = 10L;

    private Messages messages;
    private LightVisibilityListener visibilityListener;
    private PlaceBreakListener placeBreakListener;
    private RecipeListener recipeListener;
    private ChunkGuardListener chunkGuardListener;
    private TelemetryReporter telemetry;

    @Override
    public void onEnable() {
        LightBlockKeys.init(this);
        visibilityListener = new LightVisibilityListener(this);
        placeBreakListener = new PlaceBreakListener(this);
        recipeListener = new RecipeListener();
        chunkGuardListener = new ChunkGuardListener(this);
        telemetry = new TelemetryReporter(this);

        int recipes = reload();

        PluginManager pluginManager = getServer().getPluginManager();
        pluginManager.registerEvents(placeBreakListener, this);
        pluginManager.registerEvents(chunkGuardListener, this);
        pluginManager.registerEvents(recipeListener, this);
        pluginManager.registerEvents(visibilityListener, this);
        getServer().getScheduler().runTaskTimer(this, visibilityListener::tick,
                VISIBILITY_SWEEP_INTERVAL_TICKS, VISIBILITY_SWEEP_INTERVAL_TICKS);

        LightBlockCommand command = new LightBlockCommand(this);
        var pluginCommand = getCommand("lightblock");
        if (pluginCommand != null) {
            pluginCommand.setExecutor(command);
            pluginCommand.setTabCompleter(command);
        }

        getLogger().info("LightBlockCrafting enabled (" + recipes + " recipes).");
    }

    /**
     * Reads config.yml and the language files and applies them everywhere. Returns the number of
     * registered recipes.
     */
    public int reload() {
        String bundledConfig = YamlFiles.bundledText(this, "config.yml");
        Optional<YamlConfiguration> loadedConfig = YamlFiles.loadAndComplete(getDataFolder().toPath().resolve("config.yml"),
                bundledConfig, getLogger()::warning);
        YamlConfiguration config = loadedConfig.orElseGet(() -> YamlFiles.parseBundled(bundledConfig));
        PluginSettings settings = PluginSettings.from(config, getLogger()::warning);
        messages = Messages.load(this, settings.language());

        LightBlockItem.init(messages);
        LightBlockMarker.init(this, messages, settings.numberVisibility());
        placeBreakListener.configure(messages, settings.maxPerChunk());
        List<NamespacedKey> recipeKeys = LightBlockRecipes.registerAll(this, settings);
        LightBlockRecipes.sendToPlayers(getServer());
        recipeListener.setRecipes(recipeKeys, settings.unlockRecipes());
        visibilityListener.refreshAll();
        chunkGuardListener.checkLoadedChunks();
        // A config.yml that can't be read may say "enabled: false" - nothing is sent then.
        telemetry.configure(loadedConfig.isPresent() && config.getBoolean("telemetry.enabled", true));
        return recipeKeys.size();
    }

    public Messages messages() {
        return messages;
    }

    public LightVisibilityListener visibilityListener() {
        return visibilityListener;
    }

    @Override
    public void onDisable() {
        if (telemetry != null) {
            telemetry.stop();
        }
        LightBlockRecipes.unregisterAll(this);
        if (!getServer().isStopping()) {
            LightBlockRecipes.sendToPlayers(getServer());
        }
        LightBlockMarker.unregisterAll();
    }
}
