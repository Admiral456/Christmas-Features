# Christmas NPC models – ModelEngine + MythicMobs

This integration uses the supplied Grinch and Yeti Blockbench models with ModelEngine 4 and MythicMobs. It does not use FancyNpcs.

## Models

| Model ID | Model | Animations |
|---|---|---|
| grinch | Grinch | idle (loop), greet (one-shot) |
| yeti | Yeti | idle (loop), roar (one-shot) |

## Install

1. Back up plugins/ModelEngine/ and plugins/MythicMobs/.
2. Copy the Grinch and Yeti blueprints into plugins/ModelEngine/blueprints/.
3. Copy the Grinch and Yeti definitions into plugins/MythicMobs/Mobs/Christmas/.
4. Copy the Yeti random-spawn configuration into plugins/MythicMobs/RandomSpawns/ only if you want the Yeti to spawn naturally.
5. In plugins/MythicMobs/config/config-spawning.yml, enable GenerateSpawnPoints: true. Do not replace the rest of that file.
6. Run /meg reload, then /mm reload. Check the console for model import errors.
7. Players must receive and accept ModelEngine's generated resource pack. ModelEngine generates the pack but does not distribute it automatically.

## Grinch – spawn NPC

Stand exactly where you want the Grinch and run:

~~~text
/christmas npc spawn
~~~

When MythicMobs is enabled, ChristmasFeatures uses the official MythicMobs Bukkit API to spawn the internal mob ID `ChristmasGrinch` exactly at the invoking player's location. If ModelEngine is enabled and the mob definition references the imported blueprint, the 3D model is displayed. The returned Bukkit entity is tagged by ChristmasFeatures; right-clicking it opens the same ChristmasFeatures GUI directly, without requiring an extra MythicMobs `~onInteract` skill or a command-dispatch permission.

If MythicMobs is unavailable, the configured mob is missing, or the API spawn fails, ChristmasFeatures creates its own persistent, protected, clickable NPC. Both the MythicMobs and native versions use the same menu and protection logic. On startup and chunk load, 1.5.6+ also identifies Grinch mobs spawned by older versions using MythicMobs' active-mob type and migrates them to the new persistent marker. This prevents a second Grinch being created after upgrading from the former command-based spawn path. Running `/christmas npc spawn` again moves the existing loaded Grinch instead of creating duplicates. Use `/christmas npc remove` to remove marked Grinch NPCs in currently loaded chunks; the command never force-loads chunks.

The GUI contains:
- Hledání vánočních dárků: starts the global gift hunt, shows its configuration and whether the Aurora reward is unlocked.
- Vánoční ChatGames: starts a question round and displays normal/VIP reward information.
- Vánoční tagy and Trail effects: opens the built-in cosmetic selectors.
- Grinchovy úkoly: optional command handoff to an external quest plugin.

## Open the trail selector from MythicMobs

The Grinch NPC managed by ChristmasFeatures already opens the built-in Grinch GUI. In that GUI, the **Vánoční traily** item opens the registered DeluxeMenus menu `christmas_trails` when DeluxeMenus is installed. Do not add a second direct-open skill to the managed `ChristmasGrinch` entity, otherwise two inventories may open from one click.

For a separate MythicMobs NPC that should open the trail menu directly, add this skill to that mob definition:

~~~yaml
Skills:
  - command{c="christmas trail open";asTarget=true} @trigger ~onInteract
~~~

This runs the public `/christmas trail open` command as the player who interacted with the NPC. ChristmasFeatures opens the DeluxeMenus menu through the console (and falls back to its built-in selector if needed); no OP grant or `deluxemenus.open.others` permission is needed. Install and register the menu first using [the DeluxeMenus guide](../integrations/DeluxeMenus/README.md). Grant players `deluxemenus.guimenu.christmas_trails`; VIP effects additionally require `christmas.cosmetics.vip`.


The default hooks are:

~~~yaml
grinch:
  menu:
    tags-command: "christmas cosmetics %player% tag"
    quests-command: ""
    gift-start-cooldown-seconds: 1800
    chatgame-start-cooldown-seconds: 1200
    trails-command: "dm open christmas_trails %player%"
~~~

## Yeti – mountains

The supported optional random-spawn configuration is for the Yeti only:
- snowy slopes, frozen/jagged peaks and groves;
- a low spawn chance per generated spawn point;
- a cooldown and radius cap to avoid repeated nearby spawns.

To test manually:

~~~text
/mm m spawn ChristmasYeti
~~~

The random-spawn configuration uses the world name world; change it if your overworld is named differently. MythicMobs ADD random spawns are additive to vanilla spawns and require GenerateSpawnPoints: true.

## Frost Emperor removed

The Frost Emperor winter boss is no longer part of the ChristmasFeatures setup. If an earlier model bundle was already installed on the server, remove its ChristmasFrostEmperor mob definition from plugins/MythicMobs/Mobs/Christmas/ and its random-spawn entry from plugins/MythicMobs/RandomSpawns/ChristmasMountains.yml, then run /mm reload. If one is currently spawned, remove the live entity through MythicMobs before or during maintenance. This external MythicMobs data cannot be deleted by ChristmasFeatures itself.

## Preserve actual mountains

ChristmasFeatures can preserve the original mountain biome IDs while converting other biomes to SNOWY_PLAINS. The default `winter.preserve-biomes` list includes meadow, grove, snowy slopes, frozen/jagged/stony peaks and windswept mountain variants. This keeps the biome IDs required by the Yeti random-spawn filters instead of flattening the whole region to SNOWY_PLAINS.

## Chunk conversion markers and performance

ChristmasFeatures stores a versioned SHA-256 signature in each processed chunk's persistent data. It covers the target biome, the UUID of that chunk's world and the preserved biome list. The configured world list only controls which worlds are selected: changing it does not invalidate signatures in other worlds. During a reload, loaded chunks in newly unselected worlds have their markers cleared; chunks loaded later while unselected are cleared on load. This lets a world be selected again without needlessly reprocessing unchanged chunks. A normal `/christmas reload` queues only chunks whose own biome settings have changed; cosmetic, reward and ChatGames changes do not trigger another biome pass.

Old BYTE markers from previous plugin versions are treated as outdated once and converted to the new signature after a successful pass. When ChristmasSeason owns biome conversion, loaded and newly loaded configured chunks receive a separate external-owner marker. If the owner changes back to ChristmasFeatures, those chunks no longer appear up to date and are queued for conversion.

The worker processes at most four chunks per tick (default: one). Use `/christmas winter apply` only when you intentionally want to force all currently loaded chunks through the conversion again. It does not synchronously convert unloaded chunks.

If ChristmasSeason is enabled, it owns biome conversion and ChristmasFeatures does not overwrite its biomes; configure the corresponding exclusion list in ChristmasSeason separately. Do not copy the ChristmasFeatures setting into a different plugin unless that plugin supports the same key names.

Important: chunks that an older ChristmasFeatures version already converted have no stored snapshot of their original biome values. This update prevents future conversions from overwriting protected biomes, but cannot reconstruct biomes already lost. Restore those areas from a world backup or regenerate only the affected terrain after a separate backup and review.
