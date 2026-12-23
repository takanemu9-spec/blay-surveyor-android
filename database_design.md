# BLAY SURVEYOR — Database Design V1

## V1 tables
- projects: project identity, location, type, coordinate system, timestamps.
- survey_points: point code and XYZ coordinates, linked to project.
- instruments: manufacturer, model, serial number, instrument type.
- survey_sessions: field session metadata, instrument and operator references.
- observations: raw horizontal/vertical angles, slope distance, backsight/foresight and raw payload.

## Data integrity rules
1. Preserve raw observations; never overwrite them with adjusted coordinates.
2. Store units explicitly (degree/DMS, meter, gon where applicable).
3. Store coordinate reference/system metadata per project.
4. Use decimal values (Double) for calculations; define precision at import/export boundaries.
5. Keep project data local by default. Backup/export is user initiated.

The initial scaffold implements `projects`. The remaining tables are added alongside their feature modules.
