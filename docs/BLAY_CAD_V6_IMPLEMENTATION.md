# BLAY CAD V6 implementation plan

## Sprint 1 — survey core
- [x] Define coordinate and observation domain models.
- [x] Implement polar coordinate calculation (azimuth clockwise from north).
- [x] Implement polygon area, distance, azimuth, and HI leveling reduction.
- [x] Define an explicit native DWG engine boundary and safe unavailable state.
- [ ] Add unit tests and CSV/XYZ import validation.
- [ ] Connect results to CAD point/polyline entities.

## Sprint 2 — CAD workspace
- [ ] Layer table and visibility controls.
- [ ] Object selection, grips, snapping, properties.
- [ ] Undo/redo command history.
- [ ] DXF entity coverage and round-trip validation.
- [ ] Drawing units, UCS, coordinate readout, measurement commands.

## Sprint 3 — mapping and field integration
- [ ] CRS/datum selection and coordinate transformations.
- [ ] Orthophoto georeferencing and raster alignment.
- [ ] CAD/map synchronized view.
- [ ] Stakeout and as-built point workflows.

## Sprint 4 — native DWG
- [ ] Select a licensed SDK after cost/licence/Android ABI evaluation.
- [ ] Add vendor AAR and arm64 native libraries securely.
- [ ] Implement DwgEngine adapter and version compatibility checks.
- [ ] Verify DWG open, entity enumeration, editing, save, and round-trip on-device.

No DWG-native capability should be advertised until Sprint 4 is complete and tested with real DWG files.
