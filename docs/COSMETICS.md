# Vánoční kosmetika

Tato část je určena pro Paper/Purpur 26.2 a Javu 25. Všechny vestavěné traily se vykreslují serverovými částicemi a nevyžadují klientské módy ani vlastní resource pack.

## Otevření menu

Hráči otevřou menu příkazem \`/christmas cosmetics\`. Grinchovo menu otevře stejný výběr tagů a trail efektů. Odemčené volby se ukládají do \`plugins/ChristmasFeatures/cosmetics.yml\`.

## Trail efekty

Všechny efekty vykresluje samostatná třída `TrailRenderer` pomocí serverových částic. Jsou viditelné ostatním hráčům v okolí a nevyžadují OptiFine, EMF ani klientský mod. Renderer má samostatný test, který kontroluje, že každý trail v nabídce má implementaci. VIP efekty jsou záměrně vedeny za rameny nebo kolem spodní části těla; nepoužívají velké opakované výbuchy částic. Rychlost vykreslování nastavuje `cosmetics.trails.interval-ticks` (2–10, výchozí 4): nižší hodnota dává plynulejší animaci za cenu více částicových aktualizací, vyšší hodnota snižuje zátěž při větším počtu hráčů. Hodnota se načte i při `/christmas reload`. Mrtvé, neplatné, neviditelné a spectator hráče plugin nevykresluje.

### Dostupné všem hráčům

| Efekt | Vzhled |
|---|---|
| Sněhová spirála | Čtyři obíhající proudy vloček s jemnými ledovými jiskrami |
| Polární záře | Dvě vícevrstvé světelné stuhy v tyrkysové, zelené a ledově modré |
| Hvězdný prach | Zlatá hvězdná stopa, která při pohybu září za hráčem |
| Kometa zimy | Jasná hlava komety s dlouhým, zvlněným ledovým ocasem |
| Polární liška | Modrobílý spektrální ocas a dvě jiskřící ouška |
| Srdce z křišťálu | Samostatný obrys srdce z ledových krystalických částic na horní části zad |
| Sněžítko | Dva jemné ledové prstence kolem spodní části postavy |

### VIP efekty

| Efekt | Vzhled |
|---|---|
| Nebeská křídla | Kompaktní zlatá silueta křídel s jemnými pery za rameny |
| Koruna prázdnoty | Malá fialová koruna z portálových run za hlavou |
| Ledový fénix | Ledová křídla s jasným obrysem, pery a několika vločkami |
| Prismatický drak | Dvě barevné dračí spirály v duhovém přechodu kolem zad |
| Nebeská bouře | Zlatý a modrý orbitální proud kolem pasu a ramen |
| Drak zatmění | Temný fialový srpek a jemné portálové jiskry za rameny |
| Aurorový seraf | Polární křídla s dvoubarevnou kresbou a malým zlatým kruhem za hlavou |
| Astrální strážce | Dva tenké astrální orbitální prstence a několik hvězdných bodů |
| Ledový leviatan | Ledový had vinoucí se po zádech s drobnou zářící hlavou |

Nabídka obsahuje celkem **7 běžných a 9 VIP trailů**. Menu zobrazuje až 14 položek na stránce a automaticky nabídne další stránku. U každého trailu můžeš **pravým kliknutím zobrazit dočasný náhled**; levým kliknutím trail vybavíš. Náhled nemění uložený trail a po nastavené době se automaticky vrátí původní efekt.

## Chat tagy

| Tag | Přístup |
|---|---|
| Zimní poutník | všichni |
| Lovec dárků | všichni |
| Strážce sněhu | všichni |
| Aurora VIP | VIP |
| Ledový vládce | VIP |

Tag se zobrazí v chatu přes PlaceholderAPI placeholder \`%christmas_tag%\`. Přidej jej do stávajícího formátu chatu v LPC nebo v jiném chat pluginu, který PlaceholderAPI parsuje.

## Čepice a koruny

| Pokrývka | Přístup |
|---|---|
| Santova čepice | všichni |
| Skřítkova čepice | všichni |
| Sněhová čepice | všichni |
| Koruna věčného ledu | VIP |
| Koruna polární záře | VIP |

Aktuální verze používá barvené vanilla helmy a pojmenované vanilla koruny. Nejde zatím o vlastní 3D Blockbench model. Při nasazení se uloží původní helma a při sundání kosmetiky se obnoví; kosmetická helma se neztratí při smrti.

## VIP oprávnění

Permission node:

\`christmas.cosmetics.vip\`

Všechny VIP traily, VIP tagy a VIP koruny používají tento jeden permission node. Plugin kontroluje oprávnění přes Bukkit API (\`Player.hasPermission()\`), které LuckPerms automaticky obsluhuje. Není potřeba instalovat LuckPerms API ani nic dalšího nastavovat v konfiguraci pluginu. LuckPerms je uveden jako volitelná závislost, aby se načetl před ChristmasFeatures.

Jestliže se tvoje LuckPerms skupina jmenuje \`vip\`, přiděl jí oprávnění:

~~~text
/lp group vip permission set christmas.cosmetics.vip true
~~~

Pro jednoho hráče můžeš použít:

~~~text
/lp user JMENO permission set christmas.cosmetics.vip true
~~~

Ověření konkrétního hráče:

~~~text
/lp user JMENO permission check christmas.cosmetics.vip
~~~

Odebrání oprávnění ze skupiny:

~~~text
/lp group vip permission unset christmas.cosmetics.vip
~~~

Nahraď \`vip\` skutečným názvem své LuckPerms skupiny. Pokud VIP hráč patří do jiné skupiny nebo dědí skupinu přes \`parent\`, přiděl node skupině, která má VIP členství skutečně reprezentovat.

VIP položky jsou viditelné v menu, ale bez tohoto oprávnění je nelze nově vybavit ani používat. Při odebrání VIP se trail přestane vykreslovat, tag se skryje a VIP koruna se dočasně sundá. Výběr se nemaže: po opětovném přidělení permission se trail a koruna automaticky vrátí. Jestliže si hráč během pozastavení koruny nasadí jinou helmu nebo ji sundá, plugin si zapamatuje aktuální stav a po odstranění kosmetiky jej obnoví.

## Kompatibilita

- Paper/Purpur 26.2, Java 25.
- PlaceholderAPI je volitelný soft dependency; bez něj funguje menu, čepice a trail částice. Pouze chat placeholder \`%christmas_tag%\` vyžaduje PlaceholderAPI.
- MythicMobs a ModelEngine zůstávají volitelné pro Grinch a ostatní modelové integrace.


## Výkon a nastavení vykreslování

V `config.yml` lze interval nastavit například takto:

```yaml
cosmetics:
  trails:
    interval-ticks: 4
    preview-seconds: 8
