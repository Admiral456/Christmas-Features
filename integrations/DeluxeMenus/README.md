# DeluxeMenus – Vánoční traily

Tato integrace přidává samostatnou nabídku `christmas_trails` pro 17 vestavěných trailů Vánoční plugin Void 1.5.8.

## Požadavky

- Paper/Purpur 1.21.10 a Java 21.
- Vánoční plugin Void 1.5.8.
- DeluxeMenus – volitelný doplněk; bez něj zůstává vestavěné kosmetické menu funkční.
- PlaceholderAPI – DeluxeMenus jej vyžaduje.

## Instalace

1. Zálohuj `plugins/DeluxeMenus/config.yml`.
2. Zkopíruj `christmas_trails.yml` do `plugins/DeluxeMenus/gui_menus/christmas_trails.yml`.
3. Do stávající sekce `gui_menus:` v `plugins/DeluxeMenus/config.yml` přidej následující položku. Ostatní menu a nastavení ponech:

```yaml
gui_menus:
  christmas_trails:
    file: christmas_trails.yml
```

4. Spusť `/dm reload`.
5. Otestuj nabídku příkazem `/vanoce stopa otevrit` nebo přímým menu příkazem `/christmastrails`. Správcovský příkaz `/dm open christmas_trails` je určený pro administrátory.

DeluxeMenus může při prvním načtení externího menu vytvořit složku `gui_menus` a soubor menu. Pokud je vytvoří, vlož do něj obsah tohoto repozitářového souboru a znovu spusť `/dm reload`.

## Oprávnění LuckPerms

Všichni hráči, kteří mají menu používat (například skupina default), potřebují oprávnění k otevření menu:

```text
/lp group default permission set deluxemenus.guimenu.christmas_trails true
```

VIP skupině přidej oprávnění k VIP trailům:

```text
/lp group vip permission set christmas.cosmetics.vip true
```

Název skupiny `vip` nahraď skutečnou VIP skupinou. ChristmasFeatures kontroluje VIP oprávnění přes Bukkit API při vybavení i náhledu, takže kontrola funguje s LuckPerms i jiným permissions pluginem a nevyžaduje Vault. DeluxeMenus pouze zobrazuje označení VIP efektů; vlastní ochranu provádí ChristmasFeatures.

## Otevření z Grinchova NPC

Po kliknutí pravým tlačítkem na Grinche otevři Grinchovo menu a zvol `Vánoční traily`. Pokud je DeluxeMenus aktivní, ChristmasFeatures spustí `dm open christmas_trails <hráč>` přes konzoli. Bez DeluxeMenus nebo při selhání příkazu přepne na vlastní trail nabídku.

Příkaz `/vanoce stopa otevrit` dělá totéž. Menu lze otevřít i přímo příkazem `/christmastrails`, pokud má hráč oprávnění DeluxeMenus.

## Přímé otevření z jiného MythicMobs NPC

Pro jiného MythicMobs NPC můžeš přidat do jeho definice tuto dovednost:

```yaml
Skills:
  - command{c="christmas trail open";asTarget=true} @trigger ~onInteract
```

MythicMobs tím nechá hráče, který na NPC klikl, spustit veřejný příkaz ChristmasFeatures. Ten otevře DeluxeMenus přes konzoli a zachová vestavěný fallback. Není třeba dávat hráči právo `deluxemenus.open.others` ani mu přidělovat OP. Nepřidávej tento skill zároveň k NPC, jehož kliknutí už zachytává GrinchNpcManager ChristmasFeatures: u hlavního Grinche by se jinak mohla otevřít dvě menu současně.

## Ovládání trailů

- Levý klik: vybaví vybraný trail a bezpečně uloží volbu do `plugins/ChristmasFeatures/cosmetics.yml`.
- Pravý klik: zobrazí dočasný náhled na 8 sekund; uložený trail se nezmění.
- `Vypnout aktuální trail`: odstraní vybavený trail.
- VIP položky vyžadují `christmas.cosmetics.vip`.

Menu volá veřejné příkazy ChristmasFeatures `/vanoce stopa vybavit <id>`, `preview <id>` a `clear`. Ty používají stejnou kontrolu VIP a atomické ukládání jako vestavěné menu; integrace neobchází ochrany pluginu.
