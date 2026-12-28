# Dynox Stłuczka & Oświadczenie PDF (`com.dynox.crashreport`)

A calm, offline-first Android companion app for road collisions — part of the **Dynox / AutoAI Labs** ecosystem.

## Features
- **SOS 112** — quick 112 dial shortcut, 6-step on-scene checklist, and direct link to verify Polish OC insurance in UFG.
- **Accident Statement PDF (A4)** — templates in `PL`, bilingual `PL / DE`, and bilingual `PL / EN`, with instant preview and sharing via `FileProvider`.
- **Offline Document OCR** — on-device ML Kit text recognition extracts license plate, ISO 3779 VIN, insurer, policy number, and expiry date from registration cards and OC policies.
- **Vector Collision Sketch** — road presets (straight, crossroads, roundabout, parking), draggable/rotatable vehicles A & B, freehand arrow drawing, embedded as vector graphics in the PDF.
- **My Driver & Car Profile** — saved locally via DataStore and applied with 1 tap as Victim (B).
- **Privacy-first** — zero runtime permissions, zero `INTERNET` permission, zero ads, zero tracking.

## Local Build & Verification
```powershell
.\gradlew.bat :app:detektMain :app:lintDebug :app:testDebugUnitTest :app:assembleDebug :app:assembleRelease --no-daemon "-Pkotlin.compiler.execution.strategy=in-process"
```
