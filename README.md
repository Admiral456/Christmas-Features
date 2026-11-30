# ChristmasFeatures 1.5.7 — Paper/Purpur 26.2

Samostatný vánoční plugin pro Paper/Purpur 26.2. Projekt cílí na Javu 25.

## Funkce

- **Hledání dárků:** 10 ukrytých dárků na 10 minut v kruhové oblasti. Dárky mají bezpečný prostor nad sebou a drží nastavený odstup, takže neleží v jedné hromadě. Předměty jemně jiskří a při sebrání se spustí částicový efekt i osobní ukazatel postupu. Výhra dává 10 diamantů a trvale odemyká TrailStudio efekt trail-aurora-braid (Polární stuha).
- **Hledání ozdob:** samostatný soutěžní event s vlastní konfigurací a odměnou.
- **Grinch NPC:** /christmas npc spawn vytvoří nebo přesune jednoho Grinche na aktuální pozici hráče. MythicMobs se používá přes oficiální Bukkit API, takže plugin ověří skutečně vrácenou entitu; pokud model chybí nebo spawn selže, vytvoří nativní NPC. Při upgradu navíc rozpozná starší MythicMobs Grinch NPC podle interního ID a označí je pro novou správu. Obě varianty mají stejnou ochranu a pravým kliknutím otevírají vánoční GUI. Příkaz /christmas npc remove odstraní načtená označená Grinch NPC bez vynuceného načítání chunků.
- **Grinchovo GUI:** obsahuje hledání dárků, ChatGames, kosmetické tagy a trail efekty. Hledání dárků i ChatGame lze spustit přímo z menu.
- **Vánoční ChatGames:** 29 otázek výhradně o Vánocích, adventu, tradicích, jídle a vánočních postavách. Automaticky se vyhlašují každých 20 minut. Název i hlášení používají vánoční červenou, zelenou, bílou a zlatou barvu. Odpovědi se kontrolují bez ohledu na velikost písmen, českou diakritiku a běžnou interpunkci. Běžný hráč získá 3 smaragdy a 12 XP; VIP má navíc 2 smaragdy, 2 zlaté ingoty a zvláštní TrailStudio auru. Podrobný popis a úprava otázek: [docs/CHRISTMAS_CHATGAMES.md](docs/CHRISTMAS_CHATGAMES.md).
- **BetterHud panel:** při použití kompatibilního BetterHud 2.x zobrazuje vánoční sezónu, event, skóre, čas a ChatGames. Při nedostupnosti nebo chybě API se bezpečně přepne na BossBar/scoreboard.
- **PlaceholderAPI:** expanze `christmas` poskytuje `%christmas_tag%`, `%christmas_event_active%`, `%christmas_event_name%`, `%christmas_event_score%`, `%christmas_event_time%`, `%christmas_chatgame_active%`, `%christmas_chatgame_question%` a `%christmas_chatgame_time%`.
- **Vánoční kosmetika:** 7 běžných a 10 VIP trailů v tradiční červené, zelené, bílé a zlaté. Motivy zahrnují cesmínový věnec, cukrovou hůlku, rolničky, dárkové stuhy, vánoční stromeček, soba Rudolfa, Betlémskou hvězdu a světelný řetěz. Nový VIP efekt **Plášť z padajících vloček** skládá vločky do pěti pravidelných řad za rameny, aby připomínaly splývavý plášť. Traily lze vybírat přes DeluxeMenus nebo vestavěné menu; náhled je pravým klikem a výběr levým klikem.
- **TrailStudio kosmetika:** vítězové eventů a ChatGames mohou trvale odemykat částicové efekty.
- **Zimní svět:** při načítání chunků převádí běžné 3D biomy na SNOWY_PLAINS, ale zachovává horské a větrné horské biomy uvedené v `winter.preserve-biomes`. Každý chunk si ukládá podpis cílového biomu, identity světa a výjimek, takže běžný `/christmas reload` nepřepisuje beze změny již hotové chunky; přidání světa nespouští převod v ostatních světech. Práce je omezena na maximálně 4 chunky za tick. Udržuje sněžení, brání tání sněhu/ledu a přidává decentní venkovní ledové třpytky kolem hráčů. Efekt je omezený počtem částic a nevykresluje se pod střechou, v jeskyních ani ve spectator režimu. Pokud biomy a počasí spravuje ChristmasSeason, třpytky z ChristmasFeatures zůstávají aktivní. Terén ani stavby se znovu negenerují.
- **Resource pack:** vlastní item modely/textury vánočního dárku a ozdoby.
- **Stav systému:** /christmas status ověří běh eventů, počet úkolů, zimní správu a dostupnost integrací.

