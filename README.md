<p align="center">
  <img src="docs/brand/play-store-icon-512.png" width="112" alt="Matchly" />
</p>

<h1 align="center">Matchly</h1>

<p align="center">
  <b>Następny mecz w zasięgu wzroku.</b><br/>
  Aplikacja na Androida z widgetami, które pokazują najbliższy mecz Twojej drużyny na ekranie głównym.
</p>

<p align="center">
  <img alt="Wersja" src="https://img.shields.io/badge/wersja-2.0.0-D9B65D" />
  <img alt="Android" src="https://img.shields.io/badge/Android-8.0%2B-0B1020" />
  <img alt="Kotlin" src="https://img.shields.io/badge/Kotlin-2.0-151E32" />
  <img alt="Jetpack Compose" src="https://img.shields.io/badge/Jetpack%20Compose-Material%203-28334A" />
</p>

---

## Zrzuty ekranu

| Onboarding | Start | Drużyny |
|:---:|:---:|:---:|
| <img src="docs/screenshots/01-onboarding.png" width="240" /> | <img src="docs/screenshots/02-start.png" width="240" /> | <img src="docs/screenshots/03-druzyny.png" width="240" /> |
| **Mecze** | **Ustawienia** | **Więcej** |
| <img src="docs/screenshots/04-mecze.png" width="240" /> | <img src="docs/screenshots/05-ustawienia.png" width="240" /> | <img src="docs/screenshots/06-wiecej.png" width="240" /> |

> Zrzuty są generowane automatycznie z kodu aplikacji (zobacz [Zrzuty ekranu w CI](#zrzuty-ekranu-w-ci)).

### Widget na ekranie głównym

<p align="center">
  <img src="docs/screenshots/07-widget-4x1.png" width="560" alt="Widget Matchly 4×1" />
</p>

<p align="center"><sub>Widget 4×1 — najbliższy mecz obserwowanej drużyny: rozgrywki, rywale, data i godzina, odświeżanie.</sub></p>

## Funkcje

- **Widgety na ekranie głównym** — 4×1, 2×1 i 4×2 (Premium): rywal, data, godzina, rozgrywki, kanał TV, mecz u siebie / na wyjeździe, wynik na żywo.
- **Obserwowana drużyna** — kluby z czołowych lig, reprezentacje (MŚ 2026) lub własna drużyna.
- **Własny terminarz** — dowolna drużyna z dowolnej dyscypliny, mecze dodawane ręcznie.
- **Personalizacja widgetów** — logo, format 24h, kanał TV, lokalizacja, kolor i przezroczystość tła, ikona wyjazdu, własna grafika.
- **Dwa języki** — polski i angielski (aplikacja i widgety).
- **Free i Premium** — Premium: więcej meczów w terminarzu, własna grafika, kanał TV, brak reklam.

## Matchly 2.0

Wersja 2.0 to nowy interfejs aplikacji. Wszystkie dotychczasowe funkcje i dane użytkowników zostają, a widgety wyglądają i działają jak wcześniej:

- Design System: granatowo-złota paleta, typografia **Manrope**, ikony wektorowe (Material Symbols),
- dolna nawigacja: **Start · Drużyny · Mecze · Więcej**,
- przeprojektowane wszystkie ekrany i formularze, onboarding z instrukcją dodania widgetu,
- nowe logo i ikona aplikacji.

Szczegóły: [CHANGELOG.md](CHANGELOG.md).

## Technologie

| Obszar | Użyte rozwiązania |
|---|---|
| Język | Kotlin 2.0 |
| UI aplikacji | Jetpack Compose, Material 3, własny Design System |
| Widgety | Jetpack Glance |
| Dane | Retrofit + Gson ([football-data.org](https://www.football-data.org)), SharedPreferences |
| Obrazy | Coil |
| Monetyzacja | Google AdMob, Google Play Billing (zakup wyłączony) |
| Testy | JUnit, Robolectric (zrzuty ekranu) |
| CI | GitHub Actions |

Minimalny Android: 8.0 (API 26) · Target SDK: 35.

## Struktura projektu

```
app/src/main/java/com/nextmatchwidget/app/
├── MainActivity.kt          # start aplikacji, onboarding, język
├── api/                     # klient football-data.org
├── billing/                 # Google Play Billing
├── data/                    # modele, katalog drużyn, zapis danych i ustawień
├── model/                   # mecz, statusy, kanały TV
├── repository/              # pobieranie meczów + cache
├── ui/
│   ├── MatchlyApp.kt        # nawigacja (dolny pasek), reklamy
│   ├── components/          # komponenty Design Systemu (Matchly*)
│   ├── screens/             # ekrany aplikacji
│   └── theme/               # tokeny: kolory, typografia, odstępy, ikony
└── widget/                  # widgety Glance (wygląd zamrożony — nie korzysta z Design Systemu)
```

## Build

### Lokalnie

Android Studio (JDK 21) albo:

```bash
./gradlew assembleDebug        # debug APK (pakiet z sufiksem .debug, Premium włączone)
./gradlew testDebugUnitTest    # testy jednostkowe
```

Wersja release (AAB do Google Play) jest budowana i podpisywana lokalnie w Android Studio — klucz podpisu nie jest przechowywany w repozytorium.

### CI

- **Android build** (`.github/workflows/android-build.yml`) — przy każdym pushu na `main` i `redesign/**`: testy jednostkowe i debug APK do pobrania w zakładce **Actions → Artifacts**.
- Debug APK jest podpisany wspólnym kluczem debug (`app/keystore/debug.keystore`), więc kolejne buildy instalują się jako aktualizacja.

### Zrzuty ekranu w CI

Workflow **Screenshots** (`.github/workflows/screenshots.yml`) renderuje ekrany aplikacji w Robolectric i zapisuje je w `docs/screenshots/`. Uruchamia się ręcznie (Actions → Screenshots → Run workflow) lub po zmianie testu `ScreenshotTest`. Lokalnie:

```bash
./gradlew testDebugUnitTest -Pscreenshots=true --tests "*ScreenshotTest*"
```

## Wersjonowanie

`versionCode` rośnie przy każdym wydaniu, `versionName` zgodnie z [CHANGELOG.md](CHANGELOG.md).

## Licencje zewnętrzne

- Czcionka Manrope — SIL Open Font License 1.1 (`app/src/main/assets/licenses/OFL-Manrope.txt`)
- Ikony Material Symbols — Apache License 2.0 (`app/src/main/assets/licenses/Apache-2.0-MaterialSymbols.txt`)
- Dane meczów — [football-data.org](https://www.football-data.org)

© 2026 Matchly. Wszelkie prawa zastrzeżone.
