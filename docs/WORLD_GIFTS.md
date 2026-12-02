# Náhodné vánoční dárky

Christmas Features 1.6.1 nepoužívá časově omezenou soutěž ani pravidelný časovač. Dárky se objevují při první skutečné návštěvě chunku hráčem.

## Šance a opakování

- Při první návštěvě chunku hráčem proběhne jeden náhodný hod s výchozí pravděpodobností **5 %**.
- Výsledek (úspěch i neúspěch) se uloží do Chunk#getPersistentDataContainer().
- Již zkontrolovaný chunk nedostane další hod po restartu ani po opětovném načtení.
- Pokud je dosažen limit aktivních dárků, chunk zůstane nezpracovaný a může dostat pokus později.
- Hod se spouští až při skutečné návštěvě chunku hráčem (připojení, přesun do dalšího chunku nebo respawn). Samotný ChunkLoadEvent pouze obnoví existující dárky.
- Předgenerování mapy přes Chunky ani jiný nástroj tak nezpůsobí hromadný spawn. Plugin nepoužívá plugin tickets, nevynucuje načítání vzdálených chunků a negeneruje novou krajinu.

Tato pravděpodobnost je nezávislá pro každý chunk; 5 % tedy znamená přibližně jeden dárek na dvacet zkontrolovaných chunků v dlouhodobém průměru, nikoli garantovaný dárek přesně v každém dvacátém chunku.

## Umístění

- Hledá se náhodná pozice uvnitř chunku.
- Povrch se určí pomocí výškové mapy a následně přesného ray-trace na kolizní plochu bloku.
- Kontroluje se pevný a bezpečný podklad a dva volné bloky nad ním.
- Umístění používá přímo výšku skutečného zásahu ray-trace; nepřidává umělý posun, který by dárek zvedal nad terén.
- Při 25% jeskynním pokusu se vybere náhodná hloubka pod povrchem. Pokud tam není bezpečná podlaha a volný prostor, stejný pokus se vrátí na povrch.
- Dárky se neumisťují do kapalin, ohně, kaktusů, magmatu, powder snow ani do oblastí chráněných WorldGuard/Residence.

## ChristmasGift a loot

WorldGiftManager načítá nastavení běžícího pluginu ChristmasGift. Vyžaduje povolené gift.accept-legacy-items: true, materiál CHEST a název obsahující Christmas Gift.

Do ItemDisplay se vloží stejný typ dárkového předmětu, jaký ChristmasGift používá pro starší dárky. Hráč ho sebere přiblížením; do inventáře se vloží skutečný CHEST item z ChristmasGift. Hráč jej otevře pravým tlačítkem. Ověření předmětu, ruletu i následné odměny provádí výhradně ChristmasGift. Christmas Features nemá vlastní loot table a nespouští žádné druhé odměny.

Pokud ChristmasGift není zapnutý, starší dárky jsou zakázané, materiál není CHEST nebo název neodpovídá rozpoznávanému dárku, spawn se bezpečně pozastaví a do logu se zapíše upozornění.

## Zobrazení a sběr

Dárek je trvalá ItemDisplay entita s interním PDC označením Christmas Features. Nejde o běžnou Item entitu, a proto ji standardní čištění vyhozených předmětů (například ClearLag) neodstraní jako obyčejný drop. Při přiblížení se ověří oprávnění WorldGuard (BUILD) a Residence (USE + BUILD), poté se do inventáře vloží ChristmasGift CHEST.

Při plném inventáři zůstává balíček na místě. Nevyzvednuté dárky se po výchozích 48 hodinách odstraní.

## Limity a správa

- gifts.max-active-per-world omezuje počet aktuálně sledovaných aktivních dárků ve světě.
- gifts.min-distance-between-gifts udržuje rozestup mezi dárky v načtených oblastech.
- gifts.pickup-radius určuje vzdálenost automatického sebrání.
- /vanoce dárky spawn [počet] rozmístí testovací dárky v okolí administrátora.
- /vanoce dárky schovat odstraní dárky z právě načtených chunků; ostatní zůstanou v uložených chunkech do jejich načtení.