## Požadavky

- Paper nebo kompatibilní Purpur 26.2
- Java 25
- Volitelně DeluxeMenus + PlaceholderAPI pro externí menu trailů
- Maven 3.9+ pro lokální sestavení
- Python 3.9+ pouze pro kontroly a bezpečné sloučení resource packu

## Sestavení

~~~bash
mvn clean verify
~~~

Výsledný plugin bude target/ChristmasFeatures-26.2.jar. GitHub Actions sestaví plugin proti Paper API 26.2, spustí Java testy a Python kontroly, ověří resource pack a item modely, vytvoří artefakty a v navazujícím jobu spustí čistý Paper 26.2 server s pluginem. Smoke test ověřuje, že server doběhne do stavu `Done` a ChristmasFeatures se úspěšně povolí i bez volitelných pluginů.

## Instalace

1. Vlož target/ChristmasFeatures-26.2.jar do složky plugins/.
2. Spusť server. Starší konfigurace 1.1.0 se automaticky doplní o nové ChatGames úkoly a nastavení hledání dárků.
3. Ověř název světa v winter.worlds a events.gifts.world.
4. Resource pack nepoužívej jako náhradu již existujícího serverového packu. Před nasazením jej bezpečně sluč s kopií finálního serverového packu podle [návodu na kompatibilitu assetů](docs/ASSET_COMPATIBILITY.md).

## Příkazy

| Příkaz | Funkce |
|---|---|
| /christmas help | Nápověda |
| /christmas event start gifts | Spustí hledání dárků |
| /christmas event start ornaments | Spustí hledání ozdob |
| /christmas event stop | Ukončí event |
| /christmas chatgame start | Spustí ChatGame |
| /christmas chatgame stop | Zastaví ChatGame |
| /christmas cosmetics | Otevře menu kosmetiky |
| /christmas status | Zobrazí stav hlavních systémů a počet úkolů |
| /christmas trail open | Otevře vánoční trail menu (DeluxeMenus, případně vestavěné menu) |
| /christmas trail equip <effect-id> | Vybaví vánoční trail |
| /christmas trail preview <effect-id> | Zobrazí dočasný náhled vánočního trailu |
| /christmas trail clear | Vypne aktuální vánoční trail |
| /christmas trail give <hráč> <effect-id> | Trvale odemkne TrailStudio efekt |
| /christmas grinch open [hráč] | Otevře Grinchovo menu |
| /christmas npc spawn | Vytvoří nebo přesune Grinche na aktuální pozici hráče |
| /christmas npc remove | Odstraní načtená Grinch NPC |
| /christmas winter apply | Znovu aplikuje zimu na načtené chunky |
| /christmas reload | Znovu načte konfiguraci |

Správcovské příkazy vyžadují christmas.admin (defaultně OP). Grinchovo menu je dostupné hráčům přímo po kliknutí na NPC.

## Odměny

- Hledání dárků: 10 diamantů a odemčení trail-aurora-braid (Polární stuha).
- Hledání ozdob: 5 smaragdů a odemčení burst-frost-flower.
- ChatGames běžný hráč: 3 smaragdy a 12 XP; VIP navíc 2 smaragdy, 2 zlaté ingoty a aura-astral-star. Všichni vítězové ChatGames odemykají wings-ice-dragon.

## Důležité poznámky

