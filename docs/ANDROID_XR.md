# Android XR Support (NuvioMobile XR)

NuvioMobile adds **progressive native Android XR support** directly inside the existing Compose Multiplatform + Media3 app using **Jetpack Compose for XR (`androidx.xr.compose`)** and **SceneCore (`androidx.xr.scenecore`)**.

There is no separate app or game engine. On phones, tablets, and iOS, spatial composables are skipped or no-op, leaving the 2D experience untouched.

## Architecture Overview

- **`androidApp/src/main/AndroidManifest.xml`**
  - Declares optional features (`android.software.xr.api.spatial`, `android.software.xr.api.openxr` with `android:required="false"`).
  - Sets `android.window.PROPERTY_XR_ACTIVITY_START_MODE` to `XR_ACTIVITY_START_MODE_HOME_SPACE` so browsing starts cleanly in Home Space.
- **`core/xr/`**
  - `XrModels.kt`: Capabilities state, 3D formats (`XrStereoFormat`) and what the viewer can pick (`XrStereoChoice`), theater environment modes (`Passthrough`, `Dimmed`, `CinemaDark`), screen size presets (`Compact`, `Standard`, `Cinema`, `Imax`), and composition locals (`LocalXrCapabilities`, `LocalXrSpaceController`, `LocalXrCinemaModeActive`, `LocalXrSidePickerHost`).
  - `XrStereoDetector.kt`: Tells from the file, its name and the shape of its frames whether a video is in 3D.
  - `XrScreenPlacement.kt` (`androidMain`): Where the viewer has put the screen. The app and the cinema screen hand it on to each other.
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

- **Full Space or a window**: Android XR hides every other app in Full Space, and there is no way for an app to change that.
  `Multitask` on the navigation and above a video goes back to a window next to them, and a video goes on playing there.
  Videos open the way the last one was watched. After one that was started from a window, the app returns to it.
- **Floating Orbiter controls**:
  - Navigation (`Back`, `Home`, `Search`, `Library`, `Profile`, `Multitask`) floats below the app in Full Space, on every screen except the player (`XrNavigationBar.kt`).
  - Playback top bar, bottom timeline/transport bar, IntroDB **Skip Intro** button, **Next Episode / Still Watching** card, and side pickers (`Audio`, `Subtitles`, `Sources`, `Episodes`, `Chapters`) float outside the video frame with zero dimming gradient over the video.
- **Aspect-ratio-matched video panel**: The cinema surface sizes to the stream's native aspect ratio (e.g., 2.39:1, 16:9, 4:3, adjusted for Full-SBS / Full-TB) and is both **movable** and **aspect-ratio-locked resizable**.
- **Picking a source** (`XrStreamsLayout.kt`): the title on the left and glass cards that lead with the quality on the right. In Full Space the add-ons float above the app.
- **XR-friendly dialogs & focus**: `DialogSurface`, `NuvioModalBottomSheet`, and player pickers render inside `SpatialDialog` or the right-side `Orbiter` with larger gaze/pinch targets (`>= 48.dp–60.dp`).

## Phase 2 — Native XR Cinema Playback

- **Stereoscopic 3D support** (ExoPlayer):
  - Routes Media3 `ExoPlayer` directly to `SpatialExternalSurface` (`StereoMode.Mono`, `SideBySide`, `TopBottom`, `MultiviewLeftPrimary`, `MultiviewRightPrimary`) with `SpatialExternalSurfaceProtection.Protected` when ClearKey DRM is active.
  - Preserves **IntroDB skip**, **addon/embedded subtitles**, **libass (`AssSubtitleSurfaceView`)**, **Trakt/Simkl scrobbling**, **exact resume progress**, and **auto-next-episode playback** because `PlatformPlayerSurface` stays mounted across Home Space ↔ Full Space transitions.
  - Subtitles render on a transparent layer in front of the video, so they are never split across stereoscopic eyes. ASS subtitles always use the overlay renderer on a headset for the same reason.
  - When `libmpv` is active, playback stays inside `SpatialMainPanel` with floating Orbiters and the 3D row of the Screen tray offers to switch to ExoPlayer.
- **3D detection**, in this order:
  1. What the file says: the stereo mode of MKV and MP4, and MV-HEVC. MV-HEVC only counts when the decoder in use puts
     out both pictures (`VideoStereoPacking.kt`). Media3 falls back to an ordinary HEVC decoder, which drops the second
     one, and Android XR then shows a blank right eye.
  2. Its name: `HSBS`, `Full-SBS`, `side by side`, `HOU`, `HTAB`, `over-under`, `top-bottom` and so on. `SBS`, `OU`, `TB`
     and `TAB` alone need `3D` next to them (`SBS` is a TV network as well) or, for `SBS`, a frame that is twice as wide.
  3. Whether each eye has a full frame follows from the shape of the frame: from 2.8:1 side by side, up to 1.25:1 top
     and bottom.
  - A 3D video can be switched to 2D. There is no layout to pick for the others: it would only split a 2D film in half.
  - None of this turns 2D into 3D. Android XR can do that by itself (Settings → Advanced features → Labs →
    Auto-spatialization), but only for the focused window in Home Space, up to 1080p at 30 frames per second and not for
    protected videos. The 3D row leads there.
