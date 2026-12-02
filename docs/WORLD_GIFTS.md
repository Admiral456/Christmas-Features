# Náhodné vánoční dárky

Christmas Features 1.6.0 nepoužívá časově omezenou soutěž. Dárky se objevují průběžně poblíž online hráčů, pouze v již načtených chunkech.

## Umístění

- Povrch se určuje pomocí výškové mapy a následně přesného ray-trace na kolizní plochu bloku.
- Kontroluje se pevný a bezpečný podklad a dva volné bloky nad ním.
- Při pokusu o jeskynní spawn se náhodně zvolí hloubka pod povrchem; pokud tam není pevná podlaha a volný prostor, pokus se zahodí.
- Dárky se neumisťují do kapalin, ohně, kaktusů, magmatu, powder snow ani do oblastí chráněných WorldGuard/Residence.
- Chunky se kvůli rozmístění nevynucují ani negenerují.

## Zobrazení a sběr

Dárek je ItemDisplay s persistentní značkou pluginu, nikoli běžná Item entita. Díky tomu jej standardní čištění vyhozených předmětů (ClearLag) neodstraní jako obyčejný drop. Při přiblížení se kontrolují oprávnění WorldGuard (BUILD) a Residence (USE + BUILD), poté se předmět PAPER / CustomModelData 12022 přidá do inventáře.

## Ochrana a limity

- Spawn se provádí jen v nechráněných oblastech.
- Pokud se volitelné API ochranného pluginu nepodaří bezpečně ověřit, plugin v chráněné oblasti spawn nebo sběr zablokuje.
- Konfigurační limity omezují počet dárků, interval, radius a životnost.
- Příkaz /vanoce darky schovat odstraňuje dárky pouze z načtených chunků; ostatní zůstanou uložené do chvíle, než se jejich chunky znovu načtou. Expirace se kontroluje při načtení.
