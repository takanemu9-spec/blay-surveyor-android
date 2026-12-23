# BLAY MAP ENGINE — implementation notes

## Locked product decisions
- Native Android Kotlin + Jetpack Compose only.
- Basemap: Google Satellite; user orthophoto import.
- Terrain visual modes: TIN, contours, elevation color, hillshade.
- Outputs: in-app display and survey-data exports to DXF, Excel-compatible CSV/XLSX, and PDF. Google imagery is excluded from every export.

## Current foundation
`feature/map/MapWorkspaceScreen.kt` hosts the native Google Maps SDK using `MapView`, supports JPG/PNG selection via Storage Access Framework, and positions an imported image as a `GroundOverlay` from user-entered WGS84 bounds.

`terrain/TerrainEngine.kt` implements IDW interpolation to a regular grid, marching-squares contour segments, and hillshade intensity. These are survey-derived computations and do not read elevations from Google imagery.

## Next engineering increments
1. Replace manual bounds with world-file (JGW/PGW) parsing and GeoTIFF metadata reader.
2. Build a geospatial transform layer (WGS84 / UTM zone selection) and validate axis order/units.
3. Implement constrained Delaunay triangulation and TIN mesh renderer.
4. Render contours, elevation raster, and hillshade as independent overlays with opacity controls.
5. Implement deterministic exports: DXF entities, spreadsheet rows (X,Y,Z), and PDF report. Export code must never snapshot or embed Google map tiles.
6. Add instrumentation/unit tests for coordinate transforms, interpolation, contour extraction, and export content.

## Google imagery policy guardrail
Google Satellite is a display-only basemap. Do not cache/download tiles, trace or derive survey elevations from them, or embed them in static exports. Survey geometry is independently derived from field XYZ observations. User-owned orthophoto can be stored/exported subject to its license.
