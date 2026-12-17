# Experimental iOS 16 build

Based on Music Assistant mobile-app upstream commit `5bc05d0b6ab3f936fff95166815e6daba3c1600c`; original source and license retained. This is an unofficial experiment, not a verified working port.

The app deployment target is lowered from 18.5 to 16.0, and the WebRTC build phase respects CODE_SIGNING_ALLOWED=NO. The manually dispatched iOS 16 workflow attempts an unsigned device build and packages Payload as IPA. No successful build or device test is claimed; unsupported APIs, binary minimum OS versions, dependency requirements and runtime behavior remain to be investigated using real compiler output and device testing. Manual workflow dispatch requires the workflow file to exist on the repository default branch; select the work branch in the dispatch UI after that prerequisite is met.

## Build 56: sideload-safe startup (2026-11-10)

The iOS 16 crash report identified `INPreferences.assertThisProcessHasSiriEntitlement` → `requestSiriAuthorization` → `iOSApp.init` as the SIGABRT path. A temporary device probe skipping only that authorization request kept the previous build alive for 30 seconds; this does not validate playback, server connectivity, Siri or CarPlay. The probe's original unload timed out; cleanup subsequently terminated only the verified MusicAssistantClient test PID 11723 and confirmed that PID was absent, so no process-local probe survives in that process.

Build 56 removes the launch-time Siri authorization request without removing intent handlers, usage descriptions, media intents or CarPlay integration. Properly entitled installations may enable Siri through system Settings; unentitled sideloads are not granted Siri capability by this change. No replacement Siri authorization-status query is made at launch. This build still needs independent installation and runtime acceptance testing.

The IPA is not Apple-signed. TrollStore's installation and signing treatment, nested framework entitlements, CarPlay entitlements, and the device/OS exploit compatibility must be verified independently. Do not assume CarPlay works. The workflow does not install or deploy.

## Build 95: native sheets, lyrics seeking, credits (2026-12-14)

Build 95 turns the three interactions that still behaved like Android widgets into native-style
bottom sheets that close on selection, and records the authorship in the app itself.

- **Playback mode**: the shuffle/repeat `AlertDialog` with "✓ " text prefixes and hardcoded
  Chinese strings is replaced by a sheet listing both server axes at once — order (in order /
  shuffle) and repeat (off / repeat all / repeat one). Each row applies the exact target mode
  and closes the sheet; tapping the mode that is already active sends no request. The two axes
  remain independent.
- **Playback history**: the centered dialog became a bottom sheet with a close affordance, a
  refresh action in the header, tap-to-play rows, and a per-row overflow menu that plays the
  track now or appends it to the queue without closing the sheet. Status lines are localized
  through resources instead of strings built in the view model.
- **Lyrics**: tapping a synced line seeks the player to that line (global LRC offset accounted
  for), dragging the list suspends auto-follow and shows a "back to current line" button, and
  the compact player's live lyric line opens the lyrics sheet.
- **iOS instead of Android**: history and mode use `ModalBottomSheet`; the settings back button
  uses a chevron; the car settings section is titled CarPlay on iOS; the Android 12 hint and
  the Android-only car label no longer appear on iOS.
- **Credits**: Settings now contains a "Credits and source" card naming the upstream
  `music-assistant/mobile-app` project and its contributors, the Music Assistant server, the
  Kotlin/Compose toolkits, the Apache-2.0 license, and `knight914` as the second author of this
  iOS 16 port. The build stays unofficial.

Compilation, Kotlin/Native tests and the unsigned IPA are produced by
`.github/workflows/ios16-unsigned.yml`. Device appearance, gesture feel and VoiceOver
behavior still need an installed build; source-level tests do not establish them.

## Build 97: restore the Now Playing app registration (2026-12-14)

Build 80 (`Align iOS scene activation and verify unsigned IPA`) changed
`application(_:configurationForConnecting:)` to let SwiftUI supply the phone scene and, in the
same commit, deleted `UIApplication.shared.beginReceivingRemoteControlEvents()` from
`iOSApp.init()` — a call upstream keeps under the comment "Required for apps to appear in
Control Center / Must be called for remote control events to work". Read-only device evidence on
build 95: the lock-screen media card renders MA's artwork and title, but tapping the control
centre / Dynamic Island card leaves the user in SpringBoard, because no Now Playing app is
registered for SpringBoard to reopen.

Build 97 restores exactly that one line and nothing else: the SwiftUI `WindowGroup` / scene
configuration from build 80 is unchanged, `NativeAudioController.activatePlayback()` still
activates the audio session on real playback, `NowPlayingCoordinator` / `NowPlayingInfoStore`
continue to publish one continuous Now Playing dictionary across track changes, and no media
tap is routed through `musicassistant://` deep links. The UI work from builds 94–95 (mode/history
sheets, lyric seeking, credits) is unchanged.

Device regression still required: local playback → tap Dynamic Island, lock-screen card, cold
launch, and the remote-player case. Compile and unit tests do not establish those outcomes.

## Build 99: interaction polish on top of 97 (2026-12-14)

- The collapsed mini player no longer opens the lyrics sheet when the live lyric line itself is
  tapped; a tap anywhere on the bar expands the player, as expected on iOS. Lyrics keep their
  explicit entry points in the full player (lyrics button, artwork tap).
