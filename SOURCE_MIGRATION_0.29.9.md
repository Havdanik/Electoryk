# Source migration 0.29.9

- Extracted original source archive, verified all entry CRC32 checksums, applied 48 existing workflow replacements exactly once; removed build-time Java rewriting.
- Original ZIP retained as historical backup; checked-in source is authoritative.
- Reject invalid dimensions, missing track IDs, invalid confidence, out-of-room centers and implausible vertical bounds before promotion. Preserve locked furniture and separate semantic tracks. Legacy coarse types are recognized when preventing duplicates.
- Wall placement requires wall association; unconfirmed placement defaults to FLOOR (not a definitive physical mounting classification).
- Future CI runs JVM tests before assembleDebug. Branch is intentionally outside push build triggers.
- No Gradle invocation or device test was performed for this migration. Validate full and fallback TFLite, real-camera coordinate alignment/rotation, frame rejection, footprint clipping, long scans, legacy project reload and exports before release. Current limits are conservative heuristics, not measured accuracy guarantees.

## Follow-up static hardening

Shared camera-to-mask coordinate mapping is used by live fusion and final opening classification. Invalid pixel coordinates are rejected rather than silently clamped. Invalid pose/intrinsics, inconsistent RGB timestamps, and invalid ray intersections are rejected. Wall placement is now a proximity/elevation heuristic using actual plan wall segments, not a semantic class or unpopulated parentWallId alone. Seven JVM regression test methods are prepared; not executed.
