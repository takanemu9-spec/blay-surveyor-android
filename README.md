# BLAY SURVEYOR V1.0 — Foundation

Android-native surveying toolbox starter project.

## Included in this first foundation
- Jetpack Compose dashboard
- Dark field-oriented theme
- Room/SQLite local database
- Project creation and local project listing
- Initial architecture and database notes

## Build requirements
- Android Studio with a JDK 17-compatible setup
- Android SDK Platform 37 and Build Tools installed
- Gradle 9.6 / Android Gradle Plugin 9.4 compatible environment
- Internet connection for the first dependency sync

## Build APK
Open this folder in a compatible Android Studio, sync Gradle, then choose Build > Build Bundle(s) / APK(s) > Build APK(s).

APK output:
`app/build/outputs/apk/debug/app-debug.apk`

## Important
This is the foundation scaffold, not a finished surveying calculator and not yet a verified APK.
The first implementation persists projects locally. Survey calculations, Total Station import adapters,
coordinate tools, export, GPS, and report generation are subsequent milestones.

## BLAY MAP ENGINE (native Android)
- Google Satellite basemap via Google Maps Android SDK.
- Orthophoto JPG/PNG import through Android Storage Access Framework and native GroundOverlay.
- User supplies WGS84 south/west/north/east bounds for initial image georeferencing.
- Survey-derived terrain processing module includes IDW grid interpolation, marching-squares contour segments, and hillshade intensity calculation.
- Layer switches reserved for TIN, contours, elevation colors, and hillshade rendering.
- Google imagery is a basemap only and must never be included in exports. Export only survey-derived geometry/data and user-owned imagery where licensed.

### Google Maps setup
Set `MAPS_API_KEY` in the Gradle project properties (for example in `~/.gradle/gradle.properties`, not committed to Git) and enable Maps SDK for Android in Google Cloud. Billing and key restrictions are managed in the Google Cloud project. Without the key, the app can compile but the Google basemap will not load.

### Current implementation status
This is an early implementation scaffold, not a completed GIS/CAD product. TIN mesh rendering, raster georeferencing from world files/GeoTIFF, live terrain overlay rendering, full DXF/Excel/PDF export integration, and DWG native decoding remain follow-up work. The map screen currently imports JPG/PNG and positions it using manually entered WGS84 bounds.

## APK build pipeline
GitHub Actions workflow: `.github/workflows/android-apk.yml`. Add a repository Actions secret named `MAPS_API_KEY` containing the restricted Google Maps SDK for Android key, then run the workflow manually (Actions → BLAY SURVEYOR Android APK → Run workflow) or push to one of its configured branches. The resulting debug APK is uploaded as `blay-surveyor-debug-apk`.

The current execution container has no Android SDK or Gradle installation, so no APK has been compiled or verified in this session. The workflow is prepared but its first remote run is still required to confirm dependency/plugin compatibility and produce the APK.
