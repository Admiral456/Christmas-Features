# Christmas Features 1.5.11 — Paper/Purpur 1.21.10

Vánoční soutěže, hledání dárků, ozdoby, Grinchovo NPC, kosmetické efekty a sněžení pro Minecraft Java 1.21.10. Plugin se sestavuje pro **Java 21**.

## Co plugin nabízí

- **Hledání dárků:** po světě se rozmístí vánoční balíčky, které hráči hledají a sbírají. Soutěž má nastavitelný počet dárků, délku i velikost oblasti.
- **Hledání ozdob:** samostatná soutěž s vlastními předměty, časovým limitem a odměnou.
- **Ruční rozmístění dárků:** příkaz správce vždy použije jeho aktuální polohu. Nastavené pevné souřadnice pro automatické soutěže ho nepřesměrují jinam.
- **Bezpečné umístění předmětů:** plugin vybírá pevný povrch s volným prostorem nad ním, vynechává nebezpečné bloky a dává přednost místům poblíž středu hledání. Nezátěžuje server vynuceným načítáním vzdálených chunků.
- **Grinch NPC a menu:** Grinch otevře vánoční nabídku, ze které lze zahájit hledání dárků nebo ozdob, vybrat kosmetické štítky a otevřít nabídku trailů.
- **Vánoční traily:** 7 běžných a 10 VIP efektů v červené, zelené, bílé a zlaté barvě. Vykreslují se přímo na serveru, takže k nim není potřeba OptiFine ani klientský mod.
- **TrailStudio:** vítězové vánočních soutěží mohou získat nastavené externí kosmetické efekty.
- **Trvalé sněžení:** vločky se zobrazují online hráčům ve všech světech, dimenzích a biomech. Samotný efekt nemění terén.
- **Zimní svět:** volitelně upravuje biomy a počasí ve vybraných světech. Pokud zimní biomy spravuje ChristmasSeason, vlastní úpravy se automaticky nepoužijí.
- **BetterHud a PlaceholderAPI:** volitelné napojení informačního panelu a placeholderů.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21**
- DeluxeMenus a PlaceholderAPI pouze pro externí nabídku trailů
- LuckPerms nebo jiný plugin oprávnění pro správu VIP přístupu (volitelné)

## Sestavení

```bash
mvn clean verify
```

Výsledkem je `target/ChristmasFeatures-1.21.10.jar`. GitHub Actions kontroluje resource pack, spouští testy a ověřuje zapnutí pluginu na čistém Paper 1.21.10.

## Instalace

1. Vytvoř zálohu serveru i složky pluginu.
2. Vlož `ChristmasFeatures-1.21.10.jar` do složky `plugins/`.
3. Spusť server.
4. Zkontroluj nastavení v `plugins/ChristmasFeatures/config.yml`, zejména `winter.worlds` a `events.gifts.world`.
5. Resource pack je pouze doplněk. Před nasazením ho bezpečně sluč se zálohou hlavního serverového packu podle [návodu na kompatibilitu assetů](docs/ASSET_COMPATIBILITY.md).

## Příkazy

Základní příkaz je `/vanoce`. Dostupné jsou také aliasy `/christmas` a `/vanocni`.

