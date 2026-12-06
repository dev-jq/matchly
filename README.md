# Matchly — Next Match Widget

Aplikacja na Androida z widgetami pokazującymi najbliższy mecz wybranej drużyny.

## Build lokalny

Zbuduj w Android Studio albo: `./gradlew assembleDebug`.

## Build w CI

GitHub Actions (`.github/workflows/android-build.yml`) buduje debug APK przy każdym pushu na `main` i `redesign/**`.
APK do pobrania: zakładka **Actions** → wybrany przebieg → sekcja **Artifacts**.

Debug APK ma `applicationId` z sufiksem `.debug`, więc instaluje się obok wersji z Google Play.

## Wersjonowanie

Zmiany opisane w [CHANGELOG.md](CHANGELOG.md).
