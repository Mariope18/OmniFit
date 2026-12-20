# OmniFit

App mobile nativa **Kotlin Multiplatform (KMP) + Compose Multiplatform** per allenamento, gestione schede (`Personale` / `Coach`), stima **1RM** (Epley + RIR/RPE) e **composizione corporea** (formula U.S. Navy).

## Architettura

- **`:shared`** — Modelli `@Serializable`, Room KMP (SQLite offline-first), DataStore Preferences, e logica pura multiplatform (Android, JVM, iOS):
  - Catalogo esercizi e matcher fuzzy (`CatalogMatcher`)
  - Parser e serializzatore bidirezionale stile **Google Keep** (`KeepWorkoutParser`)
  - Conversione universale `RIR ↔ RPE` (`EffortScaleConverter`)
  - Generatore mesocicli con scarico automatico (`MesocycleGenerator`)
  - Resolver cronologico Diario, placeholder precedenti e serie 1RM (`ExerciseHistoryResolver`)
  - Calcolatore `1RM` stimato Epley + RIR (`OneRmCalculator`)
  - Calcolatore composizione corporea U.S. Navy uomo/donna (`BodyCompositionCalculator`)
- **`:composeApp`** — UI nativa Compose Multiplatform (Android-first, pronta per iOS).

## Flusso Branch

- `feat/*` → **`test`** (collaudo APK su telefono e bugfix) → **`main`** (solo versioni stabili).

## Comandi Principali

```bash
# Test unitari e di integrazione sul modulo condiviso
./gradlew :shared:jvmTest

# Build APK Android di debug
./gradlew :composeApp:assembleDebug
```

## Roadmap

1. **M1 · Repo & Core KMP** *(su `test`)* — Setup progetto, modelli, parser Keep bidirezionale, formule 1RM / U.S. Navy / RIR↔RPE, test automatici e CI GitHub Actions.
2. **M2 · Storage Offline & Design System** *(su `test`)* — Room KMP (SQLite), DataStore, temi *Dark Sportivo* + *Material 3 Expressive*, navigazione 4 tab, schermate separate Profilo e Impostazioni.
3. **M3 · Modalità `Personale` & `Seduta`** *(su `test`)* — Catalogo + esercizi custom, editor `Card ↔ Testo Keep`, Wizard Mesociclo 3 passi, `Seduta` completa con tastierino rapido, cronometro isometrico, 3 livelli di note e Diario inline.
4. **M4 · Timer Lock Screen, `Progressi`, `Misure` & `Calendario`** *(su `test` · APK `v0.4.0-test`)* — `ForegroundService` Android con controlli `-15s / +15s / Salta` e audio ducking, grafici 1RM Canvas filtrabili, Card Composizione Corporea U.S. Navy + misure opzionali, calendario mensile interattivo.
5. **M5 · Firebase & Google Calendar** — Auth Google, Cloud Firestore (`users/{uid}`) e sync calendario `"Workout"`.
6. **M6 · `Coach` & Ponte `Personal Nutrition`** — Integrazione con skill `personal-trainer` e `sports-nutritionist`, rilascio `v1.0` su `main`.
