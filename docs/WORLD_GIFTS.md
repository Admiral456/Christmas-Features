# Náhodné vánoční dárky

Christmas Features 1.6.1 nepoužívá časované soutěže ani hledání ozdob. Zůstává pouze volné hledání dárků, které se stává součástí běžného průzkumu světa.

## Kdy se dárek objeví

- Při prvním načtení chunku se provede jediný náhodný hod.
- Výchozí šance je **5 % na chunk** (gifts.chunk-spawn-chance: 0.05).
- Výsledek hodu se uloží do persistentních dat chunku. Opětovné načtení proto nevytvoří další pokusy a hráči nemohou šanci zvýšit opakovaným odchodem a návratem.
- Pokud je v daném světě dosažen limit 24 aktivních dárků, chunk zůstane nevyhodnocený. Zkusí se později, až bude ve světě místo.
- Plugin nevynucuje načítání ani generování vzdálených chunků.

## Umístění

- Povrch se určuje pomocí výškové mapy a následně přesného ray-trace na kolizní plochu bloku.
- Výsledná pozice je přímo na skutečné horní ploše podkladu; nepřidává se žádný umělý posun vzhůru.
- Kontroluje se pevný a bezpečný podklad a dva volné bloky nad ním.
- U přibližně čtvrtiny pokusů o umístění se nejprve hledá vhodné místo pod povrchem. Jeskynní pozice musí mít pevnou podlahu a volný prostor nad ní; když takové místo není, použije se povrch.
- Dárky se neumisťují do kapalin, ohně, kaktusů, magmatu, powder snow ani do oblastí chráněných WorldGuard/Residence.

## Zobrazení a sběr

Ve světě je dárek vykreslen jako ItemDisplay s persistentní značkou pluginu, nikoli jako běžný vyhozený předmět. Standardní čištění dropů, například ClearLag, jej proto nemaže jako obyčejný Item.

Po přiblížení se ověří oprávnění WorldGuard (BUILD) a Residence (USE + BUILD). Christmas Features poté zavolá příkaz /christmasgift give 1 <hráč> přes konzoli a předá hráči skutečnou dárkovou truhlu z pluginu **ChristmasGift 1.4.0**. Předmět zůstává typu CHEST a jeho název obsahuje text Christmas Gift, který používá původní listener druhého pluginu. Zobrazovaný název a popis jsou pouze přeložené do češtiny; pravé tlačítko dál spouští původní ruletu a loot ChristmasGift.

Pokud ChristmasGift není načtený nebo se nepodaří najít nově předanou dárkovou truhlu v inventáři, světový balíček se neodstraní. Hráč tak o dárek nepřijde kvůli chybě předání.

## Ochrana a limity

- Spawn i sběr se provádějí jen v nechráněných oblastech.
- Pokud se volitelné API ochranného pluginu nepodaří bezpečně ověřit, plugin v chráněné oblasti spawn nebo sběr zablokuje.
- Limit je 24 aktivních dárků na svět; minimální vzdálenost mezi dárky je 24 bloků.
- Nevyzvednutý dárek expiruje po 48 hodinách.
- Příkaz /vanoce darky schovat odstraňuje dárky pouze z načtených chunků. Ostatní zůstanou uložené do chvíle, než se jejich chunky znovu načtou.

## Konfigurace

    gifts:
      enabled: true
      chunk-spawn-chance: 0.05
      max-active-per-world: 24
      admin-spawn-radius: 40
      min-distance-between-gifts: 24
      cave-chance: 0.25
      cave-min-depth: 8
      cave-max-depth: 48
      pickup-radius: 2.0
      max-age-hours: 48
