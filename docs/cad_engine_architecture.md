# BLAY CAD V6 — CAD and survey architecture

## Product target
BLAY CAD V6 is a survey-engineering workspace. It combines CAD viewing/editing with field-survey computations and geospatial context.

## Layers
1. **Presentation** — Jetpack Compose workspace, tool palettes, properties, layer manager, command input.
2. **CAD domain** — drawing document, entity model, selection, snapping, units, viewport, undo/redo.
3. **Format adapters**
   - DXF: current Kotlin ASCII reader/writer; expand entity coverage and round-trip tests.
   - DWG: native vendor SDK adapter behind `DwgEngine`. DWG is a proprietary binary format; never pass DWG bytes to the DXF parser.
4. **Survey domain** — local-grid coordinates, polar observations, traverse adjustment, leveling, area/distance/azimuth, stakeout.
5. **Geo bridge** — explicit CRS/datum metadata, WGS84 transformation, raster/orthophoto georeferencing.
6. **Persistence/reporting** — project-scoped drawings, observations, calculation provenance, CSV/XLSX/PDF exports.

## Native DWG decision
The Android app does not currently contain a licensed DWG SDK. The integration seam is defined in `cad/nativeengine/DwgEngineContract.kt`. A vendor Android AAR/JNI library and valid licence are required before native DWG open/save can be implemented. Candidate SDKs must be evaluated for Android ABI support (arm64-v8a), Kotlin/Java API, DWG versions, editing/save support, font support, offline use, redistribution terms, and runtime royalties.

## Survey-first workflows
- Import XYZ/CSV with declared coordinate system and units.
- Plot observations as CAD points and build lines/polylines from point order.
- Compute polar coordinates from station + azimuth + horizontal distance.
- Compute polygon area, distance, and azimuth.
- Reduce levels using backsight/foresight observations.
- Keep raw observations immutable and store calculated output with method, units, CRS, timestamp, and source file.

## Implementation status
- Existing CAD viewport and basic DXF ASCII reader/writer remain the current renderer/format implementation.
- Survey computation primitives are being introduced in `survey/SurveyComputationEngine.kt`.
- Native DWG is an explicit integration contract only; it is not yet an operational DWG engine.
- Next: wire survey computations to UI/import flows, add unit tests, extend DXF entity support, then integrate a licensed DWG SDK.
