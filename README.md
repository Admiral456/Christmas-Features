# Christmas Features 1.5.10 — Paper/Purpur 1.21.10

Vánoční eventy, dárky, ozdoby, ChatGames, kosmetické efekty a zimní atmosféra pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Co plugin nabízí

- **Hledání dárků:** 10 vánočních dárků na 10 minut. Při ručním spuštění se hledá v okolí hráče; při automatickém spuštění v okolí hráče v nastaveném světě. V konfiguraci lze určit pevné souřadnice. Výběr prochází bezpečné povrchy pouze v již načtených chunkech, vynechá nebezpečná místa a při nedostatku prostoru postupně zmenší rozestupy. Nevynucuje načítání ani generování chunků.
- **Hledání ozdob:** samostatný soutěžní event s vlastní konfigurací a odměnou.
- **Grinch NPC:** `/vanoce npc spawn` vytvoří nebo přesune Grinche na aktuální pozici hráče. S MythicMobs může použít definici `ChristmasGrinch`; pokud není dostupná, vytvoří vlastní chráněné NPC. Pravým kliknutím se otevře vánoční menu.
- **Grinchovo menu:** hledání dárků, ChatGames, kosmetické štítky a vánoční traily.
- **Vánoční ChatGames:** 29 otázek pouze o Vánocích, adventu a tradicích. Nové kolo se automaticky spouští každých 20 minut.
- **Vánoční traily:** 7 běžných a 10 VIP efektů v červené, zelené, bílé a zlaté barvě, včetně VIP pláště z padajících vloček. Efekty se vykreslují serverovými částicemi, takže nevyžadují OptiFine ani klientský mod.
- **DeluxeMenus:** samostatný výběr trailů; bez něj zůstává funkční vestavěné menu. MythicMobs NPC může nabídku otevřít příkazem.
- **TrailStudio:** vítězové eventů a ChatGames mohou získávat externí kosmetické odměny.
- **Trvalé sněžení:** samostatné vločky pro online hráče ve všech světech, dimenzích a biomech. Funguje i při aktivním ChristmasSeason a nepřepisuje terén.
- **Zimní svět:** volitelná správa zimních biomů a přirozeného počasí ve vybraných světech. Pokud biomy a počasí spravuje ChristmasSeason, vlastní zimní správa se vypne.
- **BetterHud a PlaceholderAPI:** volitelné napojení eventového panelu a placeholderů.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21**
- DeluxeMenus + PlaceholderAPI pouze pro externí nabídku trailů
- LuckPerms nebo jiný plugin oprávnění pro správu VIP přístupu (volitelné)

## Sestavení

```bash
mvn clean verify
```

Výsledkem je `target/ChristmasFeatures-1.21.10.jar`. GitHub Actions používá Java 21, kontroluje resource pack a modely, spouští Java/Python testy a ověřuje zapnutí pluginu na čistém Paper 1.21.10.

## Instalace

1. Vytvoř zálohu serveru a konfigurace.
2. Vlož `ChristmasFeatures-1.21.10.jar` do složky `plugins/`.
3. Spusť server. Starší konfigurace se bezpečně doplní o nové výchozí hodnoty; existující vlastní nastavení se nepřepisuje.
4. Zkontroluj `winter.worlds` a `events.gifts.world` v `plugins/ChristmasFeatures/config.yml`.
5. Resource pack nepoužívej jako náhradu hlavního serverového packu. Bezpečně jej sluč s kopií finálního packu podle [návodu na kompatibilitu assetů](docs/ASSET_COMPATIBILITY.md).

## Příkazy

Základní alias je `/vanoce`. Původní `/christmas` a `/vanocni` zůstávají dostupné kvůli kompatibilitě.

| Příkaz | Funkce |
|---|---|
| `/vanoce pomoc` | Zobrazí českou nápovědu |
| `/vanoce stav` | Zobrazí stav eventů, ChatGames, zimy a integrací |
| `/vanoce udalost spustit darky` | Spustí hledání dárků v okolí hráče |
| `/vanoce udalost spustit ozdoby` | Spustí hledání ozdob |
| `/vanoce udalost ukoncit` | Ukončí běžící event |
| `/vanoce chat spustit` | Ručně spustí vánoční otázku (správce) |
| `/vanoce chat zastavit` | Zastaví ChatGames (správce) |
| `/vanoce kosmetika` | Otevře nabídku kosmetiky |
| `/vanoce stopa otevrit` | Otevře výběr vánočních trailů |
| `/vanoce stopa vybavit <effect-id>` | Vybaví trail |
| `/vanoce stopa nahled <effect-id>` | Zobrazí dočasný náhled |
| `/vanoce stopa vypnout` | Vypne aktuální trail |
| `/vanoce stopa odemknout <hráč> <effect-id>` | Odemkne externí TrailStudio efekt (správce) |
| `/vanoce grinch otevrit [hráč]` | Otevře Grinchovo menu |
| `/vanoce npc spawn` | Vytvoří nebo přesune Grinche (správce) |
| `/vanoce npc odstranit` | Odstraní označené Grinch NPC v načtených chunkech (správce) |
| `/vanoce zima aplikovat` | Znovu zpracuje právě načtené chunky (správce) |
| `/vanoce obnovit` | Bezpečně znovu načte konfiguraci (správce) |

Anglické podoby příkazů zůstávají zachované, například `/christmas event start gifts` nebo `/christmas trail open`. Našeptávání příkazů nabízí české varianty.

## Trvalé sněžení

Efekt vloček je ve výchozím stavu zapnutý v `snowfall.enabled`. Zobrazuje se všem online hráčům ve všech světech a biomech, včetně Netheru a Endu. Standardně se vykresluje pouze venku; hustotu, interval, výšku a poloměr lze upravit v `plugins/ChristmasFeatures/config.yml`. Efekt nemění biomy ani bloky. Vznik skutečných sněhových vrstev a zamrzání vody dál závisí na zimní správě biomů nebo na ChristmasSeason.

## Prefix a vánoční barvy

Výchozí prefix zpráv je přesně:

```text
<#FFFFFF>Vánoce &8•
```

Plugin podporuje hex zápis MiniMessage `<#RRGGBB>` i Birdflop/RGBirdflop `&#RRGGBB`. Výchozí název i prefix používají sněhově bílou barvu. Barvy a prefix lze upravit v sekci `messages` v `config.yml`.

## Oprávnění

- `christmas.admin` – správa eventů, reload, NPC a zimní systém; výchozí OP.
- `christmas.cosmetics.vip` – VIP vestavěné traily; výchozí false.
- `deluxemenus.guimenu.christmas_trails` – přístup do externího menu DeluxeMenus, pokud se používá.

## Další dokumentace

- [Vánoční ChatGames](docs/CHRISTMAS_CHATGAMES.md)
- [Kosmetika a traily](docs/COSMETICS.md)
- [DeluxeMenus a MythicMobs](integrations/DeluxeMenus/README.md)
- [Kompatibilita resource packu](docs/ASSET_COMPATIBILITY.md)
- [Diagnostika provozu](docs/SERVER_RUNTIME_DIAGNOSTICS.md)

Vždy nejprve ověř nové sestavení na kopii serveru a před upgradem vytvoř zálohu světa i složky pluginu.
