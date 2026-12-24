# Changelog

Wszystkie istotne zmiany w aplikacji Matchly.

## 2.3.0 (versionCode 14) — w testach (branch `feature/widget-v2`)

**Widgety**
- Nowy szablon widgetów „Premium” dla 4×1, 2×1 i 4×2. Ma nagłówek z rozgrywkami i kolejką, herb, „♡ drużyna – rywal”, datę i złotą pigułkę z godziną. Statusy meczu też są pokazane jako pigułki. Układ dopasowuje się do rozmiaru widgetu (wariant pełny, kompaktowy albo bez nagłówka). Długie nazwy są skracane, a data przy wąskim widgecie ma krótszą formę.
- Szablon wybierasz w Ustawieniach (Klasyczny / Premium). Domyślny jest Klasyczny, więc dotychczasowy wygląd się nie zmienia.
- Każdy widget może mieć własne ustawienia: drużynę (obserwowaną albo własną), szablon, kolor tła, przezroczystość i grafikę drużyny (z możliwością usunięcia). Ekran ustawień otwiera się przy dodawaniu widgetu. Na Androidzie 12+ otworzysz go też, przytrzymując widget, a zawsze w Ustawieniach → Widgety na ekranie. Widgety dodane wcześniej działają jak dotąd.
- Zapisanie ustawień widgetu (przycisk „Zapisz i odśwież”) przerysowuje widgety od razu. To samo dotyczy zmian w Ustawieniach i ręcznego odświeżenia.
- Widgety nie mają już ikony odświeżania. Odświeżysz je przyciskiem „Odśwież teraz” na górze ustawień widgetu (przytrzymaj widget → Edytuj). W wersji darmowej działa to najwyżej co 10 minut.
- Po meczu przez 12 godzin widget pokazuje wynik. W szablonie klasycznym to „ZAKOŃCZONY 2:1”.

**Drużyny i mecze**
- Limit własnych drużyn: 1 w wersji darmowej, 5 w Premium. W edycji własnej drużyny (przytrzymaj → Edytuj) można zmienić także rozgrywki; zmiana nazwy przenosi się na jej mecze. Licznik jest widoczny przy „Moje drużyny (x/limit)”. Dodanie własnej drużyny nie zastępuje już obserwowanej.
- Na ekranie Start karta „Własny terminarz” przewija kolejne własne drużyny: przesuń palcem w bok albo dotknij kropki.
- Na ekranie Start jest lista najbliższych meczów obserwowanej drużyny. Mecze z tej listy i z zakładki Mecze dodasz do kalendarza.
- Terminarz zaimportujesz z pliku .ics (zakładka Mecze). Pomijane są mecze przeszłe, powtórzone, bez godziny i ponad limit.

**Powiadomienia i dane**
- Przypomnienie przed meczem obserwowanej i własnych drużyn. Do wyboru: wyłączone, 15 min, 1 godz., 3 godz. albo dzień wcześniej. Domyślnie 1 godz.
- Kopia zapasowa: zapis do pliku i wczytanie drużyn, meczów dodanych ręcznie, ustawień i grafik. Plik nie zawiera stanu Premium ani ustawień konkretnych widgetów.
- Mniej zapytań do API: zamiast trzech jest jedno zapytanie o mecze z przedziału dat. Wspólny cache drużyny jest ważny 2 min podczas meczu, 15 min w dniu meczu i 60 min w pozostałe dni. Ręczne odświeżenie go pomija, a dane offline zostają.

## 2.2.0 (versionCode 13) — 2026-12-17

- Ręczne mecze dla obserwowanego klubu/reprezentacji (zakładka Mecze): uzupełnienie rozgrywek, których nie ma w darmowym API football-data.org (np. Puchar Króla, Superpuchar).
- Widget, karta na Starcie i ekran blokady pokazują wcześniejszy z meczów: z API albo dodany ręcznie (trwający mecz z API ma pierwszeństwo). Bez internetu ręczny mecz nadal się wyświetla.
- Ręczny mecz pozostaje „najbliższym” do 2 godzin po rozpoczęciu (wcześniej do końca dnia).
- Zakładka Mecze: przełącznik między obserwowanym klubem a własną drużyną.
- Testy jednostkowe łączenia meczów z API i ręcznych. CI: pliki APK przechowywane 14 dni.

## 2.1.0 (versionCode 12) — 2026-12-08

