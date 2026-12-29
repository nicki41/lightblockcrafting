<p align="center">
  <img src="assets/logo.svg" width="160" alt="LightBlockCrafting Logo">
</p>

<h1 align="center">LightBlockCrafting</h1>

<p align="center">
  Craftable, visible light blocks in 15 brightness levels &ndash; 100% vanilla- and survival-friendly.
</p>

## What does this plugin do?

Vanilla light blocks (`minecraft:light`) can't be crafted, are invisible, and can't be broken in
survival mode. This plugin makes them a normal part of the game:

- **Craftable in 15 levels** right at the crafting table, no command, no creative mode needed.
- **Always breakable** &ndash; hit the light block and it drops, no matter what you hold.
- **Level number on demand** &ndash; a floating number shows the block's level to players who hold a
  light block, just like vanilla's own indicator. `/lightblock numbers` keeps the numbers on without
  holding one, and a right click on a light block shows its level.
- **Works with protection plugins** &ndash; claims, regions and the spawn protection of the server
  apply to light blocks like to any other block.
- **No resource pack, no mod** &ndash; only vanilla Bukkit/Paper mechanics (Display & Interaction entities).
- **English and German** included, every text can be changed.

## Recipes

Every level has its own fixed recipe, always based on 1x glass. No way to adjust it afterwards.

| Level | Recipe |
|:-----:|--------|
| 1&ndash;8   | 1x Glass + *N*x Glowstone Dust (N = level) |
| 9&ndash;15  | 1x Glass + *N*x Glowstone Block (N = level &minus; 7) |

Level 0 is deliberately not craftable. All recipes fit in a normal 3x3 crafting grid and are
automatically unlocked in players' recipe books. The ingredients and the number of light blocks per
craft can be changed in the `config.yml`.

## Commands

| Command | What it does | Permission |
|---------|--------------|------------|
| `/lightblock numbers` | Always show the level numbers for yourself, or only while holding a light block | `lightblockcrafting.numbers` (everyone) |
| `/lightblock give <level 0-15> [player] [amount]` | Give light blocks | `lightblockcrafting.admin` (operators) |
| `/lightblock repair [radius]` | Make every light block around you visible and breakable again, also those placed by WorldEdit or by hand | `lightblockcrafting.admin` (operators) |
| `/lightblock reload` | Apply changes to the `config.yml` and the texts | `lightblockcrafting.admin` (operators) |

Two more permissions: `lightblockcrafting.craft` (everyone) allows crafting light blocks,
`lightblockcrafting.bypass-limit` (operators) ignores the limit per chunk.

## Configuration

`plugins/LightBlockCrafting/config.yml` explains every setting:

| Setting | Default | |
|---------|---------|---|
| `language` | `en` | `en`, `de`, or your own file in the `lang` folder |
| `crafting.enabled` | `true` | `false` removes the recipes |
| `crafting.base-ingredient`, `low-level-ingredient`, `high-level-ingredient` | glass, glowstone dust, glowstone | What light blocks are made of |
| `crafting.result-amount` | `1` | Light blocks per craft |
| `crafting.unlock-recipes` | `true` | Show the recipes in the recipe book from the start |
| `level-number.show` | `holding` | Who sees the numbers: `holding`, `always` or `never` |
| `limits.max-per-chunk` | `0` | The most light blocks a player can place in one chunk, `0` for no limit |
| `telemetry.enabled` | `true` | Anonymous usage statistics, see below |

After an update, new settings are added to your existing files. Your own values stay as they are.

## Supported versions

A single build works unmodified on any **Paper-based** server (Paper, Purpur, Pufferfish, &hellip;)
from **1.19.4 to 26.3**. Every build is checked against the server API of the oldest and the newest
version.

## Usage statistics

The plugin reports anonymous usage statistics every 30 to 45 minutes: a random installation id, the
versions of the plugin, Minecraft and Java, and the number of online and maximum players. Nothing in
it identifies your server. `telemetry.enabled: false` in the `config.yml` switches it off completely.

## Build

Only an internet connection is needed for the first build (Gradle downloads the matching Java
toolchain automatically).

```
./gradlew build
```

The finished plugin ends up at `build/libs/LightBlockCrafting-<version>.jar` and belongs in the
`plugins` folder of a Paper server.

## License

[GPL-3.0](LICENSE)
