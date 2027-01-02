# miuix-nav (vendored fork, phase 792)

Vendored copy of `miuix-nav` from Miuix **v0.9.5-rc07**
(`commonMain` + `androidMain` only, merged into one Android library source
set; Apache-2.0, copyright headers kept in every file). The app depends on
this module instead of the published `miuix-nav-android` artifact. All other
Miuix modules still come from Maven at the same rc07 version.

## Why

Expansion corner radius mismatch for a source card partially off-screen
(user report 2027-01-02): `NavOutlineMorph`'s `cornerScale` clearance
constraint treats the square corner cut by the host edge as a real source
corner, so the expanding container's corners stay near-square through the
second half and snap to the physical screen corner radius on settle. The
constraint lives in an `internal` class, so it cannot be patched from app
code, and copying the class into the app would duplicate it against the AAR.

Options considered: composite build against a Miuix checkout (not in this
repo, CI cannot build it), Gradle dependency substitution (still needs a
local module to substitute with — same thing), single-class override
(duplicate class). A vendored Android library module is the lowest-cost
option CI can build.

## Local changes vs rc07

1. `transition/internal/NavOutlineMorph.kt` — **the patch** (792, revised
   799 after device retest showed no visible change): planes pointing
   through an edge where the host cut the source card (partially off-host)
   are excluded from the `cornerScale` clearance constraint — the cut is
   not a real source corner, and its near-zero clearance strangled the
   radius to ~0.1x for the whole expansion. The 792 second-half fade of
   the constraint (`lerp(cornerScale, 1f, …)`) is kept as a backstop so
   the radius converges to the target (screen) corner radius instead of
   snapping at settle; alone it was too late (radius still ~8dp at
   progress 0.6). Fully visible sources are unchanged.
2. `core/NavSystemCornerRadius.kt` / `gesture/WindowNavigationEventBridge.kt`
   — `expect` declarations removed; the `.android.kt` actuals are plain
   functions in the same source set.
3. `build.gradle.kts` — plain Android library (no KMP targets), JVM 17
   (upstream publishes JVM 21; app/CI are 17), dependencies mapped to the
   AndroidX/JetBrains equivalents already used by the app plus the published
   `miuix-squircle-android`.

Everything else is byte-identical to rc07.

## Re-vendoring on a Miuix upgrade

1. From the Miuix clone at the new tag, copy `miuix-nav/src/commonMain` and
   `src/androidMain` Kotlin sources into `src/main/java/` (package paths
   preserved) and `androidMain/baselineProfiles/baseline-prof.txt` into
   `src/main/baselineProfiles/`.
2. Re-apply local changes 1–2 above (check whether upstream fixed the
   cornerScale issue first — if so, drop the fork and go back to the
   published artifact).
3. Bump the other Miuix modules in `gradle/libs.versions.toml` as usual;
   keep this module's version note here in sync.
