package net.lightblockcrafting.command;

import net.lightblockcrafting.LightBlockCraftingPlugin;
import net.lightblockcrafting.util.LightBlockItem;
import net.lightblockcrafting.util.LightBlockKeys;
import net.lightblockcrafting.util.LightBlockMarker;
import org.bukkit.Bukkit;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataContainer;
import org.bukkit.persistence.PersistentDataType;
import org.jetbrains.annotations.NotNull;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.OptionalInt;
import java.util.stream.IntStream;

/**
 * /lightblock give|numbers|repair|reload - see the help texts in the language files.
 */
public class LightBlockCommand implements CommandExecutor, TabCompleter {

    public static final String ADMIN_PERMISSION = "lightblockcrafting.admin";
    public static final String NUMBERS_PERMISSION = "lightblockcrafting.numbers";

    static final int MAX_AMOUNT = 36 * 64;
    static final int DEFAULT_RADIUS = 16;
    static final int MAX_RADIUS = 48;

    private final LightBlockCraftingPlugin plugin;

    public LightBlockCommand(LightBlockCraftingPlugin plugin) {
        this.plugin = plugin;
    }

    @Override
    public boolean onCommand(@NotNull CommandSender sender, @NotNull Command command, @NotNull String label, String[] args) {
        String action = args.length == 0 ? "" : args[0].toLowerCase(Locale.ROOT);
        switch (action) {
            case "give" -> ifAllowed(sender, ADMIN_PERMISSION, () -> give(sender, args));
            case "numbers" -> ifAllowed(sender, NUMBERS_PERMISSION, () -> numbers(sender));
            case "repair" -> ifAllowed(sender, ADMIN_PERMISSION, () -> repair(sender, args));
            case "reload" -> ifAllowed(sender, ADMIN_PERMISSION, () -> {
                plugin.reload();
                send(sender, "command.reloaded");
            });
            default -> help(sender);
        }
        return true;
    }

    private void help(CommandSender sender) {
        if (!sender.hasPermission(ADMIN_PERMISSION) && !sender.hasPermission(NUMBERS_PERMISSION)) {
            send(sender, "command.no-permission");
            return;
        }
        if (sender.hasPermission(NUMBERS_PERMISSION)) {
            send(sender, "command.help-numbers");
        }
        if (sender.hasPermission(ADMIN_PERMISSION)) {
            send(sender, "command.help-give");
            send(sender, "command.help-repair");
            send(sender, "command.help-reload");
        }
    }

    private void give(CommandSender sender, String[] args) {
        if (args.length < 2) {
            send(sender, "command.help-give");
            return;
        }
        OptionalInt level = parse(args[1], LightBlockItem.MIN_LEVEL, LightBlockItem.MAX_LEVEL);
        if (level.isEmpty()) {
            send(sender, "command.invalid-level");
            return;
        }

        Player target;
        if (args.length >= 3) {
            target = Bukkit.getPlayerExact(args[2]);
            if (target == null) {
                send(sender, "command.player-not-found", "player", args[2]);
                return;
            }
        } else if (sender instanceof Player player) {
            target = player;
        } else {
            send(sender, "command.specify-player");
            return;
        }

        OptionalInt amount = args.length >= 4 ? parse(args[3], 1, MAX_AMOUNT) : OptionalInt.of(1);
        if (amount.isEmpty()) {
            send(sender, "command.invalid-amount", "max", MAX_AMOUNT);
            return;
        }

        int dropped = give(target, level.getAsInt(), amount.getAsInt());
        send(sender, "command.given", "amount", amount.getAsInt(), "level", level.getAsInt(), "player", target.getName());
        if (dropped > 0) {
            send(sender, "command.dropped", "amount", dropped, "player", target.getName());
        }
    }

    /** Gives the light blocks; what does not fit is dropped at the player's feet. Returns the dropped amount. */
    static int give(Player target, int level, int amount) {
        ItemStack item = LightBlockItem.create(level);
        int dropped = 0;
        for (int remaining = amount; remaining > 0; ) {
            int size = Math.min(remaining, item.getMaxStackSize());
            remaining -= size;
            ItemStack stack = item.clone();
            stack.setAmount(size);
            for (ItemStack overflow : target.getInventory().addItem(stack).values()) {
                dropped += overflow.getAmount();
                target.getWorld().dropItem(target.getLocation(), overflow);
            }
        }
        return dropped;
    }

