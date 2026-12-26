<div align="center">

# SENTINEL OS

**A HUD launcher for Android.** Monochrome by default, deeply customizable, and built to stay out of your way, This is a passion project,I'm still learning so I hope we can see it improve even more as time goes on

<img src="docs/screenshots/home-orbit.jpg" width="250" alt="Home screen with the rolling clock, weather, fuel gauge readout and dock, on the LANES wallpaper">&nbsp;
<img src="docs/screenshots/home-catppuccin.jpg" width="250" alt="The same home screen on the Catppuccin palette, while charging">&nbsp;
<img src="docs/screenshots/home-mocha.jpg" width="250" alt="The IMMERSE player, with the album art fading into the controls and the DOTS visualizer">

<img src="docs/screenshots/home-block.jpg" width="250" alt="The wallpaper picker, with phone-shaped previews and the REACTIVE tag">&nbsp;
<img src="docs/screenshots/palettes.jpg" width="250" alt="The built-in palettes: Sentinel, Catppuccin, Dracula, Nord and more">&nbsp;
<img src="docs/screenshots/settings.jpg" width="250" alt="System Config, with numbered settings sections">

<a href="https://github.com/Tachyon-os/sentinel-os/releases/latest"><img src="https://img.shields.io/badge/Download-APK-fbfaf2?style=for-the-badge&labelColor=0a0a0b" height="56" alt="Download the APK"></a>&nbsp;
<a href="https://rookieenough.github.io/Orion-Data/app/?id=sentinel-os"><img src="https://raw.githubusercontent.com/RookieEnough/Orion-Store/main/assets/orion-badge.png" height="56" alt="Get it on Orion Store"></a>

