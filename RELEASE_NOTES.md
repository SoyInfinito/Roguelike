# Release v0.2.0

Release date: 2025-10-13

Summary
- Implemented Field-of-View (FOV) using recursive shadowcasting so the player only sees nearby tiles.
- Added `FOV_RADIUS` constant and `visible`/`explored` tile tracking.
- Persist bumped-wall markers: when the player tries to move into a wall it is marked with 'X' and stays marked (explored).
- Show adjacent walls as '+' when visible to help navigation.
- Added HUD message "You hit a wall" when the player bumps into a wall (including map boundary walls).
- Hardened BSP splitting and room carving logic to avoid invalid random ranges.
- Cleaned up repository (added `.gitignore`, removed tracked build artifacts).

Notes
- Controls: W/A/S/D to move, Q to quit.
- This tag represents the "FOV + UI" milestone.
