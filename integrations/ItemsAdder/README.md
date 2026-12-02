# ItemsAdder – Vánoční dárek

Tento doplněk přidává vlastní model dárkové truhly pro Christmas Features. Je určen pro ItemsAdder 4.0.13+ a Minecraft 1.21.4+, tedy i pro server s ItemsAdder 4.0.16 a Purpurem 1.21.10.

## Struktura obsahu

Z instalačního ZIPu zkopíruj složku `contents/christmasfeatures` do:

```
plugins/ItemsAdder/contents/christmasfeatures/
```

V této složce musí zůstat:

- `configs/items.yml` – registrace itemu `christmasfeatures:world_gift`
- `resourcepack/assets/christmasfeatures/models/item/christmas_gift.json` – vlastní model
- `resourcepack/assets/christmasfeatures/textures/item/christmas_gift.png` – textura dárku

Poté na serveru spusť:

```
/iacleancache items
/iazip
```

Hráčům se dárková truhla vykreslí přes moderní namespaced `item_model` `christmasfeatures:world_gift`. Není potřeba přepisovat `assets/minecraft/items/chest.json`, používat globální CustomModelData ani nahrazovat stávající ItemsAdder resource pack.

## Aktualizace ze starší verze Christmas Features

Pokud už máš nainstalovaný předchozí ItemsAdder balíček Christmas Features, před rozbalením nové verze odstraň pouze jeho zastaralé soubory:

- `contents/christmasfeatures/resourcepack/assets/minecraft/items/paper.json`
- `contents/christmasfeatures/resourcepack/assets/minecraft/items/amethyst_shard.json`
- `contents/christmasfeatures/resourcepack/assets/christmasfeatures/models/item/christmas_ornament.json`
- `contents/christmasfeatures/resourcepack/assets/christmasfeatures/textures/item/christmas_ornament.png`

Jde o staré vánoční assety; nové dárky je už nepotřebují. Ostatní obsah a namespace jiných pluginů ponech beze změny. Potom rozbal nový ZIP a spusť znovu `/iacleancache items` a `/iazip`.

## Důležité

- Neodstraňuj ani nepřepisuj ostatní složky v `plugins/ItemsAdder/contents`.
- Nemaž ani nenahrazuj hlavní resource pack vygenerovaný ItemsAdderem.
- Pokud jiný plugin nebo obsah už používá přesně namespace `christmasfeatures` a item ID `world_gift`, zastav instalaci a nejprve ověř kolizi. Tento identifikátor je vyhrazený pro tento doplněk.
- Po vygenerování packu zkontroluj log ItemsAdderu a otestuj vzhled na klientovi 1.21.10.
