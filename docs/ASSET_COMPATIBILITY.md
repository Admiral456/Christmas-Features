# Audit dodaných vánočních assetů a pluginů

**Historický audit assetů:** tato tabulka byla vytvořena pro Paper/Purpur 1.21.10 a popisuje tehdy zkoumané soubory. Aktuální Christmas Features 1.5.13 cílí na Paper/Purpur 1.21.10 a Java 21. Tato tabulka popisuje dříve provedený audit externích assetů; před nasazením každého cizího resource packu je nutné znovu ověřit jeho metadata, modely a vykreslení v testovacím klientovi. Soubory byly v původním auditu zkontrolovány jako ZIP/JAR archivy.

## Doporučené využití

| Soubor | Co obsahuje | Historický stav pro 1.21.10 | Doporučení z původního auditu |
|---|---|---|---|
| `WinterPack_1.21.4_v1.9.zip` | Zimní vanilla textury, modely a OptiFine properties; pack format 46 | Vydání je pro 1.21.4, ne 1.21.10 | Nepoužívat jako hlavní pack; nahrazuje jej novější vánoční pack od stejného autora |
| `CHRISHMAS PACK.zip` | 390 PNG, 30 TGA, 40 OGG, modely truhel a přepsané zvuky | Stránka vydání uvádí podporu 1.21.10; metadata v archivu jsou starší pack_format 34 s rozsahem supported_formats | Obsahově zajímavý, ale 40 zvukových náhrad mění i běžnou hudbu/počasí. Použít jen po testu a souhlasu s licencí |
| `SimpleChristmasChests v2.0.zip` | 41 PNG pro klasické, trapped, ender, copper truhly, chest boats a minecarty | Uvnitř je pack format 69, který odpovídá 1.21.9–1.21.10; nahraný název v2.0 je ale na stránce autora vedený jako novější řada pro 26.2 | Nejlepší kandidát pro samotné vánoční truhly; před nasazením otestovat metadata a zobrazení všech typů truhel |
| `Consistent Christmas Chests.zip` | Textury a modely všech variant truhel | Starší pack metadata; překrývá se s CHRISHMAS PACK i SimpleChristmasChests | Nepoužívat společně s jiným chest packem |
| `ChristmasPack_26.3_v3.3.zip` | Velký vánoční vanilla overhaul, 642 PNG, 138 JSON, OptiFine properties a několik CEM modelů | Je to sestavení pro 26.3, nikoliv pro 1.21.10 | Nedowngradovat ručně. Autor vydal samostatný `ChristmasPack_1.21.10_v3.2.zip` |
| `Christmas mobs.zip` | Vánoční vzhled téměř všech mobů; 84 souborů modelů `.jem` a textury | Existuje vydání pro 1.21.10, ale vyžaduje klientské EMF + ETF | Nehodí se pro hráče s čistým vanilla klientem. Nejde o serverový plugin |
| `ChristmasGift-1.4.0.jar` | Dárkové itemy, ruleta, Common–Mythic odměny, combo bonusy, příkazové rewardy | Plugin metadata uvádí API 1.21; vydavatel uvádí Paper 1.21–1.21.11 a Purpur jako pravděpodobně kompatibilní | Nutný samostatný plugin pro skutečné dárkové truhly, ruletu a odměny |
| `ChristmasSeason-2.5.0.jar` | Zimní biomy se SQLite snapshoty, sněhové bouře, dekorace, dárky, Wichtel, elfové, sněhuláci a adventní kalendář | Metadata uvádí minimum API 1.21.3; dokumentace autora výslovně uvádí test na Paper 1.21.10 a kompatibilitu s Purpur | Doporučený doplněk pro svět a atmosféru. ChristmasFeatures při jeho načtení vypne vlastní WinterManager |

## Důležité překryvy resource packů

- `WinterPack_1.21.4_v1.9.zip` a `ChristmasPack_26.3_v3.3.zip` mají 267 společných cest; 237 souborů je shodných a 30 se liší.
- `CHRISHMAS PACK.zip` a `Consistent Christmas Chests.zip` sdílejí 95 cest; 93 souborů je shodných.
- `SimpleChristmasChests v2.0.zip` a `Consistent Christmas Chests.zip` sdílejí 30 cest, ale textury se liší.

