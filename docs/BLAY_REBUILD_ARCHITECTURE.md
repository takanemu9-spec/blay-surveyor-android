# BLAY SURVEYOR Rebuild — Architecture Baseline

## Why this rebuild exists

The previous application placed CAD interaction, drawing state, pointer gestures, rendering and file operations in a large Compose screen. GIS was implemented as a WebView with a hand-built JavaScript tile renderer. Core engineering logic was not isolated into independently buildable Gradle modules. This made it difficult to verify whether a visible control was backed by a real engine.

The rebuild changes the application structure, not just the dashboard styling.

## Current module boundary

```text
BLAY SURVEYOR
├── app/                 Android shell, navigation, Compose screens
└── core/
    ├── cad/             CAD entities, viewport math, snapping, DXF I/O, DWG adapter contract
    ├── gis/             CRS/geodesy domain and WGS84 ↔ UTM projection
    ├── survey/          Survey coordinate calculations
    └── terrain/         Survey-derived terrain processing
```

The core modules are Android library modules so they can later host native rendering, platform adapters and instrument integration without pushing that code into Compose screens.

## Migration status

### Completed in this branch
- Extracted CAD model, viewport, snap engine, DXF reader/writer and DWG adapter contract from `app` into `:core:cad`.
- Extracted survey computation primitives into `:core:survey`.
- Extracted IDW, marching-squares contour and hillshade processing into `:core:terrain`.
- Extracted Room entities, DAO, database and repository into `:core:data`.
- Added `:core:gis` with WGS84/UTM forward and inverse projection.
- Added round-trip tests for GIS projection.
- Wired all five modules into Gradle and app dependencies.
- Kept existing package names to avoid breaking current Compose screens and test imports during migration.

### Not yet completed
- CAD Compose screen still needs decomposition into ViewModel, command controller, renderer, selection/modify services and tool panels.
- GIS screen still uses its existing WebView implementation. The new GIS core is a first domain boundary, not yet a replacement map renderer.
- Offline map packages/MBTiles, local tile cache and offline-first map UX are not yet implemented.
- CAD renderer still supports only the current four entity types; broad DXF entity coverage and native DWG remain separate work.
- TIN mesh generation/rendering, Total Station device adapters, GeoTIFF/world-file import and production report generation are not claimed complete.
- Instrumented tests on a physical Android device are still required.

## Non-negotiable engineering rules
1. A UI control is not considered implemented until it invokes a real domain operation and has a test.
2. Keep source files and database migrations backward-compatible unless a migration is explicitly supplied.
3. Keep DWG behind a vendor SDK adapter; never parse DWG bytes as DXF.
4. Store coordinate reference system, units and source provenance with project data.
5. Keep survey-derived elevation calculations separate from imagery. Do not infer terrain elevations from satellite imagery.
6. Do not merge to `main` or call an APK release-ready until CI and device-level checks pass.

## Next increments
1. Build and run all unit tests on this modular branch.
2. Extract CAD screen state and commands from Compose into a ViewModel/use-case layer.
3. Replace the WebView map implementation with a native map renderer and an explicit online/offline source strategy.
4. Add persistence/repository boundaries for drawings, layers, survey observations and GIS project metadata.
5. Add real CAD editing operations, selection/grips, OSNAP settings and renderer feedback.
6. Add device tests for import, edit, save, reopen, map interaction and offline behavior.