    private void numbers(CommandSender sender) {
        if (!(sender instanceof Player player)) {
            send(sender, "command.players-only");
            return;
        }
        switch (LightBlockMarker.visibility()) {
            case NEVER -> send(player, "numbers.disabled");
            case ALWAYS -> send(player, "numbers.always");
            case HOLDING -> {
                PersistentDataContainer data = player.getPersistentDataContainer();
                boolean on = !LightBlockMarker.hasNumbersSwitchedOn(player);
                if (on) {
                    data.set(LightBlockKeys.SHOW_NUMBERS, PersistentDataType.BYTE, (byte) 1);
                } else {
                    data.remove(LightBlockKeys.SHOW_NUMBERS);
                }
                plugin.visibilityListener().updatePlayer(player);
                send(player, on ? "numbers.shown" : "numbers.hidden");
            }
        }
    }

    /** Checks every light block around the player, also those without any marker. */
    private void repair(CommandSender sender, String[] args) {
        if (!(sender instanceof Player player)) {
            send(sender, "command.players-only");
            return;
        }
        OptionalInt radius = args.length >= 2 ? parse(args[1], 1, MAX_RADIUS) : OptionalInt.of(DEFAULT_RADIUS);
        if (radius.isEmpty()) {
            send(sender, "command.invalid-radius", "max", MAX_RADIUS);
            return;
        }
        int found = 0;
        int repaired = 0;
        for (Block block : lightBlocksAround(player.getLocation().getBlock(), radius.getAsInt())) {
            found++;
            if (LightBlockMarker.repair(block)) {
                repaired++;
            }
        }
        send(sender, "command.repaired", "found", found, "repaired", repaired);
    }

    private static List<Block> lightBlocksAround(Block center, int radius) {
        World world = center.getWorld();
        int minY = Math.max(world.getMinHeight(), center.getY() - radius);
        int maxY = Math.min(world.getMaxHeight() - 1, center.getY() + radius);
        List<Block> lights = new ArrayList<>();
        for (int x = center.getX() - radius; x <= center.getX() + radius; x++) {
            for (int z = center.getZ() - radius; z <= center.getZ() + radius; z++) {
                if (!world.isChunkLoaded(x >> 4, z >> 4)) {
                    continue;
                }
                for (int y = minY; y <= maxY; y++) {
                    Block block = world.getBlockAt(x, y, z);
                    if (block.getType() == Material.LIGHT) {
                        lights.add(block);
                    }
                }
            }
        }
        return lights;
    }

    private void ifAllowed(CommandSender sender, String permission, Runnable action) {
        if (sender.hasPermission(permission)) {
            action.run();
        } else {
            send(sender, "command.no-permission");
        }
    }

    private void send(CommandSender sender, String key, Object... placeholders) {
        sender.sendMessage(plugin.messages().get(key, placeholders));
    }

    static OptionalInt parse(String text, int min, int max) {
        try {
            int value = Integer.parseInt(text);
            return value < min || value > max ? OptionalInt.empty() : OptionalInt.of(value);
        } catch (NumberFormatException exception) {
            return OptionalInt.empty();
        }
    }

    @Override
    public @NotNull List<String> onTabComplete(@NotNull CommandSender sender, @NotNull Command command, @NotNull String alias, String[] args) {
        boolean admin = sender.hasPermission(ADMIN_PERMISSION);
        List<String> options = new ArrayList<>();
        if (args.length == 1) {
            if (admin) {
                options.addAll(List.of("give", "repair", "reload"));
            }
            if (sender.hasPermission(NUMBERS_PERMISSION)) {
                options.add("numbers");
            }
        } else if (admin && args[0].equalsIgnoreCase("give")) {
            switch (args.length) {
                case 2 -> IntStream.rangeClosed(LightBlockItem.MIN_LEVEL, LightBlockItem.MAX_LEVEL)
                        .mapToObj(String::valueOf).forEach(options::add);
                case 3 -> Bukkit.getOnlinePlayers().forEach(player -> options.add(player.getName()));
                case 4 -> options.addAll(List.of("1", "16", "64"));
                default -> { }
            }
        } else if (admin && args[0].equalsIgnoreCase("repair") && args.length == 2) {
            options.addAll(List.of("16", "32", "48"));
        }
        String typed = args.length == 0 ? "" : args[args.length - 1].toLowerCase(Locale.ROOT);
        options.removeIf(option -> !option.toLowerCase(Locale.ROOT).startsWith(typed));
        return options;
    }
}
