# Christmas Features 1.6.1 — Paper/Purpur 1.21.10

Vánoční atmosféra, hledání dárků po světě, Grinchovo NPC, kosmetické efekty a trvalé sněžení pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **Dárky po světě:** při prvním načtení každého chunku se provede jeden náhodný hod s 5% šancí na dárek. Dárky se objevují napříč světy, vždy přímo na bezpečném povrchu bloku.
- **Dárky v jeskyních:** U přibližně čtvrtiny pokusů o umístění se nejprve hledá vhodné místo pod povrchem; když se bezpečné místo nenajde, použije se povrch. Dárek se objeví jen na pevné podlaze s volným prostorem nad sebou.
- **Odměny z ChristmasGift:** nalezený balíček je pouze světový ukazatel. Při sebrání plugin zavolá ChristmasGift a hráč dostane jeho skutečnou dárkovou truhlu. Pravým tlačítkem spustí původní ruletu a loot.
- **Ochrana oblastí:** volitelné integrace WorldGuard a Residence brání spawnu v chráněných oblastech a ověřují oprávnění při sběru.
- **Grinch NPC a menu:** Grinch informuje hráče o náhodných dárcích, kosmetice a trailech.
- **Vánoční traily:** 7 běžných a 10 VIP efektů; částice se vykreslují na serveru, bez OptiFine a klientských modů.
- **Trvalé sněžení:** vizuální vločky pro online hráče ve všech světech a biomech. Samotný efekt nemění terén.
- **Zimní svět:** volitelně upravuje biomy ve vybraných světech; pokud biomy spravuje ChristmasSeason, vlastní úpravy se automaticky nepoužijí.
- **Integrace:** PlaceholderAPI, DeluxeMenus, TrailStudio a LuckPerms jsou volitelné.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21 nebo novější**
- **ChristmasGift 1.4.0** – zajišťuje skutečné dárkové truhly, ruletu a loot. Bez něj se automatické dárky nespustí.
- WorldGuard a Residence jsou volitelné; pokud jsou přítomné, plugin je použije pro kontrolu chráněných oblastí.
- DeluxeMenus a PlaceholderAPI jsou volitelné pro externí nabídku trailů a placeholdery.

## Sestavení

    mvn clean verify

GitHub Actions ověřuje namespaced item model, PNG, testy, sestavení a start pluginu na čistém Paper 1.21.10.

## Instalace

1. Vytvoř zálohu serveru a složky pluginu.
2. Vlož ChristmasFeatures-1.21.10.jar do složky plugins/.
3. Restartuj server.
4. Zkontroluj plugins/ChristmasFeatures/config.yml.
5. Rozbal `ItemsAdder/ChristmasFeatures-ItemsAdder-1.21.10.zip` přímo do `plugins/ItemsAdder/`.
6. Ověř, že vznikla cesta `plugins/ItemsAdder/contents/christmasfeatures/`.
7. Spusť `/iacleancache items` a `/iazip`. Ostatní obsah ItemsAdderu ponech beze změny.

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

Časované soutěže, hledání ozdob a event HUD jsou odstraněné. Zůstává samostatné hledání dárků s jedním 5% hodem na každý nově načtený chunk.

## Nastavení dárků

V plugins/ChristmasFeatures/config.yml:

- gifts.enabled: zapne nebo vypne náhodný spawn.
- gifts.chunk-spawn-chance: šance na dárek při prvním načtení chunku (výchozí 0.05 = 5 %).
- gifts.max-active-per-world: limit dárků na svět.
- gifts.cave-chance: pravděpodobnost pokusu o spawn pod zemí.
- gifts.cave-min-depth a gifts.cave-max-depth: hloubka hledání jeskynních míst.
- gifts.pickup-radius: vzdálenost automatického sběru.
- gifts.max-age-hours: životnost nevyzvednutého dárku.

Chunk se vyhodnotí pouze jednou; výsledek se uloží do persistentních dat chunku, takže opětovné načtení nezvyšuje šanci. Pokud je světový limit 24 dárků dosažen, chunk se zatím nevyhodnotí a zkusí se později. Plugin nevynucuje načítání ani generování vzdálených chunků. Nevhodný terén nebo chráněná oblast spawn zablokuje.

## Resource pack

Model dárku používá namespaced `item_model` `christmasfeatures:world_gift`. Všechny soubory jsou v namespace `christmasfeatures`; pack neobsahuje žádné soubory v `assets/minecraft/` a nepřepisuje vanilla definice. Pro server s ItemsAdder použij přiložený obsah, který ItemsAdder přidá do svého výsledného packu.

## Prefix a barvy

Výchozí prefix zpráv:

    <#F2142B>Vánoce &8•

Plugin podporuje hex zápis MiniMessage i Birdflop/RGBirdflop.

## Oprávnění

- christmas.admin – správa dárků, NPC, reload a zimní systém; ve výchozím stavu OP.
- christmas.cosmetics.vip – přístup k VIP trailům; ve výchozím stavu vypnuto.

Před každou aktualizací vytvoř zálohu světa a složky pluginu.