| Příkaz | Co provede |
|---|---|
| `/vanoce pomoc` | Zobrazí přehled příkazů |
| `/vanoce stav` | Ukáže stav soutěží, sněžení, zimního světa a integrací |
| `/vanoce darky spawn` | Rozmístí nastavený počet dárků kolem tvé aktuální pozice |
| `/vanoce darky spawn 5` | Rozmístí pět dárků kolem tvé aktuální pozice |
| `/vanoce darky schovat` | Odstraní právě rozmístěné vánoční dárky |
| `/vanoce udalost spustit darky` | Spustí hledání dárků podle běžného nastavení |
| `/vanoce udalost spustit ozdoby` | Spustí hledání ozdob podle běžného nastavení |
| `/vanoce udalost ukoncit` | Ukončí právě probíhající soutěž |
| `/traily` | Otevře nabídku vánočních trailů |
| `/vanoce traily` | Otevře stejnou nabídku trailů |
| `/vanoce stopa vybavit <effect-id>` | Nasadí vybraný trail |
| `/vanoce stopa nahled <effect-id>` | Na chvíli zobrazí náhled trailu |
| `/vanoce stopa vypnout` | Vypne právě používaný trail |
| `/vanoce kosmetika` | Otevře nabídku kosmetiky |
| `/vanoce grinch otevrit` | Otevře Grinchovo menu |
| `/vanoce npc spawn` | Vytvoří nebo přesune Grinche na tvou pozici |
| `/vanoce npc odstranit` | Odstraní Grinch NPC z načtených částí světa |
| `/vanoce zima aplikovat` | Znovu zpracuje právě načtené chunky |
| `/vanoce reload` nebo `/vanoce obnovit` | Bezpečně znovu načte `config.yml` a obnoví běžící vánoční systémy |

Příkaz `/vanoce reload` načte změny v `plugins/ChristmasFeatures/config.yml` bez restartu serveru. Pokud přes PlugMan/PlugManX obnovuješ celý plugin po výměně JARu, použij `/plugman reload ChristmasFeatures`. Při každém opětovném zapnutí si plugin znovu načte ověřený konfigurační soubor a bezpečně ukončí své úlohy při vypnutí.\n\nSprávcovské příkazy vyžadují oprávnění `christmas.admin`.

### Ruční práce s dárky

Příkaz `/vanoce darky spawn` spusť přímo ve hře. Střed hledání se nastaví přesně podle místa, kde stojíš. Dárky se pak rozmístí na nejbližších bezpečných místech v nastaveném poloměru.

Příkaz `/vanoce darky schovat` odstraní aktivní dárky. Pokud aktivní hledání dárků neběží, odstraní také zbylé dárkové předměty v načtených chunkech. Ozdob ani jinou právě probíhající soutěž tím neukončí.

Když se v okolí nenajde dost bezpečných míst, plugin soutěž nespustí a vypíše upozornění. V takovém případě se přesuň na otevřenější místo nebo uprav `events.gifts.radius` v konfiguraci.

## Trvalé sněžení a zimní svět

Vizuální sněžení je ve výchozím stavu zapnuté v `snowfall.enabled`. Vločky se zobrazují hráčům ve všech světech a biomech, včetně Netheru a Endu. Standardně se vykreslují pouze venku. Hustotu, interval, výšku a poloměr lze upravit v `plugins/ChristmasFeatures/config.yml`.

Vizuální efekt nemění bloky ani biomy. Skutečné sněhové vrstvy a zamrzání vody závisí na zimní správě biomů nebo na pluginu ChristmasSeason.

## Prefix a barvy

Výchozí prefix zpráv je:

```text
<#FFFFFF>Vánoce &8•
```

Název i prefix používají sněhově bílou barvu. Oba lze upravit v sekci `messages` v `config.yml`. Plugin podporuje hex zápis MiniMessage `<#RRGGBB>` i Birdflop/RGBirdflop `&#RRGGBB`.

## Oprávnění

- `christmas.admin` – správa soutěží, rozmísťování a schovávání dárků, reload, NPC a zimní systém; ve výchozím stavu OP.
- `christmas.cosmetics.vip` – přístup k VIP vestavěným trailům; ve výchozím stavu vypnuto.
- `deluxemenus.guimenu.christmas_trails` – přístup do externí nabídky DeluxeMenus, pokud se používá.

## Další dokumentace

- [Kosmetika a traily](docs/COSMETICS.md)
- [DeluxeMenus a MythicMobs](integrations/DeluxeMenus/README.md)
- [Kompatibilita resource packu](docs/ASSET_COMPATIBILITY.md)
- [Nastavení ChristmasSeason](docs/CHRISTMASSEASON_SETUP.md)
- [Diagnostika provozu](docs/SERVER_RUNTIME_DIAGNOSTICS.md)

Před každou aktualizací nejprve vytvoř zálohu světa a složky pluginu.
