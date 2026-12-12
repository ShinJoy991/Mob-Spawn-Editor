# Mob Spawn Editor

See and change how often every mob spawns, per biome and per category, in a screen inside the game. No datapacks, no guessing, and the changes are saved as simple rules on the server.

Made for modpack makers and server admins who add several mob mods and want to rebalance the mix.

- Minecraft 1.20.1, Forge 47.x, Java 17
- Required on the server, optional on the client (players without the mod can join and play normally)
- License: GNU GPL v3.0

## Features

- **Weights view.** Every mob's spawn weight per biome and category, its share of the pool, a 3D preview, and the rule that currently decides it. ALL tab, biome and mob search, sort by name or weight.
- **Edit one mob.** Slider, number or percent, Save, Undo, Redo, Discard. **Ban here** and **Ban all** for weight 0.
- **Batch by mod.** Multiply every mob of a mod in one biome or all biomes, with a real preview before applying. Select several mobs by hand.
- **Mods view.** Pick a mod and type the share of the pool you want for it.
- **Rules view.** List, edit and delete every saved rule.
- **Access control.** Required permission level, an editor list, and a singleplayer owner option.
- **Help view.** A searchable FAQ inside the game.

## Quick start

1. Install the mod on the server. Anyone who wants to edit also installs it on their client.
2. Join as an operator and press **N** (or run `/msec gui`).
3. Pick a biome, pick a mob, change the weight, press **Save**.

## Rules

Changes are saved as rules in `config/mob_spawn_editor/spawn_overrides.json`. Only one rule decides each mob, rules never add up, and a factor like x0.5 multiplies the base weight of the biome, not the current value.

Priority, strongest first: one mob in one biome, one mob in a biome tag, one mob in all biomes (this includes Ban all), a whole mod in one biome, a whole mod in a tag, a whole mod in all biomes, all mobs in one biome, all mobs in a tag, all mobs in all biomes. If two rules are equally strong, the later one in the file wins.

```json
{
  "format": 1,
  "rules": [
    { "scope": "*", "category": "monster", "mob": "minecraft:zombie", "weight": 0 },
    { "scope": "minecraft:desert", "category": "*", "mob": "@somemod", "multiplier": 0.5 },
    { "scope": "minecraft:plains", "category": "monster", "mob": "minecraft:zombie", "weight": 50 }
  ]
}
```

Each rule has a scope (`*`, a biome id, or a tag like `#minecraft:is_forest`), a category (`*` or `monster`, `creature`, `ambient`, `axolotls`, `underground_water_creature`, `water_creature`, `water_ambient`), a mob (`*`, `@modid` or `modid:mob`) and either a `weight` or a `multiplier`. Run `/mse reload` after editing the file by hand.

## Commands

| Command | What it does |
|---|---|
| `/mse help` | Lists the commands. |
| `/mse reload` | Reloads the rules file and `access.json`. |
| `/mse debug on` / `off` | Switches timing measurement on or off. |
| `/mse debug stats [reset]` | Shows the measured timing. |
| `/msec gui` | Opens the screen from chat (client). |

## Good to know

- Weights change the mix of mobs, not the total amount (the spawn cap decides that).
- Weight 0 only stops natural spawning, not spawners, eggs, commands, breeding or raids.
- Only natural spawn lists are shown. Structure spawn lists are not shown yet.
- A mod that changes spawn lists while the game runs can make the real result differ from the base shown here.

## Building from source

Requirements: JDK 17.

```
gradlew build
```

The jar is written to `build/libs/`. To start the game for development run `gradlew runClient`.

Optional: to load extra mods into development runs, create a `local.properties` file next to `build.gradle` with `devModsDir=<folder with mod jars>`. The file is ignored by git.

## Reporting problems

Open an issue at https://github.com/ShinJoy991/Mob-Spawn-Editor/issues. Please run `/mse debug on`, reproduce the problem, run `/mse debug stats`, and attach `latest.log`, your `spawn_overrides.json`, the numbers and your mod list.

## License

GNU General Public License v3.0. See the `LICENSE` file.
