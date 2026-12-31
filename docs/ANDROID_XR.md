# Android XR Support (NuvioMobile XR)

NuvioMobile adds **progressive native Android XR support** directly inside the existing Compose Multiplatform + Media3 app using **Jetpack Compose for XR (`androidx.xr.compose`)** and **SceneCore (`androidx.xr.scenecore`)**.

There is no separate app or game engine. On phones, tablets, and iOS, spatial composables are skipped or no-op, leaving the 2D experience untouched.

## Architecture Overview

- **`androidApp/src/main/AndroidManifest.xml`**
  - Declares optional features (`android.software.xr.api.spatial`, `android.software.xr.api.openxr` with `android:required="false"`).
  - Sets `android.window.PROPERTY_XR_ACTIVITY_START_MODE` to `XR_ACTIVITY_START_MODE_HOME_SPACE` so browsing starts cleanly in Home Space.
- **`core/xr/`**
  - `XrModels.kt`: Capabilities state, stereo modes (`Auto`, `Mono`, `HalfSideBySide`, `FullSideBySide`, `HalfTopBottom`, `FullTopBottom`, `MvHevc`), theater environment modes (`Passthrough`, `Dimmed`, `CinemaDark`), screen size presets (`Compact`, `Standard`, `Cinema`, `Imax`), and composition locals (`LocalXrCapabilities`, `LocalXrSpaceController`, `LocalXrCinemaModeActive`, `LocalXrSidePickerHost`).
  - `XrStereoDetector.kt`: Filename/metadata/codec stereo detector with false-positive guards and aspect-ratio promotion for generic `SBS`/`OU`/`TB`/`TAB` tags.
  - `XrCinemaSizing.kt`: Aspect-ratio-matched cinema panel sizing (halving width for Full-SBS and doubling width for Full-TB so streams display without floating black bars).
  - `XrPlatform` (`commonMain` / `androidMain` / `iosMain`):
    - `ProvideXrEnvironment`: Reads `LocalSession` and `LocalSpatialCapabilities`, provides `XrSpaceController`, and hosts the single browsing `Subspace` (`SpatialMainPanel`) when in Full Space outside Cinema mode.
    - `PlatformSpatialDialog`: Renders `SpatialDialog` in Full Space and falls back to Compose `Dialog` elsewhere.
    - `PlatformOrbiter`: Wraps Jetpack XR `Orbiter` using `OrbiterPosition` and `SpatialRoundedCornerShape`.
    - `XrTheaterEnvironmentEffect`: Applies `SpatialEnvironment` passthrough dimming / Cinema Dark void and restores `SpatialEnvironment.NO_PASSTHROUGH_OPACITY_PREFERENCE` on dispose.