- Nowość: najbliższy mecz na ekranie blokady — opcja w Ustawieniach (sekcja „Ekran blokady”). Ciche, stałe powiadomienie: rywale, „dziś / jutro / data · godzina”, rozgrywki; podczas meczu „Na żywo” z wynikiem.
- Odświeżanie w tle co 30 min (WorkManager) oraz po wyjściu z aplikacji; to samo źródło danych i cache co widgety.
- Android 13+: prośba o zgodę na powiadomienia przy włączaniu opcji. Android 16+: prośba o „Live Update” (przypięta karta), jeśli producent ją wspiera.
- Sekcja „Ekran blokady” na początku Ustawień (oddzielona od ustawień widgetu); pełne, nieucinane opisy.
- Przełącznik „Ikona piłki na pasku stanu” (domyślnie włączony). Wyłączenie = powiadomienie ciche bez ikony; na części telefonów (np. Xiaomi) system ukrywa wtedy też mecz na blokadzie.
- Więcej: nowa pozycja „Wesprzyj autora” (dobrowolna kawa przez buycoffee.to), kolejność: Polityka prywatności, Wesprzyj autora, O aplikacji (z numerem wersji).
- Grafika w powiadomieniu: własna grafika z Ustawień (jak w widgecie Premium), a bez niej logo Matchly.
- Skrót do ustawień powiadomień Matchly i podpowiedź dla telefonów Xiaomi (pokazywanie na blokadzie, Autostart).
- Build: nowy wariant `personal` — R8 i usuwanie nieużywanych zasobów jak w release, Premium włączone, podpis debug (aktualizuje wersję debug). CI publikuje go jako artefakt `matchly-r8-<nr>`.
- Widget: domyślna grafika (gdy nie wgrano własnej) zmieniona na nowe logo Matchly; podgląd widgetu 4×1 w wyborze widgetów z nowym logo. Układ, rozmiary i działanie widgetów bez zmian.

## 2.0.0 (versionCode 11) — Matchly 2.0 — 2026-12-06

Nowa generacja interfejsu aplikacji. Widgety (wygląd, rozmiary, aktualizacje, Free/Premium) oraz dane i ustawienia użytkowników pozostają bez zmian.

- Nowy Design System: granatowo-złota paleta, typografia Manrope, spójne odstępy i zaokrąglenia, ikony wektorowe zamiast emoji.
- Nowe logo w aplikacji i nowa ikona aplikacji (adaptacyjna, z wersją monochromatyczną).
- Dolna nawigacja (Start, Drużyny, Mecze, Więcej) zamiast menu hamburgerowego.
- Przeprojektowane ekrany: Start, Drużyny, Mecze, formularze drużyny i meczu, Ustawienia i konfiguracja widgetów, Premium, O aplikacji, Polityka prywatności.
- Onboarding z instrukcją dodawania widgetu (pokazywany raz).
- Pełne teksty interfejsu w PL i EN.
- Poprawki: bezpieczny zapis własnych drużyn i meczów (nazwy z cudzysłowem), edycja meczu zachowuje dane, informacja o limicie meczów.
- Kod: podział `MainActivity.kt` na pakiety, testy jednostkowe zapisu danych, CI (GitHub Actions) z buildem APK i zrzutami ekranów.
- Zakup Premium pozostaje wyłączony.

## Wersje pośrednie redesignu (branch `redesign/matchly-2.0`)

### 2.0.0 — przygotowanie wydania
- Usunięty debugowy podgląd Design Systemu.
- README z aktualnymi zrzutami ekranów (generowanymi automatycznie — workflow „Screenshots”).

### 1.7.0 (versionCode 10) — Etap 8–9: onboarding i ikona aplikacji
- Onboarding (2 strony): logo i korzyści, instrukcja dodania widgetu; „Pomiń” / „Dalej” / „Rozpocznij”. Pokazywany raz — nowym użytkownikom i raz po aktualizacji (nowy klucz `onboarding_v2_done`, istniejące ustawienia bez zmian).
- Nowa ikona aplikacji (tarcza: piłka + M, bez napisu) — ikona adaptacyjna, okrągła, wersja monochromatyczna (ikony tematyczne Android 13+). Plik 512 px do Google Play: `docs/brand/play-store-icon-512.png`.
- Widgety bez zmian.

### 1.6.0 (versionCode 9) — Etap 7: Premium, O aplikacji, Polityka prywatności
- Ekran Premium: lista korzyści z ikonami, dyskretna karta, informacja o aktywnym Premium. Zakup nadal wyłączony (jak w 1.0).
- O aplikacji: nowe logo, wersja, licencje (Manrope OFL 1.1, Material Symbols Apache 2.0, football-data.org).
- Polityka prywatności: nowy układ, poprawione polskie znaki, wersja angielska. Treść bez zmian.
- Przycisk wstecz w nagłówkach podstron „Więcej”.
- Porządki: usunięte nieużywane komponenty i paleta sprzed redesignu (`CommonComponents.kt`, `LegacyColors.kt`).
- Widgety bez zmian.

