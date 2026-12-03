# Náhodné vánoční dárky

Christmas Features 1.6.1 používá původní dárky z pluginu ChristmasGift. Nevytváří vlastní loot, druhou ruletu ani samostatný systém truhel.

## Pravděpodobnost a vznik

- Každý chunk dostane jeden náhodný hod při prvním načtení po aktivaci systému.
- Výchozí šance je **5 % na chunk** (nastavení gifts.spawn-chance-percent: 5.0).
- Funguje to pro již existující i nově generované chunky. Chunky načtené už při startu plugin zpracuje také.
- Výsledek se zapíše do persistentních dat chunku. Návrat hráče, opětovné načtení ani restart další pravděpodobnostní hod nespustí.
- Při neúspěšném hodu se chunk označí jako vyhodnocený. Při úspěšném hodu se samostatně uloží čekající stav; pokud není bezpečné místo nebo je dosažen limit dárků, systém může později zkusit pouze umístění, nikoli novou pravděpodobnost.
- Po úspěšném umístění nebo zjištění již existujícího dárku se chunk označí jako dokončený.
- Výchozí limit je 256 aktivních dárků na svět, aby se zabránilo neomezenému hromadění. Počet se ukládá do persistentních dat světa, takže se neztratí při odpojení chunku ani po restartu.

## Předmět a otevření

- Worldový objekt je ItemDisplay s předmětem CHEST a názvem „Vánoční dárek (Christmas Gift)“. Český název je určený hráčům; text v závorce zůstává kvůli rozpoznání předmětu v původním ChristmasGift listeneru.
- Název a typ odpovídají rozpoznávací podmínce ChristmasGift 1.x. Její existující pravé kliknutí tak stále spouští původní cooldown, animaci, ruletu, odměny a loot.
- Při přiblížení se předmět vloží do inventáře. Hráč ho následně otevře pravým tlačítkem.
- Při plném inventáři se upozornění zobrazuje s časovým odstupem, aby se neopakovalo několikrát za sekundu.
- ItemDisplay není běžný vyhozený předmět, takže jej standardní čištění dropů (například ClearLag) neodstraní. Po sebrání se do inventáře vloží skutečný chest item, který ChristmasGift rozpozná.
- Popis předmětu je česky. Název Christmas Gift zůstává zachován, protože podle něj ChristmasGift 1.x rozpoznává svůj předmět.
- Při chybějícím ChristmasGift se nové dárky nespawnují. Christmas Features nevytváří náhradní loot.

## Bezpečné umístění a ochrany

- Povrch se určuje pomocí výškové mapy a následně přesného ray-trace na kolizní plochu bloku.
- Kontroluje se pevný a bezpečný podklad a dva volné bloky nad ním.
- Část pokusů míří do jeskyní; pokud není nalezena pevná podlaha a volný prostor, pokus se zahodí.
- Dárky se neumisťují do kapalin, ohně, kaktusů, magmatu, powder snow ani do oblastí chráněných WorldGuard/Residence.
- Chunky se kvůli rozmístění nevynucují ani negenerují.
- Limit vzdálenosti brání tomu, aby několik dárků vzniklo těsně vedle sebe.

## Nastavení

V souboru plugins/ChristmasFeatures/config.yml:

- gifts.enabled – zapnutí nebo vypnutí systému.
- gifts.spawn-chance-percent – pravděpodobnost v procentech, výchozí 5.0.
- gifts.max-active-per-world – bezpečnostní limit na svět, výchozí 256.
- gifts.min-distance-between-gifts – minimální vzdálenost.
- gifts.cave-chance, gifts.cave-min-depth, gifts.cave-max-depth – umisťování v jeskyních.
- gifts.pickup-radius – vzdálenost automatického sebrání.
- gifts.max-age-hours – maximální životnost nevyzvednutého dárku.

Správcovský příkaz /vanoce dárky spawn [počet] rozmístí dárky ručně bez čekání na další načtení chunku. Příkaz /vanoce dárky schovat odstraní dárky z načtených chunků.