Proto se nemají všechny chest packy skládat bez pravidel priority. Pokud bude hlavní pack obsahovat vlastní textury truhel, samostatný chest pack je musí cíleně přepsat, nebo se vybere jen jeden systém.

## Licence a distribuce

- CurseForge uvádí **All Rights Reserved** u WinterPack, ChristmasPack, CHRISTMAS PACK, Christmas mobs a Consistent Christmas Chests. Tyto ZIPy proto nebudou kopírovány do tohoto veřejného GitHub repository ani znovu distribuovány v našem serverovém packu bez svolení držitelů práv.
- Simple Christmas Chests má na stránce autora uvedenou licenci MIT. Před případným začleněním zachováme její licenční oznámení.
- ChristmasSeason je vydán pod MIT.
- ChristmasGift je vydán pod GPL-3.0-only. Plugin ponecháme jako samostatný JAR a nebudeme jej vydávat za součást ChristmasFeatures; je nutný pro předání dárkové truhly a původní loot ruletu.

## Doporučená sestava

1. **ChristmasSeason 2.5.0** pro zimní svět a atmosféru. Nastavit snapshoty, zálohování a okamžité zamrzání vody/sněžení; jeho vlastní náhodné dárky zapnout pouze tehdy, pokud je na serveru chceš používat.
2. **ChristmasFeatures 1.6.0** pro náhodné dárky po světě, kosmetiku a sněžení. Časované soutěže a soutěžní HUD byly z aktivního pluginu odstraněny.
3. **SimpleChristmasChests** jako volitelná textura běžných truhel, až po testu na 1.21.10.
4. **BetterHud** je vhodný další krok pro propracovaný animovaný event HUD. Podporuje Paper/Purpur, verzi pluginu 1.20.4–1.21.11, animace a automatické generování resource packu.
5. **Christmas mobs** zatím nenasazovat hráčům bez EMF+ETF. Pro čistý vanilla klient by bylo potřeba moby předělat na serverové modely/entitní prezentace, například přes kompatibilní modelový plugin.

## Konflikty příkazů

- ChristmasSeason vlastní příkaz `/xmas`. ChristmasFeatures proto odstranil alias `/xmas` a používá `/vanocni` a `/xfeatures`.
- ChristmasSeason má příkaz `/xmasgift`; ChristmasGift jej také registruje jako alias. Při společném použití se má volat `/christmasgift` nebo `/cgift`; alias `/xmasgift` nepoužívat.

## Verze resource packu

Java Edition 1.21.9–1.21.10 používá resource-pack format **69**. Pack format popisuje strukturu resource packu, nikoliv přímo verzi pluginu nebo serveru. Nízký pack format se proto nedá bezpečně „opravit“ jen přepsáním čísla, pokud pack obsahuje staré nebo přesunuté cesty a modelová schémata.

Christmas Features 1.6.1 používá moderní namespaced item model pro dárkovou truhlu:

- Item model key: christmasfeatures:world_gift
- Model: assets/christmasfeatures/models/item/christmas_gift.json
- Item model definition: assets/christmasfeatures/items/world_gift.json
- Textura: assets/christmasfeatures/textures/item/christmas_gift.png