### 1.5.0 (versionCode 8) — Etap 6: ustawienia i konfiguracja widgetów
- Ekran „Ustawienia” przeprojektowany (tylko ekran w aplikacji — wygląd widgetów bez zmian): sekcje w kartach, przełączniki w kolorach marki, ikony wektorowe zamiast emoji.
- Funkcje Premium oznaczone dyskretnie („Dostępne w Premium”, odznaka Premium); zablokowane opcje przygaszone.
- Kolor tła widgetu: próbki z zaznaczeniem i opisem dla czytników ekranu — zapisywane wartości kolorów bez zmian.
- Ikona wyjazdu: kafelki z ikonami (samolot / autokar / auto), kłódka przy opcjach Premium.
- Własna grafika: podgląd, przyciski „Wgraj / Zmień / Usuń”, nowe okno oświadczenia; przycisk nieaktywny, gdy nie wybrano drużyny.
- Język: przełącznik Polski / English.
- Potwierdzenie „Zapisano” jako dymek na dole ekranu.
- Przycisk wstecz w nagłówku (powrót do „Więcej”).
- Teksty w PL i EN. Klucze ustawień bez zmian. Widgety bez zmian.

### 1.4.0 (versionCode 7) — Etap 5: terminarz i formularz meczu
- Zakładka „Mecze” przeprojektowana: karta drużyny z licznikiem i paskiem limitu, karty meczów z blokiem daty, godziną, typem (dom/wyjazd) i kanałem TV (Premium).
- Pusty terminarz: stan „Brak meczów” z przyciskiem „Dodaj mecz”.
- Nowy formularz meczu: przełącznik Dom/Wyjazd, podgląd „gospodarz vs gość”, pola wyboru daty i godziny, pickery w kolorach marki.
- Poprawka: edycja meczu zachowuje rywala i typ meczu (w 1.0 formularz edycji startował pusty).
- Poprawka: dotknięcie „+” po osiągnięciu limitu meczów pokazuje informację o limicie (w 1.0 nic się nie działo).
- Design System: `MatchlyPickerField`, `MatchlySegmentedControl`; okna `MatchlyDialog` przewijają się na małych ekranach.
- Teksty w PL i EN. Zapis meczów i limity bez zmian. Widgety bez zmian.

### 1.3.0 (versionCode 6) — Etap 4: Drużyny
- Ekran „Drużyny” przeprojektowany: tytuł, nowa wyszukiwarka, sekcje z ikonami (Ulubiona, Moje drużyny, Popularne, Reprezentacje, kluby A–Z), listy w kartach, znak drużyny ze skrótem.
- Karta obserwowanej drużyny z podpowiedzią „Przytrzymaj, aby zarządzać” (dostępna też dla czytników ekranu).
- Nowy formularz dodawania i edycji własnej drużyny (pola z etykietami, walidacja nazwy).
- Nowe okna dialogowe (usuwanie, zamiana obserwowanej drużyny, akcje własnej drużyny, limit) — komponent `MatchlyDialog`.
- Design System: `MatchlySearchField`, `MatchlyDialog`.
- Teksty ekranu w PL i EN. Logika wyboru, limitów i zapisu bez zmian. Widgety bez zmian.

### 1.2.0 (versionCode 5) — Etap 3: nawigacja i ekran główny
- Dolna nawigacja: Start, Drużyny, Mecze, Więcej — zastępuje menu hamburgerowe.
- Zakładka „Więcej”: Ustawienia, Premium, O aplikacji, Polityka prywatności (+ podgląd Design Systemu w debug).
- Zakładka „Mecze” bez własnej drużyny: pusty stan z przyciskiem dodania drużyny.
- Nowy nagłówek marki: logo, nazwa, oznaczenie Premium/Free w prawym górnym rogu (wszystkie ekrany).
- Nowy ekran główny: powitanie, karty „Obserwowana” i „Własny terminarz” z najbliższym meczem, szybkie akcje (Dodaj mecz, Dodaj drużynę, Widgety, Ustawienia).
- Instrukcja dodawania widgetu przeniesiona do okna „Widgety”.
- Nowe teksty w PL i EN (`strings.xml`).
- Przycisk „Wstecz”: podstrony „Więcej” wracają do listy „Więcej”, pozostałe zakładki do Startu.
- Widgety bez zmian.

### 1.1.0 (versionCode 4) — Etap 2: Design System
- Design System aplikacji (`ui/theme/MatchlyTheme.kt`): paleta granat/złoto z briefu, typografia Manrope, odstępy, zaokrąglenia, rozmiary.
- Motyw Material 3 nałożony na całą aplikację — font Manrope i nowe kolory na wszystkich ekranach.
- Komponenty bazowe (`ui/components/MatchlyComponents.kt`): karta, przyciski, nagłówek sekcji, wiersz listy, przełącznik, pole formularza, oznaczenie Premium, stany pusty/ładowanie/błąd.
- 34 ikony wektorowe (Material Symbols Rounded) przygotowane do zastąpienia emoji.
- Ekrany: usunięte ciężkie gradienty (jednolite tła i przyciski), stonowane złoto, ciemne paski systemowe.
- Nowe logo w nagłówku aplikacji (osobny plik `matchly_logo_app` — widgety nadal używają dotychczasowego logo).
- Debug: ekran podglądu Design Systemu (menu → „Design System (debug)”).
- Widgety bez zmian. Układ ekranów bez zmian (redesign ekranów od etapu 3).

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
