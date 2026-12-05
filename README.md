# Christmas Features 1.6.1 — Paper/Purpur 1.21.10

Vánoční atmosféra, vánoční ChatGames, Grinchovo NPC, kosmetické efekty a trvalé sněžení pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **Grinch NPC a menu:** Grinch informuje hráče o náhodných dárcích, kosmetice a trailech.
- **Vánoční ChatGames:** 50 původních otázek o českých vánočních tradicích, koledách, osobnostech a betlémech. Kola i vyhodnocení zajišťuje externí plugin ChatGames; vítěz získá jeden Diamond Key.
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
| /vanoce chat spustit / zastavit | Ručně spustí nebo ukončí ChatGame |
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

## ChatGames

ChristmasFeatures navazuje na původní integraci s externím pluginem **ChatGames**. Při načtení připraví hru `trivia` do `plugins/ChatGames/games/trivia.yml`; samotné spouštění kol, časovač a vyhodnocení odpovědí zůstává na pluginu ChatGames.

V `plugins/ChristmasFeatures/config.yml` upravíš:

- `chatgames.enabled` – automatické spouštění soutěže
- `chatgames.interval-minutes` – interval automatického kola v minutách
- `chatgames.minimum-players` – minimální počet hráčů
- `chatgames.duration-seconds` – délku na zodpovězení otázky
- `chatgames.reward-commands` – příkaz odměny; placeholdery `{player}` a `{key}`
- `chatgames.questions` – všech 50 původních dvojic `[otázka, odpověď]`

Výchozí banka je převzatá z původního JARu a zachovává původní české vánoční otázky i varianty správných odpovědí (například „zlaté prase“ pro „zlaté prasátko“). Výchozí odměnou je pouze jeden existující klíč ExcellentCrates `diamond_key`. Plugin žádný nový klíč nevytváří. Pokud už v `plugins/ChatGames/games/trivia.yml` existuje jiná hra, ChristmasFeatures ji před převzetím názvu `trivia` zazálohuje.

Správu manuálního spuštění a zastavení lze provést přes `/vanoce chat spustit` a `/vanoce chat zastavit`. Prefix zpráv se řídí existujícím `messages.prefix`.

ChristmasFeatures už negeneruje ani nesbírá dárky. Tuto funkci zajišťuje samostatný plugin.



## Prefix a barvy

Výchozí prefix zpráv:

    <#FFFFFF>Vánoce &8•

Plugin podporuje hex zápis MiniMessage i Birdflop/RGBirdflop.

## Oprávnění

- christmas.admin – správa ChatGames, NPC, reload a zimní systém; ve výchozím stavu OP.
- christmas.cosmetics.vip – přístup k VIP trailům; ve výchozím stavu vypnuto.

Před každou aktualizací vytvoř zálohu světa a složky pluginu.
