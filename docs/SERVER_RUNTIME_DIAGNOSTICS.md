# Server runtime diagnostics

This document covers the third-party server issues reported alongside ChristmasFeatures. It intentionally does not change or overwrite any third-party plugin configuration.

## Memory pressure and possible OutOfMemoryError

The supplied `latest (4).log` ends at 21:41:58 and contains FAWE high-memory warnings and Spark world-statistics timeouts. It does not contain an `OutOfMemoryError` or enough allocation data to identify the plugin responsible. A FAWE warning is evidence of memory pressure, not proof that FAWE owns the retained heap.

Collect comparable measurements on the server console:

1. After a clean restart and before players join or any large WorldEdit/FAWE operation, run `/spark health show --memory`, `/spark gc`, and `/spark heapsummary`.
2. Leave the server idle for several minutes, then run `/spark health show --memory` and `/spark heapsummary` again.
3. Repeat after normal gameplay, and separately after a controlled FAWE operation. Compare the largest retained classes and instance counts between snapshots.
4. To identify high allocation churn, optionally run `/spark profiler start --alloc --timeout 60` and inspect the resulting profile. This is different from a retained-heap snapshot.
5. If the summary is insufficient and disk space allows, capture `/spark heapdump --compress gzip`. A full heap dump can be large; do not generate it repeatedly on a nearly full disk.

Use a separate test copy of the server for plugin isolation. Stop the server before moving plugin JARs, preserve the world and plugin data, and add suspected plugins back in small groups. Do not use PlugManX to unload core plugins or infer a leak from one startup warning.

The most relevant suspects cannot be distinguished from the supplied startup log alone: FAWE, world/chunk conversion in ChristmasSeason, ModelEngine asset loading, and other plugins can all contribute to the total heap. ChristmasFeatures limits its event collectibles, trail interval, and chunk work, but those limits do not establish that it is the source of the reported memory pressure.

Spark command reference: https://spark.lucko.me/docs/Command-Usage

## ItemsAdder resource-pack address

The uploaded log reports ItemsAdder 4.0.18 selecting `127.0.1.1` and the game port `32040` as defaults. A loopback address is not a public address that remote players can use.

ItemsAdder 4.0.17+ supports Simple Self Host. For 4.0.18, prefer its automatic address detection if your hosting provider supports it:

```yaml
hosting:
  simple_self_host:
    enabled: true
    server_address: auto
```

After changing the file, restart the server and run `/iazip`. Check the generated pack URL in the console and make sure it is reachable from outside the hosting machine. If your host requires manual self-hosting instead, use the public address and the additional resource-pack port allocated by the host; do not use `127.0.0.1`, `127.0.1.1`, or the Minecraft game port for that purpose.

Official guide: https://wiki.itemsadder.com/plugin-usage/plugin-configuration/resourcepack-hosting/simple-self-host/

## Optional integrations reported as missing

These messages belong to the third-party plugins, not to ChristmasFeatures:

- **Vault:** MCCinema and MythicDungeons report that the Vault API is absent. Vault is only an API bridge; plugins that need balances also need an economy provider. Choose a Vault/VaultUnlocked-compatible bridge and an economy provider that support the exact server version.
- **Citizens and EffectLib:** MythicDungeons reports that these hooks are unavailable. Install compatible releases only if the corresponding dungeon integrations are needed. MythicMobs and PlaceholderAPI hooks were detected in the supplied log.
- **ItemsAdder address:** see the resource-pack hosting section above.

Missing optional hooks do not explain an OutOfMemoryError by themselves. Check each integration after adding the relevant dependency and restarting the server.