- **Theater focus & dimming**:
  - Screen tray: `Passthrough`, `Dimmed Theater` (with a slider for the light of the room, `0–85%`), and `Cinema Dark`.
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
| Largest screen | 5000 x 2820dp (libmpv: 2560 x 1800dp, the most Android XR draws for a window) | `XrCinemaSizing` |
| Controls of a screen whose edge is more than 30° away | 25° from the middle, on the video | `pulledIntoViewDp` |
| Moving and resizing | Left to the handles of Android XR, which stop at 5m. No buttons for it | `XrPlacedScreen` |
| Subtitle layer | At most 2560 x 1440px, enlarged with the screen | `XrCinemaPlayer.android.kt` |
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
  for later. With `ResizePolicy.custom`, only apply the size at the end: the system hides the content while dragging.
- **A `Subspace` limits what is in it to the size Android XR recommends**, silently. `width()` and `height()` beyond that
  give a screen of the wrong shape, and everything laid out for the size it should have misses it: subtitles ended up
  below the picture. Use `requiredWidth()` and `requiredHeight()`.
- **A panel forgets where it was dragged to** when it leaves the composition. Its replacement appears where the system
  first showed the app, which may be behind the viewer. `XrPlacedScreen` carries the place over.
- **Laying out a resizable panel resets the outline** the viewer is dragging. So nothing that changes with the playback
  position may be a parameter of `CinemaScene`. A `derivedStateOf` on a state that is written during composition doesn't
  help: Compose then recomposes its readers whether the result changed or not.
- **Backdrop blur is expensive.** The window has several times the pixels of a phone, and a headset less time for each
  frame. `rememberBackdropHazeState` turns it off.
- **What is in an orbiter must not change when the orbiter goes away.** Compose then removes the same nodes twice and the app
  crashes with a `NullPointerException` in `LayoutNode.onChildRemoved`. The `2x` and `+10 s` messages did that. Give their
  content the last state in which they were shown (`rememberWhileShown`).
- **Ask for Home Space only while the app's own panel is in the room.** The system puts the window where that panel is, and
  does nothing without focus. During a film the panel is gone. `ProvideXrEnvironment` brings the app back first.
- **A `SurfaceView` erases what was drawn before it on the same layer.** The one for ASS subtitles has to come before the
  other subtitles. It is only there while such a subtitle is selected.
- **Every panel starts over with the density of the device.** `XrScaled` has to be inside each orbiter and dialog.

## Settings

Go to **Settings → Playback → Player → ANDROID XR** (Android only):

- **Open videos in the cinema** (Full Space), or in a window next to other apps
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

# Build an optimized APK, signed with the debug key. Use this one on a headset.
./gradlew :androidApp:assembleFullBenchmark -Pnuvio.android.distribution=full
```

Don't judge how smooth it is by `assembleFullDebug`: Android runs debuggable apps without optimization, and Compose is
several times slower there. Both builds have the same app id and update each other.

`HeadsetTestBase` runs the real layout on the fake headset of the Jetpack XR SDK: where panels are, how large they are,
and what happens when they are dragged. `XrCinemaSceneTest` uses it, and `XrWatchingTest` with the real player surface. It draws nothing and has no compositor, so speed
and looks still need a headset.

### Android XR Emulator Verification

1. Create an **Android XR Emulator** AVD in Android Studio (API 34+ / XR system image).
2. Install `androidApp/build/outputs/apk/full/benchmark/androidApp-full-benchmark.apk`.
3. Confirm the app launches in **Home Space** with the top-end **Full Space** pill visible.
4. Enter Full Space (manually or by starting playback) and verify:
   - The navigation floats below the app on every screen: home, a search, a title, its sources.
   - Drag the app to the side and play something: the video opens there. Drag the video and close it: so does the app.
   - Dialogs and sheets open as `SpatialDialog` panels.
   - Cinema video resizes cleanly to 2.39:1 / 16:9 / 4:3 streams with Orbiters outside the frame.
   - Change the room, the size and spatial audio in the Screen tray, and 3D for a 3D file.
   - Subtitles show at every size, from the smallest screen to one that fills the view.
   - Pinch and hold the video: it plays at 2x and returns to 1x on release. Do it once more and drop your hand out of view.
   - Drag the screen larger, then pick another size in the Screen tray.
   - Choose `Multitask` during playback. The video goes on in a window, and the next one opens in a window too.
   - Start a video from a window, let it open the cinema and close it. Nuvio is back in its window.
   - Jump 10 seconds back and forward.
   - Play something with libmpv, let the controls hide and pinch to bring them back.
   - Confirm IntroDB Skip Intro, Next Episode, subtitles (including libass), and side pickers render beside/outside the video without interrupting playback when switching between Home Space and Full Space.

### Not solved yet

- **Minified builds crash on a headset when they open**, and `assembleFullRelease` is one. The interfaces of
  `com.android.extensions.xr` come with the system, so R8 doesn't know them and removes the methods that implement them,
  such as `Consumer.accept`. Keep rules don't reach the ones made from lambdas. `assembleFullBenchmark` isn't minified.

- The status pill of a watch party ("Waiting for …") is drawn in the main panel and can't be seen while ExoPlayer plays in Full Space. Its panel works.
- Pausing doesn't show the description of the title in Full Space, as it does on a phone.