- **`features/player/xr/`**
  - `XrPlaybackBridge`: Bridges `ExoPlayerSurface` and `XrCinemaPlayerHost` (active cinema flag, `SpatialExternalSurface`'s `Surface`, anchor `Entity` for spatial audio, and transparent subtitle overlay composable).
  - `XrCinemaPlayer`: Renders the single Cinema `Subspace` with `SpatialExternalSurface` (ExoPlayer) or `SpatialMainPanel` (libmpv fallback) plus floating Orbiters.

## Phase 1 — Spatial UI

- **Full Space mode**: Manual `Full Space` / `Home Space` toggle pills in the main tabs screen and player toolbar, plus optional auto-enter Full Space when starting playback (restoring Home Space when exiting playback if auto-entered).
- **Floating Orbiter controls**:
  - Browsing tab navigation (`Home`, `Search`, `Library`, `Profile`) + `Home Space` toggle float below the main panel in Full Space.
  - Playback top bar, bottom timeline/transport bar, IntroDB **Skip Intro** button, **Next Episode / Still Watching** card, and side pickers (`Audio`, `Subtitles`, `Sources`, `Episodes`, `Chapters`) float outside the video frame with zero dimming gradient over the video.
- **Aspect-ratio-matched video panel**: The cinema surface sizes to the stream's native aspect ratio (e.g., 2.39:1, 16:9, 4:3, adjusted for Full-SBS / Full-TB) and is both **movable** and **aspect-ratio-locked resizable**.
- **XR-friendly dialogs & focus**: `DialogSurface`, `NuvioModalBottomSheet`, and player pickers render inside `SpatialDialog` or the right-side `Orbiter` with larger gaze/pinch targets (`>= 48.dp–60.dp`).

## Phase 2 — Native XR Cinema Playback

- **Stereoscopic 3D support** (ExoPlayer):
  - Routes Media3 `ExoPlayer` directly to `SpatialExternalSurface` (`StereoMode.Mono`, `SideBySide`, `TopBottom`, `MultiviewLeftPrimary`) with `SpatialExternalSurfaceProtection.Protected` when ClearKey DRM is active.
  - Preserves **IntroDB skip**, **addon/embedded subtitles**, **libass (`AssSubtitleSurfaceView`)**, **Trakt/Simkl scrobbling**, **exact resume progress**, and **auto-next-episode playback** because `PlatformPlayerSurface` stays mounted across Home Space ↔ Full Space transitions.
  - Subtitles render in a transparent inside-bottom `Orbiter` so they stay crisp and are never split across stereoscopic eyes.
  - When `libmpv` is active, playback stays inside `SpatialMainPanel` with floating Orbiters and displays a quick switch-to-ExoPlayer hint inside XR Cinema settings.
- **3D auto-detection tags**:
  - **MV-HEVC / Spatial**: `mv-hevc`, `mvhevc`, `spatial video`, `hvc1.2`, `multiview`, `mvc`
  - **Full SBS**: `full-sbs`, `fullsbs`, `fsbs`, `f-sbs`
  - **Half SBS**: `half-sbs`, `halfsbs`, `hsbs`, `h-sbs`, `3d-sbs`, `side-by-side`
  - **Full Top-Bottom**: `full-ou`, `full-tb`, `full-tab`, `fou`, `ftb`, `ftab`, `f-ou`, `f-tb`, `f-tab`
  - **Half Top-Bottom**: `half-ou`, `half-tb`, `half-tab`, `hou`, `htb`, `htab`, `h-ou`, `h-tb`, `h-tab`, `3d-ou`, `3d-tb`, `over-under`, `top-bottom`, `t&b`
  - **Generic `sbs`**: promoted to Full-SBS when frame aspect ratio `>= 2.8`, otherwise Half-SBS.
  - **Generic `ou` / `tb` / `tab`**: only matched when paired with `3d`, `stereo`, or `stereoscopic` (promoted to Full-TB when frame aspect ratio `<= 1.15`).
- **Theater focus & dimming**:
  - Screen tray & settings dialog between `Passthrough`, `Dimmed Theater` (adjustable passthrough opacity `0–85%`), and `Cinema Dark`.
- **Screen-anchored spatial audio**:
  - Sets `C.SPATIALIZATION_BEHAVIOR_AUTO` on Media3 `AudioAttributes`, avoids automatic Bluetooth 2.0 stereo downmix on XR headsets when spatial audio is enabled, and attaches `SpatialAudioTrackBuilder.setPointSourceParams(...)` inside a `DefaultAudioTrackProvider` (compatible with bundled Media3 1.8.0) anchored to the cinema `SurfaceEntity` / `mainPanelEntity`.

## Playback controls

- **Pinch the video** to show or hide the controls.
- **Pinch and hold** to play fast, at the speed set in *Settings → Playback → Hold to speed* (2x by default).
  Playback returns to the previous speed on release, and also when hand tracking is lost or the player closes.
- **Pinch twice** on the left or right part of the video to jump back or forward.
- For a lasting change, the speed button opens a row of speeds.

`XrPinchGestureDetector` turns the raw input into these gestures. It is fed from two places: the video surface
(`InteractionPolicy`) and the subtitle layer in front of it, which receives most pinches because it covers the
video. libmpv renders into the main panel and uses the same detector.

The deck under the screen (`XrCinemaDeck.kt`) keeps play in the exact middle. Sound and subtitles are on the
left, the screen on the right. Rarely used controls sit in trays that open downwards, so nothing being looked at
moves. `XrControlDeckTest` saves images of it to `composeApp/build/xr-screens`.

## Layout rules

| Rule | Value | Where |
| --- | --- | --- |
| Smallest target | 60dp (Android XR asks for 56dp), 8dp apart | `XrGlass` |
| Gap between a panel and its orbiters | 20dp | `XrCinemaSizing.ORBITER_GAP_DP` |
| Size of the app on a headset | 115%, so the smallest labels reach about 14dp | `XR_UI_SCALE` |
| Size of the playback controls | 100% on the Compact screen to 130% on IMAX | `XrCinemaSizing.controlScale` |
| Widest form or settings list / button | 840dp / 420dp | `XrLayout.kt` |
| Side panels | Next to the screen up to 40° from its middle, else over its edge | `pickerFitsBesideScreen` |

**Glass.** Android XR has no backdrop blur: an app can't read the room, the environment or the video behind its
panels. `XrGlassPanel` gets its look from a tint, a lit rim and a sheen. The tint is as clear as it can be while
text keeps a contrast of 4.5:1 in front of pure white (`XrLayoutTest`).

## Pitfalls

Found by reading the sources of `androidx.xr.compose` 1.0.0-rc02 and SceneCore 1.0.1:

- **Orbiter offsets have Y pointing up**, unlike everything else in Compose. Below a panel, "further away" is a
  negative Y. `PlatformOrbiter` takes a gap instead.
- **Anything attached to a hidden panel is invisible and gets no input.** During ExoPlayer playback the main panel
  is hidden, and `SpatialDialog` attaches to it. `PlatformSpatialDialog` hands dialogs to `XrCinemaDialogHost`
  then. A plain Compose `Dialog` or `Popup` opened from the player would still be lost.
- **Orbiters can't be larger than their panel.** A portrait video gets a narrow deck.
- **`SpatialDialog` has no window to fill.** `fillMaxWidth()` before a maximum width makes it 7800px wide.
- **`ResizePolicy.system` keeps the dragged size** for as long as the modifier exists, whatever size the layout asks
  for later.
- **Every panel starts over with the density of the device.** `XrScaled` has to be inside each orbiter and dialog.

## Settings

Go to **Settings → Playback → Player → ANDROID XR** (Android only):

- **Auto-enter Full Space on playback**
- **Default 3D playback mode**
- **Theater focus mode**
- **Cinema screen size** (`Compact`, `Standard`, `Cinema`, `IMAX`)
- **Screen-anchored spatial audio**

XR preferences are stored locally per profile and excluded from cross-device sync payloads so headset preferences never overwrite phone/iOS settings.

## Building & Testing

```bash
# Run unit & Robolectric fallback tests
./gradlew :composeApp:testAndroidHostTest -Pnuvio.android.distribution=full

# Verify Play Store distribution compilation
./gradlew :composeApp:compileAndroidMain -Pnuvio.android.distribution=playstore

# Build full debug APK
./gradlew :androidApp:assembleFullDebug -Pnuvio.android.distribution=full
```

### Android XR Emulator Verification

1. Create an **Android XR Emulator** AVD in Android Studio (API 34+ / XR system image).
2. Install `androidApp/build/outputs/apk/full/debug/androidApp-full-debug.apk`.
3. Confirm the app launches in **Home Space** with the top-end **Full Space** pill visible.
4. Enter Full Space (manually or by starting playback) and verify:
   - Tab navigation moves to the bottom floating Orbiter.
   - Dialogs and sheets open as `SpatialDialog` panels.
   - Cinema video resizes cleanly to 2.39:1 / 16:9 / 4:3 streams with Orbiters outside the frame.
   - Toggle 3D mode (`H-SBS`, `F-SBS`, `H-TB`, `F-TB`, `MV-HEVC`), Theater dimming, Screen size, and Spatial Audio from the Screen tray. The 3D dialog has to appear in front of the video.
   - Pinch and hold the video: it plays at 2x and returns to 1x on release. Do it once more and drop your hand out of view.
   - Drag the screen larger, then pick another size in the Screen tray.
   - Leave Full Space during playback. It must not come back by itself.
   - Play something with libmpv, let the controls hide and pinch to bring them back.
   - Confirm IntroDB Skip Intro, Next Episode, subtitles (including libass), and side pickers render beside/outside the video without interrupting playback when switching between Home Space and Full Space.

### Not solved yet

- The status pill of a watch party ("Waiting for …") is drawn in the main panel and can't be seen while ExoPlayer plays in Full Space. Its panel works.
- Pausing doesn't show the description of the title in Full Space, as it does on a phone.
