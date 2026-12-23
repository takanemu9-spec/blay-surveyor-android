# BLAY CAD Engine — Architecture V1

## Layers
- `cad/model`: neutral drawing model (entities, points, layers).
- `cad/io`: DXF reader/writer and format adapters.
- `cad/engine`: world/screen transforms and viewport.
- `feature/cad`: Compose viewport and tool interaction.
- Future `cad/commands`: undo/redo command stack, snapping, trimming, offset, dimensions.

## Initial implemented scope
- 2D viewport grid and pan/zoom gestures.
- In-memory entities: LINE, LWPOLYLINE, CIRCLE, POINT.
- ASCII DXF import for LINE, POINT, CIRCLE, LWPOLYLINE.
- ASCII DXF export for the same entities.
- Basic LINE and point creation in the canvas.

## Known limitations
- DXF parser is a first-pass ASCII parser; it does not yet cover blocks, inserts, hatches, dimensions, splines, arcs, XREF, layouts, linetypes, text styles, binary DXF or all header/table metadata.
- Current canvas uses a simple world/screen transform and is not yet production CAD-grade.
- The document picker currently routes DWG through a `DwgReader` adapter. No native DWG decoder is bundled.
- Full DWG read/write requires an appropriately licensed SDK and Android native binaries, or a supported conversion service. ODA publishes Android examples and a Drawings SDK; confirm membership, supported ABI/version, redistribution and commercial terms before integration.
- The UI prototype's file-type detection should be hardened using ContentResolver metadata before release.
