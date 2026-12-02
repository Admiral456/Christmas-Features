# Vánoce — Christmas Features 1.6.1

Vánoční doplněk pro Paper a Purpur 1.21.10. Přidává průběžné hledání dárků, Grinche, kosmetické efekty a trvalé sněžení. Časované soutěže a soutěžní HUD v této verzi nejsou.

## Co plugin přidává

- **Dárky po světě:** každý chunk dostane při první návštěvě jeden náhodný hod. Šance na dárek je **5 %**. Výsledek se uloží do dat chunku, takže se po restartu ani při dalším načtení znovu nehází.
- **Dárky v jeskyních:** při hledání místa se použije 25% šance na pokus pod zemí. Pokud tam není bezpečná podlaha a volný prostor, plugin zkusí povrch.
- **Skutečné dárky z ChristmasGift:** nalezený balíček je předmět z pluginu ChristmasGift, nikoli náhradní dárek s jiným lootem. Hráč ho sebere přiblížením, v inventáři ho otevře pravým tlačítkem a ChristmasGift spustí svou původní ruletu a odměny.
- **Bez poškození světa:** plugin negeneruje vzdálené chunky, nic nevykopává a dárky neumisťuje do kapalin, nebezpečných bloků ani chráněných oblastí.
- **Odolné umístění:** dárky jsou vykreslené jako trvalé ItemDisplay entity. Nejde o obyčejné vyhozené předměty, které by uklidil ClearLag.
- **Zimní atmosféra:** volitelné úpravy zimních biomů a trvalé vizuální sněžení. Pokud biomy spravuje ChristmasSeason, vlastní úpravy biomů se nepoužijí.
- **Grinch a kosmetika:** Grinchovo menu, vánoční štítky, čepice a trail efekty.

## Dárky a ChristmasGift

Christmas Features vyžaduje zapnutý plugin **ChristmasGift**. Pro kompatibilitu musí ChristmasGift povolovat starší dárkové předměty:

    gift:
      accept-legacy-items: true

To je výchozí nastavení podporované verze ChristmasGift. Christmas Features si z jeho konfigurace načte materiál, název a popis dárku. V této chvíli podporuje klasický předmět CHEST s názvem obsahujícím Christmas Gift. Pokud integrace není dostupná nebo jsou starší dárky zakázané, plugin nové balíčky raději nespawnuje, než aby vytvářel nefunkční předměty.

Christmas Features **nepřidává vlastní loot ani druhou odměnu**. Otevření dárku a všechny odměny zůstávají výhradně v ChristmasGift.

### Jak funguje 5% šance

- Při první návštěvě chunku proběhne jeden nezávislý hod s pravděpodobností 5 %.
- Výsledek se uloží do Persistent Data Containeru chunku.
- Jeden chunk může přirozeně získat nejvýše jeden dárek.
- Pokud je dosažen limit aktivních dárků ve světě, chunk se zatím neoznačí jako zkontrolovaný a dostane pokus při další návštěvě hráče.
- Hod se spouští při připojení hráče, jeho vstupu do chunku nebo respawnu. Samotné načtení při předgenerování mapy (například přes Chunky) dárky nespawnuje.
- Plugin zpracovává pouze již načtené chunky. Vzdálené chunky nenačítá ani negeneruje.
- Dárek se umístí přímo na kolizní povrch bloku. U jeskynního pokusu se při neúspěchu zkusí povrch.

## Požadavky

- Paper nebo kompatibilní Purpur **1.21.10**
- **Java 21 nebo novější**
- **ChristmasGift** zapnutý a s povolenou podporou starších dárků
- WorldGuard a Residence jsou volitelné; pokud jsou zapnuté, plugin respektuje chráněné oblasti
- PlaceholderAPI, LuckPerms, DeluxeMenus, TrailStudio a ModelEngine jsou volitelné podle používaných funkcí

## Instalace

1. Vytvoř zálohu serveru a složky plugins/ChristmasFeatures.
2. Vlož ChristmasFeatures-1.21.10.jar do složky plugins/.
3. Ověř, že ChristmasGift je zapnutý a má gift.accept-legacy-items: true.
4. Proveď úplný restart serveru.
5. Stav zkontroluj příkazem /vanoce stav.

Při aktualizaci se existující nastavení zachovává. Známé staré výchozí hodnoty prefixu a plánovaného spawnování se bezpečně migrují; vlastní administrátorské hodnoty zůstávají zachované.

## Resource pack a ItemsAdder

Christmas Features pro dárky **nepotřebuje vlastní resource pack**. Používá původní předmět CHEST z ChristmasGift a nepřepisuje vanilla modely ani textury. Nenasazuj kvůli tomuto pluginu další prázdný pack a neměň URL hlavního serverového packu.

Stávající resource pack z ItemsAdder, ModelEngine, BetterHUD a dalších pluginů zůstává samostatný a beze změny. Kontrolní skript v repozitáři odmítne vanilla assety v prostoru Christmas Features, aby se předešlo nechtěnému přepsání souborů jiného pluginu.

## Příkazy

| Příkaz | Popis |
|---|---|
| /vanoce pomoc | Přehled příkazů |
| /vanoce stav | Stav dárků, integrací a sněžení |
| /vanoce dárky spawn [počet] | Ručně rozmístí skutečné dárky ChristmasGift v okolí |
| /vanoce dárky schovat | Odstraní dárky z načtených chunků |
| /traily | Nabídka vánočních trailů |
| /vanoce kosmetika | Nabídka kosmetiky |
| /vanoce grinch otevřít | Grinchovo menu |
| /vanoce npc spawn | Vytvoří nebo přesune Grinche |
| /vanoce npc odstranit | Odstraní Grinch NPC z načtených světů |
| /vanoce zima aplikovat | Znovu zpracuje právě načtené chunky |
| /vanoce reload | Bezpečně načte konfiguraci |

## Nastavení

Základní konfigurace je v plugins/ChristmasFeatures/config.yml:

- gifts.chunk-spawn-chance: 0.05 — 5% šance na chunk
- gifts.max-active-per-world: 24 — limit aktivních dárků v načtených oblastech
- gifts.cave-chance: 0.25 — 25% šance na pokus v jeskyni
- gifts.cave-min-depth a gifts.cave-max-depth — hloubka jeskynního pokusu
- gifts.pickup-radius: 2.0 — vzdálenost automatického sebrání
- gifts.max-age-hours: 48 — maximální životnost nevyzvednutého dárku

Výchozí prefix zpráv je:

    <#F2142B>Vánoce &8•

Název používá jemný přechod vánoční červené, zlaté a zelené. Barvy lze upravit v messages.prefix a messages.brand-gradient.

## Kontroly před vydáním

GitHub Actions ověřuje českou konfiguraci, vazbu na ChristmasGift, izolaci resource packu, testy a sestavení pluginu. Samostatný Paper 1.21.10 smoke test kontroluje, že se plugin spustí. Provozní ověření společně se všemi pluginy je potřeba dokončit na kopii skutečného serveru.