[beta builds](https://github.com/Tachyon-os/sentinel-os/releases) (batches of changes, before they ship)

Kotlin · Jetpack Compose · Android 12+

</div>

---

## Install

1. Download the APK above and open it, or install it through [Orion Store](https://rookieenough.github.io/Orion-Data/app/?id=sentinel-os). Allow installs from your browser or file manager if Android asks.
2. Open Sentinel and accept the prompt to make it your **home app**.
3. For notifications, music and double-tap lock, grant access from **Settings → 18 ACCESS**.

> [!NOTE]
> Android locks notification and accessibility access for apps installed from an APK. If a switch is greyed out,
> open **App info → ⋮ → Allow restricted settings**, then try again.

New builds install over the old one as updates and keep your settings. Only builds signed with the project's release key are published, so only those can update an installed copy.

## What it does

**Home**
- 11 clock faces: Orbit, Dial, Block (stacked or in a row), Tape, Words (phrase, poster or exact), Binary, Segment, Terminal, Matrix, Roll and Slab
- Readouts under the clock: battery (with a charging bar), notifications, network type and live speed, storage, alarm, next event, weather
- Weather from [Open-Meteo](https://open-meteo.com) as a line or a panel, with a choice of forecast model and how much the major models agree
- A music player as a dock bar (classic, cover or slim) or a tab beside the clock, expanding to a full player, with a visualizer in six styles that follows the beat or the live sound
- Gestures for swipe up, swipe down, double tap and hold

**Apps**
- The INDEX: search, favorites, types (Social & News, Music & Video, Photos…), five sort orders and an A–Z strip
- Rename, hide, retype or uninstall any app from its hold menu
- A dock of up to five apps in three styles, with icon size, monochrome or color icons, icon packs and per-app icons

**Signals**
- Notifications in a panel that drops from the top, with red dots on apps that have something waiting

**Look**
- Dark, light, automatic, or Material You colors from your wallpaper
- Themed palettes: Catppuccin (all four flavors), Dracula, Nord, Tokyo Night, Rosé Pine, Solarized, Everforest, [Oxocarbon](https://github.com/nyoom-engineering/oxocarbon.nvim), [Kanagawa](https://github.com/rebelot/kanagawa.nvim), [Moonfly](https://github.com/bluz71/vim-moonfly-colors), [Poimandres](https://github.com/drcmda/poimandres-theme), [Ayu](https://github.com/ayu-theme/ayu-colors), [Vitesse](https://github.com/antfu/vscode-theme-vitesse) and [Everblush](https://github.com/Everblush/nvim), plus three HERB palettes (2132, 2102 and 1668) and more, each with a light and a dark side
- 43 typefaces grouped as tech, sans, round, mono and dots + pixels, or your own font file
- Built-in wallpapers or your own image, with dim, blur and an optional grid

Everything is in **System Config**, the last row of the INDEX, with a search bar at the top. Hold the home screen for quick settings.

## Permissions

Sentinel asks only for what a feature needs, and only when you turn that feature on.

| Permission | Used for |
|---|---|
| Home app role | Being your launcher |
| Notification access | Signals panel, the NOTIF count, red dots and the music player |
| Accessibility service | Double-tap to lock; it reads nothing on screen |
| Calendar | The NEXT readout |
| Approximate location | Weather where you are; not needed if you type a city |
| Phone state | Telling 5G from LTE in the NET readout |
| Microphone | The LIVE music visualizer; it reads the levels of what is playing and records nothing |
| Internet, network state | Weather and the NET readout |
| Request uninstall | The UNINSTALL button |


## Credits

- Weather data by [Open-Meteo.com](https://open-meteo.com), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- MET NORWAY weather from the [Norwegian Meteorological Institute](https://api.met.no), licensed under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/)
- Typefaces under the SIL Open Font License: Michroma, Orbitron, Chakra Petch, Rajdhani, Audiowide, Oxanium, Google Sans, Archivo Black, Share Tech Mono, Inter, JetBrains Mono, Space Mono, IBM Plex Mono, VT323, Geist, Manrope, Plus Jakarta Sans, Figtree, Onest, Instrument Sans, Hanken Grotesk, DM Sans, Nunito, Quicksand, Comfortaa, Varela Round, M PLUS Rounded 1c, Fredoka, Dosis, Rubik, Zen Maru Gothic, Geist Mono, Martian Mono, DM Mono, Fira Code, Red Hat Mono, Azeret Mono, Kode Mono, Sometype Mono, Major Mono Display, Doto and Instrument Serif. Their licenses ship in `app/src/main/assets/licenses`.
- The start-up sound, made from [Kenney's Interface Sounds](https://kenney.nl/assets/interface-sounds) (CC0), pitched down and softened
- The CORE icon styles (line, remix and solid) from [Streamline Core](https://www.streamlinehq.com/icons/core-solid) by Streamline, under [CC BY 4.0](https://creativecommons.org/licenses/by/4.0/); the paths are rescaled to Sentinel's 24-point grid
- LOADOUT's QR codes are drawn with [ZXing](https://github.com/zxing/zxing), under the Apache License 2.0
- The ICONS styles from [Keyline Icons](https://keylineicons.com) (stroke, two-tone, duotone and fill, rounded and sharp), under the MIT license
- The Ko-fi logo from [SuperTinyIcons](https://github.com/edent/SuperTinyIcons) and the Buy Me a Coffee logo from [svgl](https://github.com/pheralb/svgl), both under the MIT license (also in `app/src/main/assets/licenses`)

Made by [Tachyon](https://github.com/Tachyon-os). If Sentinel is on your phone and you'd like to help keep it going:

<a href="https://ko-fi.com/tachyonos"><img src="https://img.shields.io/badge/Ko--fi-tachyonos-fbfaf2?style=for-the-badge&logo=kofi&logoColor=fbfaf2&labelColor=0a0a0b" height="36" alt="Support on Ko-fi"></a>&nbsp;
<a href="https://buymeacoffee.com/Tachyonos"><img src="https://img.shields.io/badge/Buy_me_a_coffee-Tachyonos-fbfaf2?style=for-the-badge&logo=buymeacoffee&logoColor=fbfaf2&labelColor=0a0a0b" height="36" alt="Buy me a coffee"></a>
