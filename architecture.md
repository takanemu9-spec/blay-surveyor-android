# Architecture

UI (Jetpack Compose) -> ViewModel -> Repository -> Room DAO -> SQLite

Domain calculation modules are pure Kotlin and must not depend on Android UI or Room.
Instrument adapters normalize each manufacturer's imported files into a common observation model.
Raw instrument data is retained beside normalized observations for traceability.
Offline-first is the default; synchronization is intentionally out of scope for V1 foundation.
