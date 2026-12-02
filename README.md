# Christmas Features 1.6.0 — Paper/Purpur 1.21.10

Vánoční atmosféra, náhodně rozmístěné dárky, Grinchovo NPC, kosmetické efekty a trvalé sněžení pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **Náhodné dárky po světě:** balíčky se automaticky objevují poblíž online hráčů napříč světy. Umísťují se na skutečný povrch bloků, nikoli do vzduchu.
- **Dárky v jeskyních:** část balíčků se může vygenerovat pod zemí, pokud je nalezen pevný povrch a volné místo nad ním.
- **Sběr bez běžného dropu:** dárek je vykreslen jako ItemDisplay, takže jej standardní čištění vyhozených předmětů, například ClearLag, nemaže jako obyčejný Item. Při přiblížení se přidá do inventáře.
- **Ochrana oblastí:** volitelné integrace WorldGuard a Residence brání spawnu v chráněných oblastech a ověřují oprávnění při sběru.
- **Grinch NPC a menu:** Grinch informuje hráče o náhodných dárcích, kosmetice a trailech.
- **Vánoční traily:** 7 běžných a 10 VIP efektů; částice se vykreslují na serveru, bez OptiFine a klientských modů.
- **Trvalé sněžení:** vizuální vločky pro online hráče ve všech světech a biomech. Samotný efekt nemění terén.
- **Zimní svět:** volitelně upravuje biomy ve vybraných světech; pokud biomy spravuje ChristmasSeason, vlastní úpravy se automaticky nepoužijí.
- **Integrace:** PlaceholderAPI, DeluxeMenus, TrailStudio a LuckPerms jsou volitelné.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21**
- WorldGuard a Residence jsou volitelné; pokud jsou přítomné, plugin je použije pro kontrolu chráněných oblastí.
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

V plugins/ChristmasFeatures/config.yml:

- gifts.enabled: zapne nebo vypne náhodný spawn.
- gifts.spawn-interval-minutes: interval rozmísťování.
- gifts.spawn-per-cycle: počet nových dárků v jednom cyklu.
- gifts.max-active-per-world: limit dárků na svět.
- gifts.spawn-radius: vzdálenost od online hráčů.
- gifts.cave-chance: pravděpodobnost pokusu o spawn pod zemí.
- gifts.cave-min-depth a gifts.cave-max-depth: hloubka hledání jeskynních míst.
- gifts.pickup-radius: vzdálenost automatického sběru.
- gifts.max-age-hours: životnost nevyzvednutého dárku.

Plugin nevynucuje načítání ani generování vzdálených chunků. Dárky se proto objevují v již načtené oblasti v okolí hráčů. Pokud v oblasti není bezpečný terén nebo je místo chráněné, pokus o spawn se přeskočí.

## Resource pack

Dárek používá PAPER a CustomModelData 12022. Model i textura jsou v namespace christmasfeatures. U vanilla definice papíru se zachovává fallback na původní model. Před nasazením je nutné resource pack sloučit s finálním packem ItemsAdder a ostatních pluginů; návod a kontrolní skript jsou v docs/ASSET_COMPATIBILITY.md.

## Prefix a barvy

Výchozí prefix zpráv:

    <#FFFFFF>Vánoce &8•

Plugin podporuje hex zápis MiniMessage i Birdflop/RGBirdflop.

## Oprávnění

- christmas.admin – správa dárků, NPC, reload a zimní systém; ve výchozím stavu OP.
- christmas.cosmetics.vip – přístup k VIP trailům; ve výchozím stavu vypnuto.

Před každou aktualizací vytvoř zálohu světa a složky pluginu.
