# Náhodné vánoční dárky

Christmas Features 1.6.3 vytváří dárky přes plugin ChristmasGift. Nevytváří vlastní loot, druhou ruletu ani náhradní chest předměty.

## Pravděpodobnost a vznik

- Každý chunk dostane jeden pravděpodobnostní hod při prvním načtení po aktivaci systému.
- Výchozí šance je **5 % na chunk** (`gifts.spawn-chance-percent: 5.0`).
- Zpracovávají se už existující i nové chunky, včetně načtených při startu pluginu.
- Výsledek se uloží do persistentních dat chunku. Restart ani opětovné načtení nespustí nový hod.
- Neúspěšný hod se označí jako vyřešený.
- Úspěšný hod se uloží jako čekající. Pokud není bezpečné místo, je dosažen limit, nebo není k dispozici online hráč s volným inventářem pro vytvoření originálního předmětu, systém později zopakuje pouze pokus o umístění.
- Čekající chunky se znovu kontrolují jednou za 1200 ticků (60 sekund), dokud zůstávají načtené.
- Výchozí limit je **256 aktivních dárků na svět**. Počet se ukládá do persistentních dat světa.

## Originální předmět ChristmasGift

ChristmasGift 1.4.0 přidalo skrytou značku předmětu, takže přejmenovaná vanilla truhla už není platným dárkem. ChristmasFeatures proto nevyrábí chest se stejným názvem.

Postup propojení:
1. ChristmasFeatures najde plugin ChristmasGift a jeho registrovaný příkazový executor.
2. Ověří, že executor poskytuje očekávanou metodu `giveGift(Player, int)`.
3. Metodu zavolá s množstvím 1 na dočasném online hráči s volným inventářem.
4. Z inventáře vyjme přesně nově vytvořený ItemStack, obnoví původní obsah inventáře a uloží originální ItemStack do ItemDisplay.
5. Při automatickém sebrání vloží do inventáře hráče kopii stejného ItemStacku. Skrytá metadata ChristmasGift zůstávají zachována.

Metoda `giveGift(Player, int)` je interní, nikoliv veřejné stabilní API. Když se její signatura v budoucí verzi ChristmasGift změní, ChristmasFeatures bezpečně zastaví vytváření dárků a zapíše varování. Nikdy nepřejde na falešnou náhradní truhlu. Přesné propojení je nutné ověřit s JARem ChristmasGift, který je skutečně na serveru.

## Zobrazení a sebrání

- Dárek je ve světě zobrazen jako ItemDisplay s originálním ItemStackem ChristmasGift.
- ItemDisplay je persistentní, nezničitelný běžným čištěním dropů a má jemný zlatý glow efekt.
- Při přiblížení v nastaveném `gifts.pickup-radius` se vloží stejný předmět do hráčova inventáře.
- Při plném inventáři se upozornění opakuje s prodlevou, nikoliv každý tick.
- Hráč otevře originální dárek pravým tlačítkem. Otevírání, cooldown, animace, ruleta a loot zůstávají v režii ChristmasGift.
- Staré falešné ItemDisplay objekty z dřívější verze, které neobsahují novou interní značku ChristmasFeatures pro ověřený dárek, se při načtení chunku odstraní.

## Bezpečné umístění a ochrany

- Povrch se určuje pomocí výškové mapy a přesného ray-trace na kolizní plochu bloku.
- Kontroluje se pevný podklad a volný prostor nad dárkem.
- Část úspěšných pokusů hledá bezpečné místo v jeskyni.
- Dárky se neumisťují do kapalin, ohně, kaktusů, magmatu, powder snow ani oblastí chráněných WorldGuard/Residence.
- Chunky se kvůli rozmístění nevynucují ani negenerují.
- Minimální vzdálenost brání hromadění dárků vedle sebe.

## Nastavení

V `plugins/ChristmasFeatures/config.yml`:

- `gifts.enabled` – zapnutí nebo vypnutí systému.
- `gifts.spawn-chance-percent` – pravděpodobnost v procentech, výchozí 5.0.
- `gifts.max-active-per-world` – bezpečnostní limit na svět, výchozí 256.
- `gifts.min-distance-between-gifts` – minimální vzdálenost.
- `gifts.cave-chance`, `gifts.cave-min-depth`, `gifts.cave-max-depth` – umisťování v jeskyních.
- `gifts.pickup-radius` – vzdálenost automatického sběru.
- `gifts.max-age-hours` – maximální životnost nevyzvednutého dárku.

Správcovský příkaz `/vanoce darky spawn [počet]` rozmístí dárky ručně bez čekání na další načtení chunku. Příkaz `/vanoce darky schovat` odstraní dárky z načtených chunků.
