# Saints Row: The Third — guided catalogue source

> **Status:** implemented as `SaintsRowCatalog`. Rows whose Type column starts with **Not guided** are registry inventory the app reads but does not edit; every other row is a shipped control.

Platform: Android; game version 1.0.3 (`com.feralinteractive.saintsrow3_android`), TB520FU dump.
Root: `HKEY_CURRENT_USER/Software/Feral Interactive/Saints Row The Third/Setup`.
Model: `Blocks(Setup, [BatterySaverPreset, GraphicsPreset, PerformancePreset],
selector = GameOptions/GfxMobilePreset)` — 23 values per block.
Types: `string`, `integer`, `double`; one `array`.

**Labels.** Marked ✓ where the APK's `assets/en.lproj/Localizable_Game.strings` carries the string
(`SaintsRow3.Odev.platform_PC_*`, uppercase). Others are authored from the key. Descriptions are
authored; the game ships no per-option tooltips, only confirmation dialogs.

## Controls (per preset block)

| Key | Label | Description | Options (observed) |
|---|---|---|---|
| `GfxShadow` | Shadow detail ✓ | Shadow map resolution and filtering for world, characters and vehicles. Higher tiers sharpen contact shadows and extend their draw distance. | `medium` |
| `GfxLighting` | Lighting detail ✓ | Quality of the deferred lighting pass: light count, specular response and ambient contribution. | `high` |
| `GfxSSAO` | Ambient occlusion ✓ | Screen-space contact shadows in corners, under cars and around characters. | `off`, `low` |
| `GfxSSLR` | Screen space reflections ✓ | Screen-space reflections on glass, wet roads and polished surfaces. | `off`, `on` |
| `GfxVolumetricFog` | Volumetric fog | Light shafts and distance fog scattering; the setting behind "quality of volumetric god rays" in the game's own dialog. | `low` |
| `GfxSceneCharacters` | Character detail | Mesh and material detail for pedestrians and gang members. | `medium` |
| `GfxSceneVehicles` | Vehicle detail | Mesh LOD bias and material quality for traffic and parked cars. | `medium` |
| `GfxSceneMeshes` | World detail | Props, street furniture and building detail layers. | `medium` |
| `GfxSceneTrees` | Tree detail | Vegetation LOD and billboard distance. | `medium` |
| `GfxSceneUndergrowth` | Undergrowth | Grass, weeds and ground clutter density. | `medium` |
| `GfxSceneVFX` | Effects detail | Particle, debris and explosion effect density. | `medium` |
| `GfxAA` | Anti-aliasing ✓ | Post-process edge smoothing. `taa` is temporal AA; other values are MSAA modes. | `taa` |
| `GfxAnisotropic` | Anisotropic filtering ✓ | Texture sharpness on surfaces seen at grazing angles, such as roads and roofs. | `8x` |
| `GfxCubemapReflections` | Cubemap reflections | Reflection probes for cars and glass; the game's dialog calls this "increased reflection quality with dynamic objects". | `1` |
| `GfxResolutionScale` | Resolution scale | Internal render scale multiplier. 1.0 renders at the panel resolution. | `1.000000` |
| `GfxIdleFps` / `GfxResponsiveFps` | Idle / responsive FPS | Frame cap when nothing is happening, and when input is active. | `30`, `60` |

## Controls (Setup, outside the blocks)

| Key | Label | Description | Observed |
|---|---|---|---|
| `FixedScreenHeight` | Render height | Internal vertical resolution. | `800` |
| `MotionAimSettings/Enabled` | Motion aim | Enables tilt/motion aiming. The game resets the neutral point after unpausing; hold the device comfortably and pause/resume to calibrate. | `0` |
| `MotionAimSettings/SensitivityX` / `SensitivityY` | Motion aim sensitivity | Sensitivity for tilt aiming. The app writes the same value to both axes. | `400.000000` |
| `GameOptions/VcpEnableGyroControls` | Gyro controls | Vehicle gyroscopic steering, separate from on-foot motion aim. | `0` |
| `GameOptions/GfxDoF` | Depth of field | Post-process defocus that blurs the background and foreground away from the focal point. | `off`, `on` — only `off` is observed; `on` is the toggle token the game ships for `GfxSSLR`. |
| `GameOptions/GfxMotionBlur` | Motion blur | Camera and object blur applied during fast movement, such as driving or swinging the camera. | `off`, `on` — only `off` is observed; `on` is the toggle token the game ships for `GfxSSLR`. |
| `GameOptions/GfxFilmGrain` | Film grain | Film-grain overlay across the whole image for a textured, cinematic look. | `off`, `on` — only `off` is observed; `on` is the toggle token the game ships for `GfxSSLR`. |

