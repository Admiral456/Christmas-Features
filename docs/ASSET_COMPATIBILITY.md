# Kompatibilita resource packu

## Christmas Features 1.6.1

Christmas Features nyní používá nativní dárkový předmět CHEST z pluginu ChristmasGift. Pro jeho zobrazení ani otevření není potřeba vlastní model, CustomModelData ani samostatný resource pack.

Proto tato verze:

- neobsahuje vlastní vanilla model override;
- nepřepisuje assets/minecraft/items/chest.json ani jiné soubory v namespace minecraft;
- nevytváří druhý resource pack, který by hráči museli stahovat;
- nemění ani nepřebaluje resource pack ItemsAdder, ModelEngine, BetterHUD nebo jiného pluginu.

Stávající serverový pack ponech beze změny. ChristmasGift nadále odpovídá za dárkový předmět, jeho otevření, ruletu a loot.

## Bezpečnostní kontrola

scripts/resourcepack_guard.py kontroluje strukturu manifestu a cesty assetů. V přísném režimu odmítne jakýkoli soubor v assets/minecraft/; pluginové assety mohou být pouze ve vlastním namespace assets/christmasfeatures/. Pokud by se v budoucnu přidaly vlastní textury či modely, musí mít samostatné cesty a nesmí kolidovat s existujícími soubory serverového packu.

Kontroly spusť příkazy:

    python scripts/resourcepack_guard.py validate resourcepack
    python scripts/check_item_contract.py
    python -m unittest discover -s scripts/tests -v

Kontrola repozitáře dokládá, že Christmas Features nepřepisuje vanilla cesty. Neprokazuje obsah ani vizuální výsledek aktuálně nasazeného ItemsAdder packu; ten zůstává vlastnictvím serveru a ověřuje se na testovací kopii serveru s reálným exportem.
