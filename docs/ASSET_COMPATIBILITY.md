# Resource pack a ItemsAdder — Christmas Features 1.6.3

Cíl: Paper/Purpur 1.21.10, Java 21. Samostatný resource pack používá pack format **69** (Minecraft 1.21.9–1.21.10).

## Co balíček skutečně obsahuje

Pluginový pack má vlastní namespace:

- `assets/christmasfeatures/models/item/christmas_ornament.json`
- `assets/christmasfeatures/textures/item/christmas_ornament.png`

Jediný cílený vanilla override je:

- `assets/minecraft/items/amethyst_shard.json`

Ten přidává CustomModelData **12023** pro vánoční ozdobu a zachovává vanilla amethyst shard jako fallback. Dárky nepoužívají vlastní model, PAPER ani CustomModelData; zobrazují autentický předmět ChristmasGift.

## ItemsAdder — správná cesta

Instalační balíček obsahuje připravený overlay se strukturou:

```
ItemsAdder/
└── contents/
    └── christmasfeatures/
        └── resourcepack/
            └── assets/
                ├── minecraft/
                │   └── items/
                │       └── amethyst_shard.json
                └── christmasfeatures/
                    ├── models/
                    │   └── item/
                    │       └── christmas_ornament.json
                    └── textures/
                        └── item/
                            └── christmas_ornament.png
```

Zkopíruj složku `christmasfeatures` z balíčku do:

```
plugins/ItemsAdder/contents/christmasfeatures/
```

Potom spusť `/iazip` a použij svůj obvyklý způsob hostování resource packu ItemsAdder. **Nepřidávej vlastní `pack.mcmeta`** do ItemsAdder overlay; ItemsAdder finální metadata sestavuje sám. Nevkládej složku do `contents/contents/`.

Tato cesta odpovídá ItemsAdder content layoutu typu 2 (`contents/<namespace>/resourcepack/assets`). Build navíc porovnává soubory overlay proti zdrojovým assetům pomocí SHA-256 a ověřuje, že ve složce není cizí `pack.mcmeta`.

## Důležité upozornění ke kolizím

Overlay upravuje `assets/minecraft/items/amethyst_shard.json`. Pokud jiný ItemsAdder obsah nebo jiný plugin také mění definici amethyst shard, může dojít ke konfliktu. V takovém případě je nutné sloučit existující `range_dispatch` nebo nastavit odpovídající prioritu obsahu a následně otestovat výsledný pack. ChristmasFeatures nemá k dispozici export tvého aktuálního ItemsAdder packu, takže nemůže automaticky potvrdit, že na serveru žádná taková kolize není.

## Samostatný resource pack

ZIP `ChristmasFeatures-ResourcePack-1.21.10.zip` je kompletní malý doplněk pro ruční sloučení s již existujícím serverovým packem bez ItemsAdder. Pro jeho sloučení slouží:

```bash
python scripts/resourcepack_guard.py validate resourcepack
python scripts/resourcepack_guard.py merge --base ./server-pack-copy.zip --addon ./resourcepack --dry-run
python scripts/resourcepack_guard.py merge --base ./server-pack-copy.zip --addon ./resourcepack --output ./dist/ChristmasFeatures-Merged-1.21.10.zip
```

Nástroj pracuje pouze s kopií a novým výstupem. Při duplicitním CustomModelData nebo neznámé kolizi skončí chybou a vstupní soubory nepřepíše.

## Kontroly v CI

```bash
python scripts/resourcepack_guard.py validate resourcepack
python scripts/check_item_contract.py
python -m unittest discover -s scripts/tests -v
```

CI ověřuje JSON, pack format 69, odkazy na modely/textury, integritu PNG, vazbu CustomModelData 12023 a přesnou kopii ItemsAdder overlay. Neověří případné kolize s cizím obsahem, který existuje jen na tvém serveru.