Důležité je, že aktuální pack **neobsahuje žádný soubor v assets/minecraft/**. Nepřepisuje tedy vanilla definici truhly ani papíru, nezasahuje do modelů ostatních pluginů a nepoužívá globální CustomModelData ID, které by se mohlo střetnout s jiným packem. Vlastní assety jsou izolované v namespace christmasfeatures.

## ItemsAdder 4.0.16 – doporučená instalace

Minecraft 1.21.10 a ItemsAdder 4.0.16 podporují moderní způsob definice grafiky položek (ItemsAdder 4.0.13+ a klient/server 1.21.4+). Konfigurace používá graphics.model a model se ukládá do správné struktury contents namespace. Viz oficiální dokumentaci ItemsAdder: [Modern Items Creation](https://wiki.itemsadder.com/adding-content/items/modern-items-creation/) a [Contents Folder](https://wiki.itemsadder.com/plugin-usage/beginners/configs-and-resourcepack/).

1. V instalačním balíčku otevři ItemsAdder/ChristmasFeatures-ItemsAdder-1.21.10.zip.
2. Zkopíruj složku contents/christmasfeatures do plugins/ItemsAdder/contents/.
3. Nekopíruj přes existující adresář celé contents a nemaž ostatní pluginové namespace.
4. Spusť /iacleancache items a poté /iazip.
5. Ověř v konzoli, že ItemsAdder obsah načetl bez chyby a vygeneroval nový resource pack.
6. Otestuj zobrazení dárkové truhly na klientovi 1.21.10.

Konfigurace registruje item christmasfeatures:world_gift s material chest a graphics.model item/christmas_gift. Christmas Features následně nastaví stejný item_model key přes Paper ItemMeta API na světový model i na skutečný předmět z ChristmasGift. Předmět zůstává CHEST a zachovává v názvu řetězec Christmas Gift, který potřebuje listener původního pluginu. Jeho pravé tlačítko proto stále spouští původní ruletu.

## Slučování samostatného resource packu

Pokud nepoužíváš ItemsAdder, můžeš obsah resourcepack/ přidat do kopie svého výsledného serverového packu. Nejde o kompletní nový serverový pack a nemá nahrazovat stávající pack ani výstup ItemsAdderu.

Nástroj scripts/resourcepack_guard.py:

- ověřuje pack format 69 (Java Edition 1.21.10), JSON, cesty a odkazy na modely;
- kontroluje integritu PNG včetně CRC;
- odmítá soubory ve vanilla namespace minecraft;
- zachová původní pack.mcmeta a při kolizi souboru v namespace christmasfeatures skončí chybou;
- nepřepisuje vstupní soubory. Vždy vytvoří samostatný výstup.

Kontrola vlastního resource packu:

    python scripts/resourcepack_guard.py validate resourcepack
    python scripts/check_item_contract.py
    python -m unittest discover -s scripts/tests -v

Nejprve lze provést bezpečný náhled slučování:

    python scripts/resourcepack_guard.py merge --base ./server-pack-copy.zip --addon ./resourcepack --dry-run

Po kontrole výpisu lze vytvořit nový ZIP:

    python scripts/resourcepack_guard.py merge --base ./server-pack-copy.zip --addon ./resourcepack --output ./dist/ChristmasFeatures-Merged-1.21.10.zip

Nikdy neupravuj přímo resource pack generovaný ItemsAdderem nebo jiným pluginem. Pracuj s kopií finálního packu, zachovej původní soubory a před nasazením otestuj výsledný ZIP v klientovi.

## Co lze a nelze potvrdit o kompatibilitě

Statická kontrola projektu potvrzuje, že Christmas Features 1.6.1 nepřepisuje globální vanilla item definice. Jeho assety jsou oddělené vlastním namespacem a při kolizi se slučovací skript zastaví. Serverové dárky používají ItemDisplay, nikoli běžný drop, a spawn respektuje WorldGuard a Residence.

V serverovém logu byly nalezeny ItemsAdder 4.0.16, ModelEngine 4.1.1, MythicMobs 5.12.1, ProtocolLib 5.4.0, BetterHUD a další pluginy. Tato kombinace sama o sobě neprokazuje, že skutečný kombinovaný resource pack nemá duplicitní namespace nebo soubor. K tomu je nutný export finálního packu z konkrétního serveru. Po jeho vygenerování spusť kontrolu a ověř vzhled na klientovi.

V logu je také nezávislý konflikt názvu pluginu Votifier kvůli současně načítaným NuVotifier a AzuraVotifier. Nejde o konflikt Christmas Features.

ChristmasGift 1.4.0 je samostatný požadovaný plugin pro loot. Serverový log potvrzuje, že jeho item je CHEST s názvem Christmas Gift a že plugin byl na Purpuru 1.21.10 úspěšně povolen. Christmas Features pouze vyvolá jeho oficiální příkaz pro předání itemu; neimplementuje vlastní kopii rulety ani loot tabulek.
