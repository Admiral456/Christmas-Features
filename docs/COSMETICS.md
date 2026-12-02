# Vánoční kosmetika

Christmas Features 1.5.13 pro Paper/Purpur 1.21.10 a Javu 21. Vestavěné traily se vykreslují serverovými částicemi, takže nevyžadují OptiFine, EMF ani klientský mod.

## Vánoční traily

Všechny efekty používají tradiční vánoční paletu: sněhově bílou, červenou, jehličnatě zelenou a zlatou. Větší siluety jsou umístěné za rameny nebo kolem spodní části těla, aby zůstával čistý pohled na hráče. Vykreslování zajišťuje samostatná třída `TrailRenderer`; regresní test ověřuje, že každý trail v nabídce má implementaci.

### Dostupné všem hráčům

| Efekt | Vzhled |
|---|---|
| Sněhový prstenec | Bílé vločky a vánoční barevné body obíhají kolem pasu |
| Dvojitá cukrová stuha | Dvě červeno-zelené stuhy se vlní za rameny, doplněné zlatými body a vločkami |
| Zlatý prach | Jemný zlatý prach za hráčem s občasnou červenou jiskrou a vločkami |
| Barevná světelná stopa | Krátká červeno-bílo-zeleno-zlatá stopa za hráčem |
| Rudolfova stopa | Zlatobílé jiskry za hráčem a červená tečka u hlavy |
| Dárková mašle | Dvě červené smyčky se zlatým středem na horní části zad |
| Dvojitý sněhový prstenec | Dva obíhající prstence kolem spodní části těla |

### VIP efekty

| Efekt | Vzhled |
|---|---|
| Zlatá vánoční křídla | Obrys dvou zlatých křídel za rameny s červeným a zeleným akcentem |
| Cesmínový věnec | Zelený věnec za hlavou s červenými bobulemi a zlatým třpytem |
| Vánoční stromeček | Zelená silueta stromku za zády, barevné ozdoby a zlatá hvězda |
| Cukrová spirála | Dvě červeno-zelené stuhy spirálovitě obtáčejí postavu se zlatými a bílými body |
| Vánoční orbitální prstence | Dva úzké obíhající barevné prstence se sněhovými vločkami |
| Betlémská hvězda | Zlatá hvězda za rameny s jemným sněžením |
| Zelená křídla s aureolou | Zelený obrys křídel a červeno-zlatá aureola za hlavou |
| Vánoční světelný řetěz | Červené, zlaté, zelené a bílé světelné body spirálovitě obtáčejí postavu od pasu vzhůru |
| Omotaná vánoční girlanda | Zelená girlanda ve spirále s červenými bobulemi a zlatými jiskrami |
| **Sněhový plášť** | Pět pravidelných řad vloček padá za rameny a vytváří široký, lehce zúžený plášť |

Nabídka obsahuje **7 běžných a 10 VIP trailů**. Sněhový plášť používá pět řad po pěti vločkách. Pořadí se střídá po jednotlivých krocích animace, takže vločky padají postupně a pravidelně místo náhodného oblaku. Ramenní spony v červené a zelené barvě drží motiv pláště pohromadě.

## Výběr přes DeluxeMenus

Doporučený externí výběr používá soubor `integrations/DeluxeMenus/christmas_trails.yml`. Instalace, registrace menu, příkazy a MythicMobs příklad jsou v [integrations/DeluxeMenus/README.md](../integrations/DeluxeMenus/README.md).

Hráč může použít:

- `/vanoce stopa otevrit` – otevře DeluxeMenus, pokud je nainstalovaný a nakonfigurovaný; jinak vestavěný výběr.
- Levý klik v DeluxeMenus – vybaví trail.
- Pravý klik – dočasný náhled na 8 sekund.
- `Vypnout aktuální trail` – odstraní vybavený trail.

Grinchovo menu má položku **Vánoční traily**, která otevře stejné DeluxeMenus. Bez DeluxeMenus je automaticky k dispozici vestavěný výběr.

## Příkazy pro integrace

Stejné API používá vestavěné menu i DeluxeMenus:

```text
/vanoce stopa vybavit <effect-id>
/vanoce stopa nahled <effect-id>
/vanoce stopa vypnout
/vanoce stopa otevrit
```

Dostupné ID jsou:
`snow_orbit`, `aurora_ribbon`, `stardust`, `comet_wake`, `winter_fox`, `crystal_heart`, `snow_globe`, `celestial_wings`, `holly_wreath`, `frost_phoenix`, `prismatic_dragon`, `celestial_tempest`, `eclipse_dragon`, `aurora_seraph`, `astral_guardian`, `frost_leviathan`, `snowfall_cloak`.

Příkaz `/vanoce stopa odemknout <hráč> <effect-id>` zůstává určený pro předání externího TrailStudio efektu; neslouží k vybavení vestavěného částicového trailu.

## VIP oprávnění

Permission node:

`christmas.cosmetics.vip`

Všechny VIP traily, VIP tagy a VIP koruny používají tento jeden permission node. Plugin oprávnění kontroluje při vybavení i náhledu; DeluxeMenus provádí stejnou kontrolu ještě před kliknutím. LuckPerms je volitelný, funguje i jiný permissions plugin.

Jestliže se tvoje LuckPerms skupina jmenuje `vip`, přiděl jí oprávnění:

```text
/lp group vip permission set christmas.cosmetics.vip true
```

DeluxeMenus má navíc vlastní oprávnění k otevření menu `deluxemenus.guimenu.christmas_trails`; jeho přidělení běžným hráčům je popsáno v instalačním návodu integrace.

## Chat tagy a pokrývky hlavy

| Kosmetika | Přístup |
|---|---|
| Zimní poutník | všichni |
| Lovec dárků | všichni |
| Strážce sněhu | všichni |
| Aurora VIP | VIP |
| Ledový vládce | VIP |
| Santova čepice, skřítkova čepice, sněhová čepice | všichni |
| Koruna věčného ledu, koruna polární záře | VIP |

Tag se zobrazuje přes PlaceholderAPI placeholder `%christmas_tag%`. Čepice a koruny používají vanilla helmy; při nasazení se uloží původní helma a při sundání kosmetiky se obnoví. Kosmetická helma se neztratí při smrti.

## Výkon

V `config.yml`:

```yaml
cosmetics:
  trails:
    interval-ticks: 4
    preview-seconds: 8
```

- `2`: plynulejší vykreslování, vyšší částicová zátěž.
- `4`: doporučený výchozí kompromis.
- `6–10`: méně aktualizací a nižší zátěž při více současně aktivních trailech.

Interval částic lze změnit bez restartu přes `/vanoce obnovit`.

## Ukládání a bezpečnost

Výběry hráčů se ukládají do `plugins/ChristmasFeatures/cosmetics.yml`. Pokud je YAML poškozený, plugin zachová původní soubor, vytvoří zálohu a zablokuje zápis. Při chybě zápisu se předchozí trail v paměti obnoví; plugin nepotvrdí hráči změnu, kterou se nepodařilo bezpečně uložit.
