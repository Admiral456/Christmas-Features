# BetterHud integration

ChristmasFeatures has an optional direct integration with BetterHud. It registers live placeholders through BetterHud's Java API and exposes matching event/chatgame values through PlaceholderAPI (for example `%christmas_event_active%`):

- `[christmas_event_active]`, `[christmas_event_name]`, `[christmas_event_score]`, `[christmas_event_time]`
- `[christmas_chatgame_active]`, `[christmas_chatgame_question]`, `[christmas_chatgame_time]`

## PlaceholderAPI identifiers

ChristmasFeatures registers the `christmas` expansion when PlaceholderAPI is enabled. These placeholders are available to other plugins that parse PlaceholderAPI:

| Placeholder | Result |
|---|---|
| `%christmas_tag%` | The player's equipped Christmas chat tag |
| `%christmas_event_active%` | `true` or `false` |
| `%christmas_event_name%` | Current event name, or empty when no event is active |
| `%christmas_event_score%` | Current player's event score |
| `%christmas_event_time%` | Remaining event time in `mm:ss` |
| `%christmas_chatgame_active%` | `true` or `false` |
| `%christmas_chatgame_question%` | Current ChatGame question |
| `%christmas_chatgame_time%` | Remaining ChatGame time in `mm:ss` |

The square-bracket placeholders used in the bundled ChristmasFeatures HUD (for example `[christmas_event_name]`) are registered directly through BetterHud's Java API. They are separate from the percent-delimited PlaceholderAPI expansion above.

## Safe upgrade behavior

The integration installs versioned files (`christmas-font-v2.yml`, `christmas-layout-v2.yml`, `christmas-hud-v2.yml`) only when those files do not already exist. Existing layout and text files are never edited or overwritten by ChristmasFeatures.

To activate the HUD, the integration may make one narrow change to BetterHud's `config.yml`: remove only the previous ChristmasFeatures HUD ID (`christmas_features_hud`) from `default-hud` and add `christmas_features_hud_v2`. Before writing, it validates the complete YAML and creates a timestamped backup next to the original file (for example `config.yml.christmasfeatures-....bak`). The updated file is written through a temporary file and atomic replacement where supported. Other HUD entries, comments and settings are retained.

If BetterHud's YAML is invalid, or the backup cannot be created, ChristmasFeatures does not modify the file and uses `hud.fallback-mode` instead.

## First startup after installing the updated ChristmasFeatures JAR

1. Confirm BetterHud 2.1.0-SNAPSHOT-448 (or a newer release explicitly compatible with 26.2) is enabled and the server is running Paper/Purpur 26.2.
2. Replace the old ChristmasFeatures JAR with the new build and perform a full server restart.
3. For an existing installation, make sure `hud.mode: BETTERHUD` is set in `plugins/ChristmasFeatures/config.yml`. The plugin does not overwrite an existing config.
4. Check that the three versioned files were created in `plugins/BetterHud/texts`, `plugins/BetterHud/layouts` and `plugins/BetterHud/huds`.
5. Check that `christmas_features_hud_v2` appears under `default-hud` in BetterHud's config. The old ChristmasFeatures HUD entry is migrated automatically; unrelated HUDs stay enabled.
6. ChristmasFeatures registers its custom placeholders before reloading BetterHud, so the HUD parser can resolve them while loading the files.
7. Rejoin and accept BetterHud's resource pack. The HUD is server-side, but its display still depends on the generated BetterHud resource pack being accepted by each client.

ChristmasFeatures 1.5.4 compiles against BetterHud Bukkit API 2.0.0. The BetterHud 1.14.x line targets the older 1.21.x generation and must not be assumed compatible with Paper 26.2. Use a BetterHud 2.x build that explicitly lists 26.2 support (the verified 2.1.0-SNAPSHOT-448 does). The bridge is optional: if its API, configuration migration or reload fails, ChristmasFeatures disables the integration and switches to `hud.fallback-mode` (BOSSBAR by default).

## Configuration

```yaml
hud:
  mode: BETTERHUD
  fallback-mode: BOSSBAR
```

Set `fallback-mode: SIDEBAR` only if no other plugin owns the scoreboard sidebar. You can set `mode: SIDEBAR` or `mode: BOSSBAR` to use the built-in HUD instead of BetterHud.
