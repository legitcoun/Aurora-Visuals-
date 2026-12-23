# Aurora Visuals
Kliencki mod Fabric (Minecraft 1.21.4) z wizualami PvP i tekstami piosenek.

## Budowanie na GitHubie
1. Utwórz nowe repozytorium i wrzuć CAŁĄ zawartość tego folderu (razem z `.github`).
2. Zakładka Actions → build → poczekaj na zielony ptaszek.
3. Pobierz artefakt `aurora-visuals`, rozpakuj i wrzuć `.jar` do `.minecraft/mods`.

Wymagane: Fabric Loader i Fabric API dla 1.21.4.

## Sterowanie
- Prawy Shift: menu (efekty, muzyka, motyw, edycja HUD)
- Edit HUD: przeciągaj elementy; PPM na pustym polu: włączanie/wyłączanie; PPM na elemencie: rozmiar i przezroczystość
- `/aurora song wykonawca tytuł` – ręczny wybór piosenki (zegar rusza od komendy)
- `/aurora auto` – powrót do automatycznego wykrywania
- `/aurora offset 500` – przesunięcie tekstu w ms (dodatnie = szybciej)

## Lyrics
Teksty z lrclib.net (mod wysyła tam tytuł i wykonawcę). Windows: mod uruchamia
skrypt `media.ps1` (PowerShell z `-ExecutionPolicy Bypass`), który tylko odczytuje
aktualnie grający utwór. Linux: wymaga `playerctl`. macOS: tylko tryb ręczny.

Serwery mają własne zasady dotyczące modów (np. Target HUD, keystrokes) – sprawdź je.
