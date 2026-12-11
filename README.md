# Bibobus

Aplikacja Android do pomiaru spalania (Kotlin, Jetpack Compose, Room, działa offline).

## Co robi

- Przy tankowaniu wpisujesz: datę, przebieg, zatankowane litry i koszt w PLN (koszt można poprawić później w historii).
- Suwaki trybu jazdy miasto / trasa / autostrada, zawsze sumują się do 100%.
- Stan początkowy: przebieg i szacunek, ile paliwa jest w baku (nie musi być pusty ani pełny), plus pojemność baku.
- Tankowania nie muszą być do pełna.

## Jak liczymy spalanie

- **Dokładnie**: między dwoma tankowaniami do pełna. Suma litrów zatankowanych po poprzednim pełnym baku
  (łącznie z obecnym) dzielona przez przejechane kilometry.
- **Przybliżenie (~)**: gdy nie ma poprzedniego pełnego baku albo przy częściowym tankowaniu z podanym
  szacunkiem poziomu w baku: `(poziom wcześniej + zatankowane litry − poziom teraz) / km`.
- Częściowe tankowanie bez szacunku nie ma własnego wyniku, jego litry wchodzą do następnego.

Logika jest w module `core` (czysty Kotlin, testy JUnit), aplikacja w module `app`.

## Budowanie

```
./gradlew :core:test          # testy logiki
./gradlew :app:assembleDebug  # APK: app/build/outputs/apk/debug/app-debug.apk
```

GitHub Actions buduje APK przy każdym PR, gotowy plik jest w artefakcie `bibobus-debug-apk`.

## Dalsze pomysły

- Spalanie osobno dla miasta, trasy i autostrady (regresja z historii tankowań).
- Kilka pojazdów.
