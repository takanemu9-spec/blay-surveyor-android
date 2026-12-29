# BLAY SURVEYOR

Native Android surveying and engineering application built with Kotlin, Jetpack Compose, Room, and Android SDK.

## Build toolchain (verified CI configuration)

The repository's GitHub Actions workflow currently builds with:
- JDK 17 (Temurin)
- Android SDK Platform 36
- Android Build Tools 36.0.0
- Gradle 8.13
- Android Gradle Plugin 8.13.2
- Kotlin 2.2.21
- Android compileSdk / targetSdk 36; minSdk 26

Use the same versions when building locally. The project currently uses the Gradle command installed by CI; a Gradle wrapper is not committed yet.

## Build and test

From the repository root with Android SDK configured:

```bash
gradle --no-daemon :app:testDebugUnitTest
gradle --no-daemon :app:assembleDebug
```

APK output: `app/build/outputs/apk/debug/app-debug.apk`.

GitHub Actions runs the JVM unit tests before assembling the debug APK. The build requires no Google Maps API key; without a configured key, Google Maps-based features may not display a Google basemap.

## Current implemented scope

- Compose dashboard and project persistence using Room.
- CAD model and viewport, initial editing tools, ASCII DXF import/export, and a geometry snap engine.
- Survey calculation primitives: polar coordinate computation, distance, azimuth, polygon area, and HI leveling.
- Terrain processing primitives: IDW interpolation, marching-squares contour segments, and hillshade values.
- Map workspace with online map tiles and manual WGS84-bounds JPG/PNG orthophoto overlay.

## Known limitations (not claims of completed functionality)

- DWG native decoding is not enabled; the adapter reports that a licensed/vendor native engine is required.
- DXF reader supports LINE, POINT, CIRCLE, and LWPOLYLINE only. It is not a full AutoCAD-compatible DXF implementation.
- The map workspace currently uses online tiles. It is not yet an offline basemap cache.
- Orthophoto import is JPG/PNG with manually entered WGS84 bounds; GeoTIFF/world-file georeferencing is not implemented.
- Terrain algorithms exist as processing primitives; full TIN generation and map overlay rendering are not yet integrated.
- Total Station hardware adapters, complete traverse adjustment, and production Excel/PDF report generation remain follow-up work.

## Release discipline

Do not merge changes into `main` until CI passes, the APK is generated, and regression checks have been reviewed. Keep original project data and Room database migrations backward-compatible.
