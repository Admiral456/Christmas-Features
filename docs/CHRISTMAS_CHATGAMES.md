# Vánoční ChatGames

ChristmasFeatures 1.5.7 používá pouze otázky označené `category: christmas`. Aktuální výchozí banka obsahuje 29 otázek o českých a světových vánočních tradicích, adventu, štědrovečerním jídle, vánočních postavách, Grinchovi a zimních svátcích. Matematické úlohy ani běžné Minecraft znalostní otázky se do hry nenačítají.

## Automatické spouštění

- Nové kolo se automaticky vyhlásí každých **20 minut**.
- Kolo trvá ve výchozí konfiguraci 75 sekund.
- Když už nějaké kolo běží nebo není žádný hráč online, další automatické spuštění přeskočí start; plánovací interval zůstává 20 minut.
- Správná odpověď se kontroluje bez ohledu na velikost písmen, českou diakritiku a běžnou interpunkci.

## Oznámení

Hlášení používá vánoční barevnou kombinaci: červenou, bílou, zelenou a zlatou. Nad otázkou se zobrazí výrazný nápis **VÁNOČNÍ CHATGAMES**.

## Úprava otázek

V `plugins/ChristmasFeatures/config.yml` můžeš upravovat otázky v `chatgames.tasks`. Každá položka, která se má spustit, musí obsahovat:

```yaml
- category: christmas
  question: "Jak se jmenuje sob s červeným nosem?"
  answer: "Rudolf"
  aliases: ["Rudolph"]
```

Otázky bez `category: christmas` se záměrně ignorují. Při upgradu starší konfigurace se k odpovídajícím existujícím vánočním otázkám doplní značka kategorie, aniž by se přepsala vlastní odpověď nebo aliasy hráče/provozovatele. Staré matematické a obecné Minecraft úlohy se do výběru nedostanou.

Interval 20 minut je pevný a není určen k přenastavení v YAML. Po změně seznamu otázek použij `/christmas reload`.
