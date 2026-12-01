# Napojení na BetterHud

Christmas Features umí volitelně zobrazovat průběh vánočních soutěží přes BetterHud. Pokud BetterHud není nainstalovaný nebo jeho API není kompatibilní, plugin použije náhradní zobrazení nastavené v `hud.fallback-mode`.

## Placeholdery BetterHud

Plugin registruje tyto hodnoty:

- `[christmas_event_active]` – zda právě probíhá vánoční soutěž
- `[christmas_event_name]` – název soutěže
- `[christmas_event_score]` – počet předmětů, které hráč nasbíral
- `[christmas_event_time]` – zbývající čas ve formátu `mm:ss`

## Placeholdery PlaceholderAPI

Při zapnutém PlaceholderAPI se registruje rozšíření `christmas`:

| Placeholder | Význam |
|---|---|
| `%christmas_tag%` | Vánoční štítek hráče |
| `%christmas_event_active%` | `true` nebo `false` podle toho, zda soutěž běží |
| `%christmas_event_name%` | Název právě probíhající soutěže |
| `%christmas_event_score%` | Počet bodů hráče v soutěži |
| `%christmas_event_time%` | Zbývající čas do konce soutěže |

## Instalace a spuštění

1. Nainstaluj verzi BetterHud, která je kompatibilní s tvou verzí Paper/Purpur 1.21.10.
2. V souboru `plugins/ChristmasFeatures/config.yml` nastav `hud.mode: BETTERHUD`.
3. Proveď úplný restart serveru.
4. Zkontroluj, zda se v konzoli objevila zpráva o úspěšném napojení BetterHud.
5. Připoj se do hry a ověř, že se při spuštění soutěže zobrazí její název, skóre a zbývající čas.

Při prvním spuštění plugin připraví vlastní soubory pro BetterHud. Existující soubory nepřepisuje. Pokud potřebuje upravit výchozí seznam HUD panelů, nejprve ověří YAML a vytvoří zálohu původního souboru.

## Náhradní zobrazení

V konfiguraci lze zvolit:

```yaml
hud:
  mode: BETTERHUD
  fallback-mode: BOSSBAR
```

Jako náhradní zobrazení doporučujeme `BOSSBAR`. `SIDEBAR` použij jen tehdy, pokud postranní scoreboard nepoužívá jiný plugin.

Když BetterHud chybí nebo jeho načtení selže, vánoční soutěže i ostatní funkce pluginu zůstávají dostupné. Změní se pouze způsob zobrazení informačního panelu.
