# Pitto

Dziennik szkolny dla klasy **1TE** — plan lekcji i wpisy (zadania, kartkówki, sprawdziany, poprawy, odpytywanie, wydarzenia, zmiany) w jednej, darmowej aplikacji na Androida.

- Aplikacja: Kotlin + Jetpack Compose + Material 3, `minSdk 31` (Android 12+), pakiet `app.pitto`.
- Dane: statyczne pliki JSON publikowane przez GitHub Pages — bez serwera, bez bazy danych, bez kont.
- Offline: ostatnia poprawnie pobrana wersja JSON jest zapisywana lokalnie (DataStore).
- Powiadomienia: lokalne, przez WorkManager (bez Firebase i płatnych pushy).

## Pobieranie

- **Najnowsze APK:** https://github.com/Cooreo/Pitto/releases/latest/download/Pitto.apk
- **Strona z danymi / dane JSON:** https://cooreo.github.io/Pittro/
- Lista klas: https://cooreo.github.io/Pittro/data/klasy.json
- Klasa 1TE: https://cooreo.github.io/Pittro/data/1te.json

Adres bazowy danych jest zdefiniowany w jednym miejscu: `app/app/build.gradle.kts` → `buildConfigField("String", "DATA_BASE_URL", ...)`.

## Struktura repozytorium

```
/app                        projekt Androida (Gradle)
  app/src/main/java/app/pitto
    data/                   modele JSON, mapowanie, Retrofit, cache, ustawienia
    ui/                     motyw, ViewModel, ekrany, komponenty
    util/                   daty, godziny dzwonków
    work/                   WorkManager – wieczorne przypomnienia
    notif/                  kanał powiadomień
/docs                       publikowany folder GitHub Pages
  data/klasy.json           lista klas
  data/1te.json             dane klasy 1TE
  index.html                prosta strona z linkami
/.github/workflows
  build.yml                 kompilacja APK, artefakt, Release "latest"
  pages.yml                 publikacja /docs na GitHub Pages
```

## Format danych

`docs/data/klasy.json`

```json
{ "klasy": [ { "id": "1te", "nazwa": "1TE", "plik": "1te.json" } ] }
```

`docs/data/1te.json`

- `klasa` — nazwa klasy,
- `zaktualizowano` — data ISO,
- `plan.godziny` — `[{ "nr": 1, "od": "08:00", "do": "08:45" }]`,
- `plan.lekcje` — `dzien` (`pon`, `wt`, `sr`, `czw`, `pt`), `nr`, `przedmiot`, `sala`, opcjonalnie `nauczyciel`, `grupa`, `tydzien` (`null`, `"A"`, `"B"`),
- `plan.tygodnie` — `"staly"` albo oznaczenie tygodni A/B (np. `"AB"`); przy A/B obowiązuje zasada: nieparzysty tydzień ISO = A, parzysty = B,
- `plan.obowiazuje_do` — po tej dacie aplikacja pokazuje baner „Plan wygasł”,
- `wpisy` — `typ` (`zadanie`, `kartkowka`, `sprawdzian`, `poprawa`, `odpytywanie`, `wydarzenie`, `zmiana`), `przedmiot`, `opis`, `data` (ISO), opcjonalnie `lekcja_nr`, `wazne`.

Zasady: daty `RRRR-MM-DD`, godziny `HH:MM`, pola opcjonalne mogą być `null`. Aplikacja ignoruje nieznane pola i nieznane typy wpisów (pokazuje je jako „Wpis”) — nowe pola można dodawać bez psucia starszych wersji.

## Aktualizacja danych

1. Edytuj `docs/data/1te.json` (zachowaj istniejące wpisy).
2. Sprawdź poprawność danych: `python3 tools/validate_json.py`
   (sprawdza składnię, duplikaty lekcji w tym samym slocie, zgodność godzin, typy wpisów i daty ISO).
3. Commit i push do `main` — workflow `pages.yml` najpierw waliduje dane, potem publikuje `docs`
   (kilkadziesiąt sekund). Błędne dane nie trafią na stronę.

Aplikacja pobiera nowe dane przy uruchomieniu i po przeciągnięciu w dół na ekranie „Dzisiaj”.

## Budowanie APK

- Ręcznie: `cd app && ./gradlew assembleRelease` (APK w `app/app/build/outputs/apk/release/`).
- Automatycznie: każdy push do `main`, tag `v*`, ręczne uruchomienie workflow `Build APK`
  oraz cotygodniowy build z harmonogramu (utrzymuje ważność pamięci podręcznej klucza).
  - APK trafia do artefaktów workflow oraz do wydania `latest` (stały link do pobrania).
  - Tag `v1.2.3` tworzy dodatkowe wydanie z tym tagiem.

### Podpisywanie

Workflow podpisuje APK stałym kluczem, żeby nowe wersje instalowały się na starszych bez odinstalowywania. Kolejność źródeł klucza:

1. Sekrety repozytorium: `PITTO_KEYSTORE_BASE64` (keystore `.jks` w base64) i `PITTO_KEYSTORE_PASSWORD` (opcjonalnie `PITTO_KEY_ALIAS`, domyślnie `pitto`),
2. pamięć podręczna GitHub Actions (`pitto-keystore-v1`) — klucz jest generowany raz i trzymany poza repozytorium,
3. gdy nic nie jest dostępne — workflow generuje nowy klucz (uwaga: zmiana klucza wymaga odinstalowania starej wersji aplikacji).

Klucz nigdy nie jest commitowany (`app/signing/` jest w `.gitignore`).

## Uwagi

- Dane w repozytorium są publiczne — nie dodawaj ocen ani nazwisk uczniów.
- Plan w `1te.json` jest **przykładowy** (do czasu importu prawdziwego planu ze zdjęcia), a wpisy demonstracyjne pokazują działanie wszystkich ekranów.
