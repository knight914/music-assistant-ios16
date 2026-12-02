# iOS system-volume geometry: automated scope and device validation

## Build91 evidence

At base HEAD `7d09737`, the archived Build91 `SystemMediaVolumeSliderTest` XML reports 6 tests, 1 failure, 0 skipped. `publicSliderAndThumbRectsStayCenteredInVolumeRowAfterResize` failed at `200x36` because the public slider rect was empty. The report is under `/var/minis/shared/deliveries/music-assistant-build91/tests` in the local delivery archive.

A headless simulator can have no native volume slider/usable volume route. A public `MPVolumeView` geometry hook does not guarantee a nonempty slider or thumb. Therefore the previous assumptions that native slider/thumb rectangles must be nonempty and that thumb positions at 0/0.5/1 establish rendered alignment were invalid for this environment. That test is replaced, not skipped or weakened into conditional native-render assertions. Build91 remains a historical failed run; no new simulator pass is claimed.

## Production contract

`centerNativeVolumeSliderRect(bounds, nativeRect)` is a deterministic, side-effect-free rectangle transformation used directly by `RowCenteredVolumeView.volumeSliderRectForBounds` on the actual superclass response.

- Nonempty native rectangle: preserve native x, width and height; set y to `bounds.origin.y + bounds.height / 2 - native.height / 2`.
- Preserve native horizontal insets; do not add `bounds.origin.x` a second time.
- Empty native rectangle (`CGRectIsEmpty`): return it unchanged, including its origin. Do not synthesize a slider, relocate an empty rectangle to an apparent center, or fabricate thumb geometry.
- No private subview lookup, native-volume writes, route/session manipulation or native availability workaround is introduced.

## Automated coverage

1. Pure geometry tests use explicit input and expected x/y/width/height tuples. Seven nonempty cases cover different row widths/heights, asymmetric native horizontal insets, native heights, positive/negative/nonzero bounds origins, fractional coordinates and a native rect taller than its row. They also assert vertical center and idempotence.
2. Empty-rect tests cover zero rectangles and zero-width/zero-height rectangles with nonzero origins; all four fields must remain unchanged.
3. The production factory/hook test compares every field against the policy applied to an actual superclass response for three sizes. Empty status must match the superclass unconditionally. This is wiring and empty-response behavior coverage only, not native slider availability, rendered centering or thumb-motion coverage. An unexpected mismatch is a failure, not a skipped/conditional assertion.
4. Existing native overlay, transparent background, interaction/accessibility, appearance-asset, Objective-C selector/KVO and observer-disposal tests remain intact. They do not prove rendered thumb alignment.
5. Mini volume remains removed: `CompactPlayerItem` has no volume control call. Its existing volume-capable fixture now additionally requires no range/slider semantics and no full-player volume container; previous/play/next and artwork assertions remain.

## Local verification status

Local source/diff checks passed (`git diff --check`). A Python arithmetic audit checked all seven explicit Kotlin geometry fixtures; static checks confirmed removal of the invalid native-thumb assumptions and preservation of the existing overlay/assets/KVO/disposal tests. These checks are not execution or compilation of Kotlin tests.

This local environment is Linux without `xcodebuild` or `kotlinc`; the changed Kotlin/iOS and Compose tests have not been compiled or run here. No CI, commit, push or installation was performed. Build91 archived results were not modified.

## Required manual device validation — NOT YET PERFORMED

On a physical iPhone with an actual system-media-volume route and a visible native slider:

- Open the expanded local-player volume row. Confirm the native track and thumb visually share the row center with speaker/value at normal size, after resize/rotation and at supported larger text sizes.
- Drag near minimum, midpoint and maximum; check vertical alignment and usable native gestures. Check RTL if supported. These are native rendered observations, not inferred from the helper's rectangles.
- Confirm a transparent player background without a rectangular Metal cut-out; verify hardware volume changes update the displayed value and opening/closing does not duplicate observers.
- Confirm the compact/mini player has no volume slider and retains artwork/text/previous/play/next. Check the expanded remote-player volume row is unaffected.

Record device, iOS version, audio route, dimensions/text size, observed result and screenshots separately. Until this check is performed, report **geometry policy covered by automated test source; native on-device rendered centering not validated**, not “native slider/track/thumb centering passed on simulator.”