```

- `2`: nejplynulejší vykreslování, vyšší částicová zátěž.
- `4`: doporučený výchozí kompromis.
- `6–10`: méně aktualizací a nižší zátěž při větším počtu současně aktivních trailů.

Plugin hodnotu bezpečně omezí na rozsah 2–10. Po změně není nutné restartovat server; stačí `/christmas reload`.


## Bezpečnost uložených kosmetických dat

ChristmasFeatures ukládá výběry hráčů do `plugins/ChristmasFeatures/cosmetics.yml` a odemknutí TrailStudio do `trail-unlocks.yml`. Pokud některý soubor obsahuje neplatný YAML, plugin jej ponechá na místě, vytvoří vedle něj zálohu `.corrupt-....bak` a zablokuje další zápis do tohoto souboru. V GUI nelze měnit kosmetiku, dokud není soubor opraven. Původní data se automaticky nepřepisují prázdnou konfigurací.

Hlavní `config.yml` se kontroluje ještě před migrací. Při chybě parseru plugin vytvoří zálohu a vypne se, aby nezapsal výchozí hodnoty přes poškozený soubor. Oprav YAML ze zálohy nebo ručně a poté server restartuj.

Externí `plugins/TrailStudio/effects.yml` se pouze čte pro ověření efektů; ChristmasFeatures jej nikdy neukládá ani neupravuje.