## Registry-only values (not guided)

These keys are present in the game's registry and in `testdata/saintsrow3-preferences-sample.xml`,
but `SaintsRowCatalog` ships no control for any of them, so the app neither offers nor writes them.
The `Gfx*` frame-override, character and preset keys below live in `Setup/GameOptions`;
the scaler and reflection-fade keys sit in each preset block, the rest directly under `Setup`.
Their editable vocabularies are unverified — dynamic-resolution bounds, sharpen and LOD multipliers
with no observed scale, and an `array` of available caps — so no value list is presented here.
Observed samples live in the fixture, not in this table.

| Key | Label | Description | Type / Options |
|---|---|---|---|
| `GfxMinScaling` | Dynamic resolution minimum | Lower bound of the dynamic resolution scaler while it is active. | Not guided — `double`; bounds not verified. |
| `GfxMaxScaling` | Dynamic resolution maximum | Upper bound of the dynamic resolution scaler while it is active. | Not guided — `double`; bounds not verified. |
| `GfxSharpen` | Sharpening | Contrast-adaptive sharpen applied after upscaling. | Not guided — `double`; no observed scale to build a step list from. |
| `GfxLodMultiplier` | LOD multiplier | Scales all level-of-detail distances at once. | Not guided — `double`; no observed scale to build a step list from. |
| `GfxCubemapSpecFadeDistSqStart` | Reflection fade start | Distance, squared, where car and glass reflections begin to fade. | Not guided — `double`; permitted range not verified. |
| `GfxCubemapSpecFadeDistSqEnd` | Reflection fade end | Distance, squared, where car and glass reflections stop. | Not guided — `double`; permitted range not verified. |
| `GfxMobilePreset` | Active preset | Which block the game applies: `battery`, `graphics`, `performance`. | Not guided — `string`; preset choice is the app's preset tabs, and `SaintsRowCatalog` declares no family selector for this key. |
| `GfxAdvancedGraphics` | Advanced graphics | Unlocks the in-game per-setting menu. | Not guided — `integer`; the app has no Advanced switch and does not edit this key. |
| `GfxOverrideFpsEnabled` | Frame rate override switch | Enables the manual frame cap. | Not guided — `integer`; semantics against the preset caps not verified. |
| `GfxOverrideFps` | Frame rate override cap | Manual cap applied while the override is enabled. | Not guided — `integer`; permitted values not verified. |
| `GfxAvailableOverrideFps` | Available frame caps | `array` of values the game's own UI offers. | Not guided — `array`; the app has no control kind for it. |
| `GfxEnableHighResCharacters` | High-res characters | Streams higher-resolution character textures where installed. | Not guided — `integer`; effect on installed data not verified. |
| `FullScreen` / `ScreenW` / `ScreenH` | Display | Engine display flags and the reported backbuffer size. | Not guided — `integer`; written by the game. The app edits buffer size and render height through `Resolution` and `FixedScreenHeight` instead. |

## Preset labels

The three blocks have no label strings of their own; the UI exposes three mobile presets and
`GfxMobilePreset` selects one. Block names are the best available mapping: **Battery Saver**,
**Graphics**, **Performance**. Confirm by switching preset in-game and diffing the file.

## Open verification

1. Switch each preset, quit, diff: confirm the selector value and whether the game rewrites the
   block on exit.
2. Confirm the allowed values for `GfxShadow`, `GfxSSAO`, `GfxAA` and `GfxAnisotropic`; only one
   device value is observed here.
3. Confirm whether `GfxResolutionScale` is a double the game rounds or fixed-point — and the same
   for the registry-only `GfxMinScaling` / `GfxMaxScaling` listed above, together with their
   permitted bounds.
