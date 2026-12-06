# Changelog

Wszystkie istotne zmiany w aplikacji Matchly. Wersje pośrednie redesignu pozostają w numeracji 1.x.x; wersja 2.0.0 zostanie wydana po zakończeniu redesignu, testach regresji i akceptacji właściciela projektu.

## [Unreleased] — redesign Matchly 2.0 (branch `redesign/matchly-2.0`)

### 1.0.2 (versionCode 3) — Etap 1: porządki w kodzie
- Refaktor: `MainActivity.kt` (2953 linie) rozbity na pakiety `data/`, `ui/`, `ui/screens/`, `ui/components/`, `ui/theme/`, `billing/`.
- Refaktor: pliki z kropkami w nazwach (`api.FootballApiService.kt` itd.) przeniesione do katalogów zgodnych z pakietami.
- Refaktor: usunięty nieużywany szablon motywu Android Studio (fioletowa paleta).
- Poprawka: własne drużyny i mecze zapisywane jako poprawny JSON — nazwy z cudzysłowem lub backslashem nie są już obcinane. Dane z 1.0.0 odczytywane bez zmian (z awaryjnym starym parserem).
- Testy: testy jednostkowe zapisu i odczytu własnych drużyn/meczów, w tym zgodności z formatem 1.0.0.
- Brak zmian w wyglądzie aplikacji i widgetów; klucze SharedPreferences bez zmian.

### 1.0.1 (versionCode 2) — Etap 0: przygotowanie
- CI: GitHub Actions buduje debug APK i uruchamia testy jednostkowe przy każdym pushu na `main` i `redesign/**`.
- Build: wspólny klucz podpisu debug (`app/keystore/debug.keystore`), żeby kolejne APK z CI instalowały się jako aktualizacja.
- Brak zmian w UI, widgetach i danych użytkownika.

## 1.0.0 (versionCode 1)
- Pierwsza wersja testowa w Google Play (testy zamknięte).
