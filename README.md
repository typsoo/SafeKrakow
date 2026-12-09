# SafeKrakow — Gdzie zamieszkać z dzieckiem w Krakowie

Aplikacja w Javie 25 i Spring Boot 4, która pobiera i łączy otwarte dane publiczne Krakowa dla 18 dzielnic.

Kamień milowy 1 obejmuje pobranie danych, model domenowy, przypisanie do dzielnic, lokalny zapis odpowiedzi oraz podsumowanie importu.

## Wymagania i konfiguracja środowiska

- **Java 25**
- Konfiguracja git hooka formatującego kod zgodnie z Google Java Style przy użyciu Spotless:
  ```bash
  git config core.hooksPath .githooks
  ```
- Zalecany plugin w IntelliJ IDEA: **SonarQube for IDE**

## Uruchomienie

### Uruchomienie aplikacji: import, przypisanie do dzielnic i podsumowanie
```bash
./gradlew bootRun
```
- Przy pierwszym uruchomieniu aplikacja pobiera dane z portalu Otwarte Dane Krakowa, MSIP, dane.gov.pl oraz SIO. Korzysta także z geokodera GUGiK UUG. Zapisuje dane lokalnie w katalogu `data/`, wypisuje tabelę podsumowania w terminalu oraz zapisuje plik `data/summary/import-summary_latest.md`.
- Kolejne uruchomienia korzystają wyłącznie z lokalnych plików w `data/` i **nie odpytują usług zewnętrznych**.
- Aby wymusić ponowne pobranie danych z sieci, ustaw `safekrakow.storage.refresh=true`, na przykład uruchamiając `./gradlew bootRun --args='--safekrakow.storage.refresh=true'`.

### Uruchomienie testów, formatowania i weryfikacji pokrycia wynoszącego co najmniej 70 procent
```bash
./gradlew spotlessApply check
```
Wszystkie testy działają w pełni **offline** na zapisanych fiksturach w `src/test/resources/fixtures/`. Raport pokrycia JaCoCo generuje się w `build/reports/jacoco/test/html/index.html`.

## Lokalne przechowywanie danych w katalogu `data/`

Pliki zapisuje `LocalSnapshotStore` w strukturze `<kategoria>/<źródło>_<okres-lub-data>.<rozszerzenie>`:
- `data/krakow/<tabela>_<data-stanu>.json` oraz `*-metadata_<data-stanu>.json` — odpowiedzi portalu Otwarte Dane Krakowa. **Data stanu** pochodzi z opisu zbioru w konfiguracji `application.properties`, a nie z pola `last_refresh` API.
- `data/msip/dzielnice_<data-stanu>.json` — granice 18 dzielnic z MSIP w układzie PL-1992, czyli EPSG:2180.
- `data/sio/przedszkola_<rok-szkolny>.json` — oczyszczony zrzut przedszkoli z SIO dla lat szkolnych `2024-25` i `2025-26`. **Surowy plik `.xlsx` nie jest zapisywany na dysk**. Dane kontaktowe, takie jak telefony, adresy e-mail i organ prowadzący, są odrzucane podczas parsowania strumieniowego i nie trafiają ani do plików, ani do modelu domenowego.
- `data/geocoding/gugik-addresses_cache.json` — lokalny cache wyników geokodowania GUGiK. Błędy przejściowe sieci nie są cache'owane.
- `data/summary/import-summary_latest.md` — wygenerowane podsumowanie importu w formacie Markdown.

## Podział powierzchni parków wielodzielnicowych

Część parków, na przykład Bulwary Wisły, leży na terenie kilku dzielnic jednocześnie. Zespół przyjął strategię równego podziału powierzchni zaimplementowaną w `EqualParkAreaAllocationStrategy`:
- Jeśli park należy do kilku dzielnic, każdej przypisywana jest równa część jego powierzchni, obliczona przez podzielenie powierzchni parku przez liczbę tych dzielnic.
- Dzięki temu suma powierzchni parków po wszystkich 18 dzielnicach oraz parków nieprzypisanych jest dokładnie równa łącznej powierzchni zaimportowanych parków.
- W wierszu każdej dzielnicy zliczane są wszystkie parki obejmujące daną dzielnicę, a w tabeli kontroli spójności dodatkowo weryfikowana jest liczba unikalnych zaimportowanych parków.

## Architektura projektu

- `dev.safekrakow.domain` — czyste modele domenowe typu `record` i normalizacja adresów.
- `dev.safekrakow.storage` — lokalne przechowywanie zrzutów przez `SnapshotStore`, `LocalSnapshotStore` i `SnapshotKey`.
- `dev.safekrakow.importer` — klienci HTTP z obsługą cache w pakiecie `client`, walidacja kompletności w `completeness`, DTO w `dto`, parsery w `parser`, loadery w `loader` oraz fasada `DataImportFacade`.
- `dev.safekrakow.locator` — geokodowanie GUGiK z lokalnym cache w `geocoding`, lokalizacja punkt-w-wielokącie w `spatial`, przypisywanie placówek i parków w `locators` oraz fasada `DataLocatorFacade`.
- `dev.safekrakow.summary` — agregacja statystyk 18 dzielnic, strategia podziału powierzchni parków w `allocation`, kontrola spójności sum i formatowanie raportu Markdown w `formatter`.
