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

# Polish pass

## Title screen
Rebuilt: a left column (logo, big two-tone "Ray Client" wordmark, greeting, a large accent Singleplayer button, a glass
Multiplayer button, four tiles) over three flowing silk ribbons and drifting dust, plus a glass overview card on the
right (modules on, playtime, accent, rotating tip). Narrow windows drop the card and centre the column.

## Lyrics
- All lyric text is now Inter SemiBold, baked at the size it is actually drawn at (`ClientFont.scale` is set per word), which is what
  removes the blur on floating words, sky words and the scaled top bar.
- Outline (8-direction ring), Glow (soft halo ring) and Clean (two-step shadow) were redrawn.
- The karaoke sweep in the top bar fades in over a few pixels instead of cutting hard.
- **Sky Lyrics is off by default** (`lyricsSky = false`), and so is Floating Words. A one-time migration (`uiSchema` 6) switches them
  off for existing configs; profiles keep their own choice.
- New **Scatter** style for Sky Lyrics (default when you turn it on): each word flies to its own spot in the sky as it is sung,
  avoids the words already up there, flashes white, sparkles and fades after "Clear After". **Poster** is the old fixed block.

## HUD modules
- Rounded panels (`HudModule.roundFill`), one continuous accent bar instead of a stripe per line.
- Text modules show `Label: value` with a quieter label and a bright value.
- Keystrokes ease between idle and pressed; Graph bars fade with age on a baseline; Compass has ticks, red north and fading ends;
  Target Info health bar is green to red; Armor durability turns amber then red; Minimap has a vignette, outlined arrow and N badge.
