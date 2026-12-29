# Changelog

Format follows [Keep a Changelog](https://keepachangelog.com/), versions follow
[Semantic Versioning](https://semver.org/).

## [1.1.0] - 2026-12-29

Light blocks that behave like every other block, and a lot more to configure. Worlds, items and
configs of 1.0 keep working; run `/lightblock repair` once near old light blocks that could not be
broken.

### Added

- `/lightblock numbers`: see the level of all light blocks without holding one. Everyone can switch
  it on and off for themselves.
- `/lightblock repair [radius]`: makes light blocks around you visible and breakable that lost their
  click area, or were placed by WorldEdit or in creative mode.
- `/lightblock reload`, and an amount for `/lightblock give`.
- German, and language files for every text including the item name (`language` in the `config.yml`).
- Configurable recipes: ingredients, light blocks per craft, unlocking in the recipe book, or no
  recipes at all.
- `level-number.show`: show the level numbers to players holding a light block, to everyone, or to
  nobody.
- `limits.max-per-chunk`: a limit for light blocks per chunk.
- Permissions `lightblockcrafting.craft`, `lightblockcrafting.numbers` (both for everyone) and
  `lightblockcrafting.bypass-limit`.
- Light block items show the icon of their level instead of always level 15. Existing items are
  updated when a player joins or opens a container.
- Support for Minecraft 26.3.

### Fixed

- Light blocks placed at height 64 (sea level) or 4 could not be broken, and lost their marker after
  a restart.
- Breaking a light block also removed the click areas of the light blocks next to it, which could
  then no longer be broken.
- Players holding a light block could not break light blocks in survival mode.
- Light blocks in claims, protected regions and the spawn protection could be broken by anyone, also
  in adventure mode. A placement denied by a protection plugin left a floating marker behind.
- Placing another block, lava, or falling sand into a light block destroyed it. It drops now, and its
  marker goes with it.
- `/lightblock give` lost the items if the inventory was full. They are dropped at the player now.
- After a restart or `/reload`, the level numbers in the spawn area stayed hidden.
- After changing the world, the level numbers did not match what the player was holding.
- Breaking a light block in water removed the water.
- Reloading the plugin with a plugin manager failed because of duplicate recipes.
- A `config.yml` with a syntax error is reported and no longer switches the usage statistics on.
