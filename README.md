# Christmas Features 1.6.1 — Paper/Purpur 1.21.10

Vánoční atmosféra, vánoční ChatGames, Grinchovo NPC, kosmetické efekty a trvalé sněžení pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Funkce

- **Grinch NPC a menu:** Grinch informuje hráče o náhodných dárcích, kosmetice a trailech.
- **Vánoční ChatGames:** 26 připravených těžších otázek z matematiky, Minecraftu a Vánoc; první správná odpověď získá Diamond Key.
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

V `plugins/ChristmasFeatures/config.yml` upravíš `chatgames.auto-start.enabled`, `chatgames.auto-start.interval-minutes` (1 minuta až 7 dní), `chatgames.duration-seconds` (15 sekund až 1 hodina) a otázky v `chatgames.tasks`. Výchozí banka obsahuje 26 otázek: matematické úlohy, Minecraft znalosti a několik vánočních otázek.

Odměna se nastavuje v `cosmetics.chatgames.winner-commands`. Výchozí příkaz udělí vítězi jeden klíč ExcellentCrates `diamond_key`. Prefix ChatGames vychází z `messages.prefix`. Při aktualizaci se vlastní otázky, odpovědi a aliasy zachovají.

ChristmasFeatures už negeneruje ani nesbírá dárky. Tuto funkci zajišťuje samostatný plugin.



## Prefix a barvy

Výchozí prefix zpráv:

    <#FFFFFF>Vánoce &8•

Plugin podporuje hex zápis MiniMessage i Birdflop/RGBirdflop.

## Oprávnění

- christmas.admin – správa ChatGames, NPC, reload a zimní systém; ve výchozím stavu OP.
- christmas.cosmetics.vip – přístup k VIP trailům; ve výchozím stavu vypnuto.

Před každou aktualizací vytvoř zálohu světa a složky pluginu.
