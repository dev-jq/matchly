# Changelog

Wszystkie istotne zmiany w aplikacji Matchly. Wersje pośrednie redesignu pozostają w numeracji 1.x.x; wersja 2.0.0 zostanie wydana po zakończeniu redesignu, testach regresji i akceptacji właściciela projektu.

## [Unreleased] — redesign Matchly 2.0 (branch `redesign/matchly-2.0`)

### 1.0.1 (versionCode 2) — Etap 0: przygotowanie
- CI: GitHub Actions buduje debug APK i uruchamia testy jednostkowe przy każdym pushu na `main` i `redesign/**`.
- Build: wspólny klucz podpisu debug (`app/keystore/debug.keystore`), żeby kolejne APK z CI instalowały się jako aktualizacja.
- Brak zmian w UI, widgetach i danych użytkownika.

## 1.0.0 (versionCode 1)
- Pierwsza wersja testowa w Google Play (testy zamknięte).
