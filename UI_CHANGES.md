# UI update

Design language: **light**. Dark glass, a spotlight that follows the cursor, a beam that travels along hairlines,
lit "on" states, and rays on the title screen.

## Screens
- **Title screen** (`RayTitleScreen`): centred hero with a big two-tone wordmark, light rays and drifting dust behind it,
  Singleplayer / Multiplayer buttons and a row of Mods / Profiles / Options / Quit tiles, a rotating tip, and the
  update banner and link.
- **Esc menu** (`PauseButton`, `MenuButtons`): re-laid out inside one centred card with a Ray header. It is drawn after
  Minecraft's background (it used to be dimmed and blurred by it), shrinks its spacing to fit large GUI scales, and
  finds its buttons by translation key so it works in every language.
- **Module menu** (`RayScreen`): modules that are on are lit; accent underline on the active filter; close-button hover.
- **Settings pages** (`SettingsScreen`, `CrosshairEditorScreen`): breadcrumb header, travelling beam, scroll fades.
- **HUD editor** (`HudEditorScreen`): Arrange and a two-step Reset next to Ray Settings.
- **Shared controls** (`Ui`): cursor spotlight on cards and controls, section hairlines, slider halo, visible off-state
  edge on switches, `softGlow` / `spot` / `beam` helpers.

## Lyrics
- **Lyrics Sky** (`LyricsHud`): lyrics hang high in the sky, anchored in the world, drawn through `Projection` (no
  per-version 3D code). Options: Follow (Drift / Fixed), Lines (1 / 3 / 5), Size, Height, Glow, Sparkles, Re-center.
- **Lyrics settings page** (`Features.lyricsRows`): Now Playing card, previews of what is switched on, regrouped sections.

## Config
New fields in `RayConfig`: `lyricsSky`, `lyricsSkyFollow`, `lyricsSkySize`, `lyricsSkyHeight`, `lyricsSkyRows`,
`lyricsSkyGlow`, `lyricsSkySparkles`. Older config files load fine; the new fields take their defaults.
