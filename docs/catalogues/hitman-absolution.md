# Hitman: Absolution — guided catalogue source

> **Status:** implemented as `HitmanAbsolutionCatalog`.
>
> Source: first-launch `preferences` file supplied by the tester, game v1.3.1
> (`com.feralinteractive.hitmanabsolution_android`). Analytics, Feral user ID and GPU identity values
> are sanitized in `testdata/hitman-absolution-preferences-sample.xml`.

## Registry layout

Every key below is relative to
`HKEY_CURRENT_USER/Software/IO Interactive/Hitman Absolution`.

- **Title root** — `ResolutionWidth` / `ResolutionHeight`, `Fullscreen`, `ExclusiveFullscreen`,
  `VSync`, and the twelve bare graphics scalars `Bloom` … `TextureResolution`.
- **`Setup`** — `FrameRateLimit`, `IdleFPS`, `ResponsiveFPS`, `ResolutionScalingMultiplier`,
  `FixedScreenHeight`, `AdditionalMotionControls`, `ResolutionHeight_battery` / `_framerate` /
  `_graphics`, and the `DynamicResolutionScaling` and `MotionAimSettings` subkeys.
- **`Setup/MotionAimSettings`** — `Enabled`, `SensitivityX`, `SensitivityY`, `DeltaThresholdX` / `Y`.
- **`HKEY_CURRENT_USER/Software/IndirectX/Direct3D/Config`** — `EnableFramerateManager`,
  `VulkanUseSeparateSubmitThread`.

Three suffix families duplicate values, but they are neither universal nor all at the same level:

- `*_battery`, `*_framerate`, `*_graphics` exist for the twelve graphics keys, all at the title root.
- The same three suffixes exist for `IdleFPS`, `ResponsiveFPS`, `ResolutionScalingMultiplier` and
  `DynamicResolutionScaling/{Enable,FPSTarget,MinScaling,MaxScaling}`, all under `Setup`.
- `ResolutionHeight` is the only display key with family copies, and they exist **only** under `Setup`
  (`1080` in all three). There is no `ResolutionWidth_*` value anywhere in the sample.

`QualityProfile = 6` records the active profile, but the catalogue does not write it. There is no
`GraphicsPreset` key anywhere in the file; the only key matching "Preset" is
`Setup/AllowPerformanceModePreset`.

## Controls

Keys without a location note live at the title root.

| Key | Label | Group | Observed |
|---|---|---|---|
| `ResolutionWidth` / `ResolutionHeight` | Screen resolution | Display | `1526 × 1080` |
| `FixedScreenHeight` | Render height | Display | `1080` (Setup) |
| `Fullscreen` | Fullscreen | Display | `1` |
| `ExclusiveFullscreen` | Exclusive fullscreen | Display | `1` |
| `VSync` | Vertical sync | Display | `1` |
| `Bloom` | Bloom | Graphics | `0` |
| `Bokeh` | Depth of field / bokeh | Graphics | `0` |
| `FXAA` | FXAA | Graphics | `0` |
| `MSAA` | MSAA | Graphics | `0` |
| `LevelOfDetail` | Level of detail | Graphics | `0` |
| `ShadowQuality` | Shadow quality | Graphics | `0` |
| `SSAO` | Ambient occlusion | Graphics | `0` |
| `LPV` | Light propagation volumes | Graphics | `0` |
| `MirrorQuality` | Mirrors and reflections | Graphics | `0` |
| `Tessellation` | Tessellation | Graphics | `0` |
| `TextureFilter` | Texture filtering | Graphics | `0` |
| `TextureResolution` | Texture resolution | Graphics | `0` |
| `ResolutionScalingMultiplier` | Resolution scale | Graphics | `1.000000` (Setup) |
| `MotionAimSettings/Enabled` | Motion aim | Motion | `1` (Setup) |
| `MotionAimSettings/SensitivityX` / `SensitivityY` | Motion aim sensitivity | Motion | `400.000000` (Setup) |
| `FrameRateLimit` | Frame cap | Performance | `60` (Setup) |
| `IdleFPS` | Idle frame cap | Performance | `30` (Setup) |
| `ResponsiveFPS` | Responsive frame cap | Performance | `40` (Setup) |
| `EnableFramerateManager` | Dynamic frame-rate manager | Performance | `1` (engine subtree) |
| `VulkanUseSeparateSubmitThread` | Separate Vulkan submit thread | Performance | `1` (engine subtree) |

### What the graphics zeros are

The `0` in every graphics row is the **bare title-root scalar only** — it is not a `_graphics` value
and it is not read from any quality preset. Each graphics key also carries `_battery`, `_framerate`
and `_graphics` copies at the same level, and for eight of them the families disagree with the bare
copy:

| Key | bare root | `_battery` | `_framerate` | `_graphics` |
|---|---|---|---|---|
| `Bloom` | 0 | 1 | 1 | 1 |
| `Bokeh` | 0 | 2 | 2 | 2 |
| `FXAA` | 0 | 1 | 1 | 1 |
| `LevelOfDetail` | 0 | 3 | 3 | 3 |
| `ShadowQuality` | 0 | 4 | 4 | 4 |
| `MirrorQuality` | 0 | 3 | 3 | 3 |
| `TextureFilter` | 0 | 3 | 3 | 3 |
| `TextureResolution` | 0 | 1 | 1 | 1 |

`MSAA`, `SSAO`, `LPV` and `Tessellation` are `0` in all four copies, so this sample cannot say where
their zeros came from. This single capture does not say which copy the engine actually reads at
runtime; the app writes the family copy selected by the tab. Tier labels are inferred. Motion aim
writes both `MotionAimSettings.Enabled` and `Setup.AdditionalMotionControls`.

## Open verification

1. Confirm the quality-profile index and how it maps to the three suffix families.
2. Confirm the labels and accepted ranges for `Bokeh`, `MSAA`, `ShadowQuality`, `SSAO`, `MirrorQuality`
   and `TextureResolution`.
3. Confirm whether `FrameRateLimit` or the per-family `ResponsiveFPS` is the displayed frame limit.
4. Confirm whether the game rewrites suffix families on exit.
5. **Bare `Setup` copies vs the live profile.** Every measured pair has the bare `Setup` value equal
   to its `_graphics` copy — `IdleFPS` 30, `ResponsiveFPS` 40, `ResolutionScalingMultiplier`
   `1.000000`, and `Setup/DynamicResolutionScaling/FPSTarget` `40.000000` against `_graphics` `40` —
   with `QualityProfile = 6`. That is consistent with the engine mirroring the active profile into the
   bare key, and equally consistent with a stale copy. One detail cuts against mirroring: the bare
   `FPSTarget` is stored as a `double` (`40.000000`) while its family copies are `integer`. The only
   sound test is in-game: switch profile, close the game, diff the file. Hitman: Absolution is not
   installed on the TB520FU, so that capture is still outstanding.
6. Confirm how `ResolutionWidth` is stored once a family is selected: the bare pair sits at the title
   root, yet only `ResolutionHeight` has family copies and they sit under `Setup`. The catalogue reads
   the bare pair and ignores suffixes.