- Při migraci konfigurace plugin doplňuje pouze chybějící položky. Existující hodnoty se nepřepisují ani tehdy, když se rovnají dřívějším výchozím hodnotám. Záměrně prázdné příkazy a prázdný seznam ChatGames úkolů zůstávají prázdné; do neprázdného seznamu se pouze přidají nové dosud chybějící otázky.
- Vánoční ChatGames mají pevný automatický interval 20 minut; délka kola je nastavena na 75 sekund (povolený rozsah 15 sekund až 1 hodina). Délka eventů je nejvýše 24 hodin. Hledání dárků se centruje na světový spawn, pokud není nastaveno events.gifts.center.x/y/z.
- Eventy umisťují předměty pouze do již načtených chunků; při hledání bezpečných míst se negeneruje ani nenačítá nový terén, aby zahájení eventu nezpůsobilo náhlé špičky zatížení. Pokud je kolem středu málo načtených chunků, nejprve oblast navštiv a poté event spusť znovu. Hledání dárků se nespustí, pokud plugin bezpečně nerozmístí všech 10 samostatných předmětů. Minimální odstup mezi dárky a ozdobami lze upravit pomocí `events.gifts.min-distance-between-items` a `events.ornaments.min-distance-between-items`. Zimní třpytky lze vypnout přes `winter.ambience.enabled: false`.
- Starší sekce konfigurace `bosses.frost_emperor`, `bosses.winter_boss`, `bosses.illusioner` a `chest` aktuální verze nepoužívá, ale při startu je nemaže. Plugin pouze vypíše upozornění; případné ruční odstranění proveď až po záloze a kontrole obsahu.
- Pokud je hlavní `config.yml` neplatný YAML, plugin před jakoukoliv migrací vytvoří kopii s příponou `.corrupt-....bak` a bezpečně se vypne. Poškozené soubory `cosmetics.yml` a `trail-unlocks.yml` se také zálohují a zápis do nich se zablokuje. Původní soubory se automaticky neopravují ani nepřepisují; po ruční opravě a kontrole zálohy server restartuj. Při `/christmas reload` se `config.yml` kontroluje ještě před načtením; při chybě se reload zruší a aktuální konfigurace zůstane aktivní v paměti. Po opravě YAML lze příkaz bezpečně zopakovat bez restartu.
- Pokud je nainstalován ChristmasSeason, přebírá správu zimních biomů a počasí, aby se systémy nepřepisovaly.
- `winter.preserve-biomes` určuje biomy, které ChristmasFeatures nesmí převést na SNOWY_PLAINS. Chybějící nastavení se doplní při migraci konfigurace, vlastní seznam se zachová. Biomy, které byly přepsány starší verzí pluginu, nelze zpětně obnovit bez původní zálohy světa. Podpis každého chunku zahrnuje cílový biome, identitu jeho světa a chráněné biomy; změny seznamu spravovaných světů proto zbytečně nespouštějí převod nezměněných chunků v ostatních světech. Příkaz `/christmas winter apply` naopak záměrně vynutí opakované zpracování všech právě načtených chunků.
- TrailStudio je volitelný plugin. Odemčení se ukládají do plugins/ChristmasFeatures/trail-unlocks.yml, takže se neztratí při restartu. Bez TrailStudio se uloží a aktivují po jeho instalaci.
- Frost Emperor – zimní boss – byl odstraněn z podporovaného nastavení. Již nainstalovanou externí MythicMobs definici a její random-spawn soubor je nutné odstranit ručně; viz docs/CHRISTMAS_MOBS_INTEGRATION.md.

## DeluxeMenus – vánoční traily

V `integrations/DeluxeMenus/README.md` je samostatný instalační návod, registrace externího menu a oprávnění LuckPerms. Po přidání nabídky lze použít `/christmas trail open`. Bez DeluxeMenus zůstane vestavěné menu funkční. Pro jiné MythicMobs NPC je přiložen příklad skillu, který otevře stejnou nabídku.

## Modelovaný Grinch

Modelovaný 3D Grinch vyžaduje samostatný import Blockbench modelu do ModelEngine a MythicMobs. Postup a ruční odstranění starého Frost Emperor random spawnu jsou v docs/CHRISTMAS_MOBS_INTEGRATION.md.

## Provozní diagnostika

Pokyny pro kontrolu paměti serveru přes Spark, správné hostování resource packu v ItemsAdder a chybějících volitelných integrací jsou v [docs/SERVER_RUNTIME_DIAGNOSTICS.md](docs/SERVER_RUNTIME_DIAGNOSTICS.md).
