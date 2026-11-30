# ASHA Voice Register (Android)

A mobile-first, voice-first Android app (Kotlin + Jetpack Compose + Material 3) designed for ASHA community health workers to record home visits hands-free in Indian languages and code-mixed speech.

## Safety Design

1. **No Diagnosis, No Medicines, No Doses**:
   - The app **never** diagnoses a condition, **never** names a disease, and **never** recommends a medicine or dosage.
   - Gemini (`gemini-3.8-flash` via Firebase AI Logic) is restricted strictly to transcribing speech and extracting structured observations (names, numbers, dates, and normalized symptom keys).
   - `SafetyFilter` (`com.example.lib.SafetyFilter`) post-filters any AI-extracted free text and dynamic translations against a deny-list of disease, diagnosis, and medication terms, falling back to static safe templates if triggered.
2. **Deterministic Warning Engine**:
   - All referral flags are evaluated purely in Kotlin by `WarningEngine.evaluateWarnings(record, patientHistory)` (`com.example.lib.WarningEngine`).
   - Every warning message is rendered from static, pre-reviewed templates in `com.example.i18n` phrased strictly as observed signs + *"Please refer to the health centre today."*
3. **Explicit Confirmation Gate**:
   - No visit record or new patient is ever saved without explicit user confirmation (`Yes`), and spoken corrections merge only the changed fields.
   - Poor or empty audio prompts a clear retry message instead of guessing.

## Native-Speaker & Clinical Review Requirement

All 13 bundled language dictionaries (`StringsMain1.kt`, `StringsMain2.kt`, `StringsMain3.kt`) and the 10 on-demand translated languages (`MORE_LANGUAGES`) are marked:
> **Safety-critical text. Must be reviewed by native speakers and a health professional before real use.**

Before any field deployment, native speakers and qualified public-health professionals must verify every spoken prompt, symptom label, and warning template for regional accuracy and clarity.

## Demo Mode

All data lives in memory only (`AshaViewModel` + `DemoData`). Five fictional patients with 14 days of sample visits and follow-ups are pre-loaded relative to today's date, accompanied by a dismissible *"Demo data. Not real patients."* banner.
