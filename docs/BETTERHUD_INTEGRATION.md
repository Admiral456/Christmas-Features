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

1. Confirm BetterHud is enabled and the server is running Paper/Purpur 1.21.10.
2. Replace the old ChristmasFeatures JAR with the new build and perform a full server restart.
3. For an existing installation, make sure `hud.mode: BETTERHUD` is set in `plugins/ChristmasFeatures/config.yml`. The plugin does not overwrite an existing config.
4. Check that the three versioned files were created in `plugins/BetterHud/texts`, `plugins/BetterHud/layouts` and `plugins/BetterHud/huds`.
5. Check that `christmas_features_hud_v2` appears under `default-hud` in BetterHud's config. The old ChristmasFeatures HUD entry is migrated automatically; unrelated HUDs stay enabled.
6. ChristmasFeatures registers its custom placeholders before reloading BetterHud, so the HUD parser can resolve them while loading the files.
7. Rejoin and accept BetterHud's resource pack. The HUD is server-side, but its display still depends on the generated BetterHud resource pack being accepted by each client.

BetterHud 1.14.0 is the dependency/API version pinned by this project and explicitly lists Minecraft 1.21.9/1.21.10 support. Keep a release compatible with 1.21.10. If the BetterHud API reload or registration fails, ChristmasFeatures uses `hud.fallback-mode` (BOSSBAR by default).

## Configuration

```yaml
hud:
  mode: BETTERHUD
  fallback-mode: BOSSBAR
```

Set `fallback-mode: SIDEBAR` only if no other plugin owns the scoreboard sidebar. You can set `mode: SIDEBAR` or `mode: BOSSBAR` to use the built-in HUD instead of BetterHud.
