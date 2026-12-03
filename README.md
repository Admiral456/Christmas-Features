# Christmas Features 1.6.1 — Paper/Purpur 1.21.10

Vánoční atmosféra, náhodně rozmístěné dárky, Grinchovo NPC, kosmetické efekty a trvalé sněžení pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **Náhodné dárky po světě:** při prvním načtení každého chunku proběhne jednorázový hod s pravděpodobností 5 %. Při úspěchu se objeví originální dárek z pluginu ChristmasGift.
- **Dárky v jeskyních:** úspěšný pokus může umístit dárek i pod zem, vždy na bezpečný povrch.
- **Původní loot ChristmasGift:** dárek je zobrazen jako ItemDisplay, aby jej běžné čištění dropů neodstranilo. Při přiblížení získáš originální předmět ChristmasGift; pravým tlačítkem spustíš jeho původní animaci, ruletu a loot.
- **Ochrana oblastí:** volitelné integrace WorldGuard a Residence brání spawnu v chráněných oblastech a ověřují oprávnění při sběru.
- **Grinch NPC a menu:** Grinch informuje hráče o náhodných dárcích, kosmetice a trailech.
- **Vánoční traily:** 7 běžných a 10 VIP efektů; částice se vykreslují na serveru, bez OptiFine a klientských modů.
- **Trvalé sněžení:** vizuální vločky pro online hráče ve všech světech a biomech. Samotný efekt nemění terén.
- **Zimní svět:** volitelně upravuje biomy ve vybraných světech; pokud biomy spravuje ChristmasSeason, vlastní úpravy se automaticky nepoužijí.
- **Integrace:** PlaceholderAPI, DeluxeMenus, TrailStudio a LuckPerms jsou volitelné.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21**
- **ChristmasGift** je nutný pro náhodné dárky a jejich odměny. WorldGuard a Residence jsou volitelné; pokud jsou přítomné, plugin je použije pro kontrolu chráněných oblastí.
- DeluxeMenus a PlaceholderAPI jsou volitelné pro externí nabídku trailů a placeholdery.

## Sestavení

    mvn clean verify

GitHub Actions ověřuje resource pack, vazbu CustomModelData, testy a start pluginu na čistém Paper 1.21.10.

## Instalace

1. Vytvoř zálohu serveru a složky pluginu.
2. Vlož ChristmasFeatures-1.21.10.jar do složky plugins/.
3. Restartuj server.
4. Zkontroluj plugins/ChristmasFeatures/config.yml.
5. Resource pack bezpečně sluč s hlavním serverovým packem nebo jej přidej do ItemsAdder obsahu podle dokumentace docs/ASSET_COMPATIBILITY.md.

## Příkazy

| Příkaz | Co provede |
|---|---|
| /vanoce pomoc | Zobrazí přehled příkazů |
| /vanoce stav | Ukáže stav dárků, sněžení, zimního světa a integrací |
| /vanoce darky spawn [počet] | Rozmístí dárky na bezpečná místa v okolí tvé pozice (1–40) |
| /vanoce darky schovat | Odstraní dárky z načtených chunků |
| /traily | Otevře nabídku vánočních trailů |
| /vanoce traily | Otevře stejnou nabídku |
| /vanoce stopa vybavit <effect-id> | Nasadí vybraný trail |
| /vanoce stopa nahled <effect-id> | Dočasně zobrazí trail |
| /vanoce stopa vypnout | Vypne právě používaný trail |
| /vanoce kosmetika | Otevře nabídku kosmetiky |
| /vanoce grinch otevrit | Otevře Grinchovo menu |
| /vanoce npc spawn | Vytvoří nebo přesune Grinche |
| /vanoce npc odstranit | Odstraní Grinch NPC z načtených částí světa |
| /vanoce zima aplikovat | Znovu zpracuje právě načtené chunky |
| /vanoce reload | Bezpečně znovu načte nastavení |

Soutěžní systém s časovačem, ozdobami a event HUD byl z aktivní verze odstraněn. Dárky zůstávají a objevují se samostatně během běžného hraní.

## Nastavení dárků

V souboru plugins/ChristmasFeatures/config.yml:

- gifts.enabled: zapne nebo vypne náhodné dárky.
- gifts.spawn-chance-percent: pravděpodobnost v procentech při prvním načtení chunku; výchozí hodnota je 5.0.
- gifts.max-active-per-world: bezpečnostní limit aktivních dárků v jednom světě.
- gifts.min-distance-between-gifts: nejmenší vzdálenost mezi dárky.
- gifts.cave-chance: pravděpodobnost pokusu o umístění pod zemí.
- gifts.cave-min-depth a gifts.cave-max-depth: hloubka hledání jeskynních míst.
- gifts.pickup-radius: vzdálenost automatického sběru.
- gifts.max-age-hours: životnost nevyzvednutého dárku.

Každý chunk dostane pouze jeden pravděpodobnostní hod. Neúspěšný hod se uzavře; při úspěšném hodu se uloží čekající stav a systém může při dalším načtení chunku znovu hledat bezpečné místo, aniž by znovu házel pravděpodobnost. Výsledek je uložen v datech chunku a přežije restart. Platí to i pro již existující chunky, které plugin poprvé uvidí po zapnutí. Plugin nevynucuje načítání ani generování vzdálených chunků.

## Resource pack

Originální dárek ChristmasGift je předmět CHEST a používá jeho vlastní rozpoznávací název i loot; není potřeba vlastní model ani přepis papíru. Doplňkový resource pack obsahuje pouze model vánoční ozdoby. Před nasazením jej bezpečně sluč s finálním packem ItemsAdder a ostatních pluginů podle docs/ASSET_COMPATIBILITY.md.

## Prefix a barvy

Výchozí prefix zpráv:

    <#FFFFFF>V<#F2F5FA>á<#E6EDF5>n<#FFFFFF>o<#EEF2F8>c<#FFFFFF>e &8•

Prefix používá bílou s jemnými ledově stříbrnými odlesky. Samostatná vánoční paleta pro další prvky značky zůstává červená, zelená, zlatá a sněhově bílá. Plugin podporuje hex zápis MiniMessage i Birdflop/RGBirdflop.

## Oprávnění

- christmas.admin – správa dárků, NPC, reload a zimní systém; ve výchozím stavu OP.
- christmas.cosmetics.vip – přístup k VIP trailům; ve výchozím stavu vypnuto.

Před každou aktualizací vytvoř zálohu světa a složky pluginu.