- The playback-history sheet dismisses with a plain Done button instead of a Material close glyph.
- Everything else stays at build 97: playback mode sheet, history rows with play/queue actions,
  synced-lyric seeking, credits section, and the exact install identity documented in
  [docs/IOS16-EXACT-SIGNING.md](docs/IOS16-EXACT-SIGNING.md).

Device acceptance is still required; tests do not cover gesture feel.

## Build 102: lyrics header and iOS capsule badges (2026-12-14)

- The lyrics sheet now carries the track title and artist above the lines, so a sheet opened
  from a remote player is identifiable without closing it.
- Player status badges (sleep timer / autoplay / crossfade) use a translucent surface capsule
  with the theme's on-surface variant text instead of a black scrim with tinted text, which read
  as dark Android chips on light artwork.
- No change to playback, queue handling, or the media session; install identity and the two
  package modes are unchanged (see docs/IOS16-EXACT-SIGNING.md).

## Build 103: iOS touch feedback and tab bar (2026-12-14)

- Ripples are disabled app-wide (`LocalRippleConfiguration` = null) and dialogs/sheets use
  system-sized corners (14/16 dp) instead of M3's 28 dp. Ripple was the most visible Android
  remnant on every tap.
- The bottom bar drops the M3 pill indicator for a transparent item background with the accent
  colour on the selected icon/label, a 0.5 dp hairline above the bar, and `labelSmall` text —
  the shape of an iOS tab bar.
- Playback, queue, media session and install identity are untouched.

## Build 105: sheet colours and queue capsule (2026-12-14)

- Playback mode and listening history sheets use the system sheet surface, 16 dp top corners
  and a lighter scrim instead of a stark white M3 surface with a heavy dim.
- The queue toggle is a quiet 44 dp capsule in the sheet background colour with an 18 dp chevron,
  not a filled primary Button; expansion uses a 200 ms tween with clipped layout instead of the
  default spring resize, which janked while the queue list measured.
- History title shortened to "Recently played (N)" so it no longer ellipsises next to the
  refresh and Done actions; "Play all" is a tonal button.

### Build 105 CI note

macOS-26 build jobs were cancelled three times after 15 minutes with no runner assigned, while
the test job on the same label completed. The device build job alone now requests `macos-15`;
nothing in the sources changed between 104 and 105.

## Build 106: artwork-driven player wash (2026-12-15)

- The player page paints a wash of the artwork's extracted dominant colour over the plain
  surface (45% at the top, fading to transparent) instead of two fixed container tokens, so the
  page colour visibly follows the current cover.
- The queue capsule is a translucent surface (55%) rather than an opaque container, so it picks
  up the same wash and reads as dynamically coloured.
- Requires the existing dynamic-colours setting; when it is off the same code falls back to the
  accent container colour.

## Build 107: one mini-player surface, tighter dots (2026-12-15)

- The floating mini player paints the plain surface with a 0.5 dp outline instead of a tonal
  container, so its colour is identical on every page and no longer shifts with the backdrop.
- Pager dots use one hue (on-surface, current at full strength) at 5/3 dp and an 8 dp band with
  no extra top padding, removing the empty strip above the player header.

## Build 108: plain shelf rows, large settings title (2026-12-15)

- Discover shelf tiles no longer sit on a filled `surfaceVariant` card; they render on the page
  background like an iOS media shelf.
- Settings uses a compact action row plus an iOS large title (`headlineLarge`) instead of a
  Material `TopAppBar`.
- The pager dot strip is hidden on the expanded player (it stays above the mini player), so the
  empty band that used to hold it is gone.

## Build 109: collapsed player keeps one colour (2026-12-15)

The artwork wash from build 106 also painted the collapsed player inside the floating bar, so the
mini player changed colour with the cover. The wash is now applied only while the player is
expanded; collapsed it is the neutral surface plus its outline, identical on every page.

## Build 111: one artwork wash for the whole mini player (2026-12-15)

The collapsed player and the pager dots above it now share a single artwork-derived wash painted
on their common container, so the entire floating bar changes colour with the cover instead of
showing a white dot strip over a tinted bar. Expanded, the page itself carries the wash including
the top safe-area strip.

## Build 112: flat artwork tint on the collapsed bar (2026-12-15)

Pixel sampling on build 111 showed the collapsed bar and its dot strip were both effectively
white: the page gradient fades to transparent by the time it reaches the bottom of the screen.
The collapsed bar now uses a flat 55% artwork tint across its whole container, so the dots and
the bar share one visible colour; the expanded page keeps the fading wash.


## Build 116: large titles and capsule selectors (2026-12-16)

- New `IosLargeTitleBar`: a 44 dp action row plus a 34 pt left-aligned title with optional
  subtitle. Used on Discover and on library/browse screens; search-first screens keep their
  search field instead.
- Sort, category-filter and player-selection chips now use `IosChip` (accent-tinted capsule),
  with an `enabled` state for "transfer music".
- No chevrons were added to list rows: tapping a row plays/opens, so an arrow would imply
  navigation that does not exist.

## Build 117: declare zh-Hans so iOS offers per-app language (2026-12-16)

`CFBundleLocalizations` listed `zh-CN` but not the standard `zh-Hans` / `zh-Hans-CN`, and the bundle
only ships `en.lproj`. Certificate-based installers that re-evaluate the bundle's localizations fell
back to English. The plist now declares both Chinese identifiers and enables
`CFBundleAllowMixedLocalizations`, which makes iOS show Settings → Music Assistant → Language and
keeps the Compose `values-zh-rCN` resources selected.
