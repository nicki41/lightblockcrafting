<img src="assets/logo.svg" alt="LightBlockCrafting" width="96" align="right">

# LightBlockCrafting

[![Build](https://github.com/nicki41/lightblockcrafting/actions/workflows/build.yml/badge.svg)](https://github.com/nicki41/lightblockcrafting/actions/workflows/build.yml)
[![License](https://img.shields.io/badge/license-GPL--3.0-blue.svg)](LICENSE)
[![Modrinth](https://img.shields.io/badge/Modrinth-lightblockcrafting-00AF5C)](https://modrinth.com/plugin/lightblockcrafting)

LightBlockCrafting makes Minecraft's light blocks a part of survival. You craft
them in 15 brightness levels, place them like any other block, see where they
are while you hold one, and get them back when you break them. Players need no
mod and no resource pack.

## What it does

In Minecraft a light block can only be had in creative mode or with commands, is
invisible and cannot be broken in survival. With this plugin:

- **Crafting:** a recipe for each level from 1 to 15, at the crafting table and
  in the recipe book.
- **Seeing:** the block itself stays invisible, so it does not spoil your build.
  While you hold a light block, a number floats in each one around you and shows
  its level. A right click shows it, too.
- **Breaking:** one hit, with anything or nothing in your hand, and the light
  block drops.
- **Protection:** claims, regions and spawn protection count for light blocks as
  for any other block.
- **Limit:** if you want, only so many light blocks per chunk.

All texts are in English and German and can be changed.

## Requirements

| | Supported versions |
|---|---|
| Paper, Purpur or another server built on Paper | 1.19.4 - 1.21.11, 26.1 - 26.3, one jar for all of them |
| Java | the one your server needs |

Tried with a player on Paper 1.19.4, 1.21.11 and 26.1.2; on 26.3 only starting
and the commands in the console. Spigot, CraftBukkit and Folia are not
supported.

## Installation

1. Put the jar from [Modrinth](https://modrinth.com/plugin/lightblockcrafting)
   or the [releases](https://github.com/nicki41/lightblockcrafting/releases)
   into `plugins/` and restart the server.
2. Craft a light block.

There is nothing to set up. For German texts set `language: de` in
`plugins/LightBlockCrafting/config.yml` and run `/lightblock reload`. After an
update, new settings are added to your file; your own values stay as they are.

## Recipes

| Level | Ingredients |
|---|---|
| 1 - 8 | 1 glass and as many glowstone dust as the level: 5 dust for level 5 |
| 9 - 15 | 1 glass and glowstone, seven less than the level: 2 glowstone for level 9, 8 for level 15 |

The order in the crafting table does not matter. The level is fixed once the
block is crafted. Level 0 gives no light and has no recipe.

## Commands

| Command | What it does |
|---|---|
| `/lightblock numbers` | Shows you the numbers all the time, or again only while you hold a light block |
| `/lightblock give <level> [player] [amount]` | Gives light blocks of level 0 to 15 |
| `/lightblock repair [radius]` | Gives light blocks around you their number back and makes them breakable, also those placed with WorldEdit; 16 blocks, 48 at most |
| `/lightblock reload` | Reads the settings and texts again |

`/lightblocks` works, too.

## Permissions

| Permission | Default | Allows |
|---|---|---|
| `lightblockcrafting.craft` | everyone | Crafting light blocks |
| `lightblockcrafting.numbers` | everyone | `/lightblock numbers` |
| `lightblockcrafting.admin` | operators | `/lightblock give`, `repair` and `reload` |
| `lightblockcrafting.bypass-limit` | operators | Placing more light blocks per chunk than the limit |

## Settings

In `plugins/LightBlockCrafting/config.yml`:

| Setting | Default | Meaning |
|---|---|---|
| `language` | `en` | `en`, `de`, or a file of your own in `lang/` |
| `crafting.enabled` | `true` | `false` removes the recipes |
| `crafting.base-ingredient` | `GLASS` | The one item in every recipe |
| `crafting.low-level-ingredient` | `GLOWSTONE_DUST` | For the levels 1 to 8 |
| `crafting.high-level-ingredient` | `GLOWSTONE` | For the levels 9 to 15 |
| `crafting.result-amount` | `1` | How many light blocks one craft gives, up to 64 |
| `crafting.unlock-recipes` | `true` | The recipes are in the recipe book from the start |
| `level-number.show` | `holding` | Who sees the numbers: `holding`, `always` (everybody) or `never` |
| `limits.max-per-chunk` | `0` | The most light blocks a player can place in one chunk; `0`: no limit |

## Good to know

- In creative mode a broken light block drops nothing, and an explosion removes
  light blocks without a drop.
- A block, lava or sand that takes the place of a light block gives the light
  block back as an item.
- Light blocks can stand in water.
- Before Minecraft 1.20.1 players see changed recipes only after they join
  again.

## Usage statistics

LightBlockCrafting reports anonymous usage statistics every 30 to 45 minutes: a
random installation id, the versions of the plugin, Minecraft and Java, and the
number of online and maximum players. No names, no chat, no addresses, no list
of plugins. `telemetry.enabled: false` in the `config.yml` switches it off
completely.
The totals are [public](https://telemetry.0nicki.de/?plugin=lightblockcrafting).

## Support

Bugs and ideas: [issues](https://github.com/nicki41/lightblockcrafting/issues).
What is new: [changelog](CHANGELOG.md).

## Building

```bash
./gradlew build   # build/libs/LightBlockCrafting-<version>.jar
```

Gradle downloads the Java version it needs. The build also checks the jar
against the oldest and the newest supported version of Paper.

## License

[GNU GPL v3.0](LICENSE).
