# FM Radio — Portable radio for Minecraft

[العربية](README.md) · **English**

<p align="center">
  <img src="src/main/resources/assets/fmradio/icon.png" width="128" alt="FM Radio icon">
</p>

<p align="center">
  <img alt="Minecraft 1.21.1" src="https://img.shields.io/badge/Minecraft-1.21.1-62B47A">
  <img alt="Fabric" src="https://img.shields.io/badge/Fabric-Loader-DBB69B">
  <img alt="Java 21" src="https://img.shields.io/badge/Java-21-orange">
  <img alt="License MIT" src="https://img.shields.io/badge/License-MIT-blue">
</p>

A **Fabric 1.21.1** mod that adds a portable FM radio to Minecraft. Tune into
real Arabic and international radio stations, including **eight Quran
recitation stations**, streamed over the internet with a retro amber LCD,
presets, a volume slider and an in-game now-playing overlay.

> **This is internet radio, not over-the-air FM.** The mod does not receive
> radio waves and does not need an SDR dongle. It plays real MP3 streams of FM
> stations over the internet. Audio is client-side: every player hears their
> own radio, and other players cannot hear it.

## Features

- **29 default stations**: 8 Quran stations, 14 Arabic stations and 7
  international stations.
- **Retro radio GUI** drawn entirely in code: amber LCD, signal bars, preset
  list, volume slider and power/retry button.
- **Live track titles** from ICY metadata, with numeric HTML entity decoding.
- **In-game HUD** showing the current station and track.
- **Editable station list** in `config/fmradio/stations.json`; press `R` in
  the GUI to reload it without restarting the game.
- **Client-side audio** through Java Sound; the item is server-safe and the
  dedicated server never loads client audio classes.
- **Bundled JLayer 1.0.1** MP3 decoder, so no extra downloads are required.

## Requirements

| Component | Version |
|---|---|
| Minecraft Java Edition | **1.21.1** |
| Fabric Loader | 0.16.0 or newer |
| Fabric API | A 1.21.1-compatible build (tested with 0.116.19+1.21.1) |
| Java | **21** |

The mod does not work on Forge/NeoForge or on Minecraft versions other than
1.21.1.

## Installation

1. Install **Fabric Loader** for Minecraft **1.21.1**.
2. Put **Fabric API** in the `mods` folder.
3. Put `fmradio-1.1.0.jar` in the same `mods` folder.
4. Launch the game and look for **Portable FM Radio** in the Tools tab or
   search for it in the creative inventory.

Download the latest jar from the [Releases](../../releases) page, or build it
from source.

## Usage

- **Right-click** the Portable FM Radio to open the tuning screen.
- Click a station in the **PRESETS** list to start playing it.
- **POWER / ON AIR** turns the radio on and off; when a stream fails the
  button becomes **RETRY**.
- `<` and `>` step through stations.
- Drag the **Volume** slider to change the radio volume independently of the
  game volume.
- Press `R` to reload `stations.json` from disk.
- Keys **1–8** select the visible presets; the mouse wheel scrolls the list.
- Closing the screen keeps the radio playing and shows the HUD overlay.

The radio stops automatically when you leave the world or close the game.

## Default stations

**Quran (first eight presets):** Cairo, Saudi Arabia, Makkah, Algeria, Kuwait
(Sheikh Al-Banna), Al-Hussary, Ayat Al Quran and Tartel.

**Arabic FM:** Mosaique FM, Radio Mars, Mazaj FM, Sham FM, Voice of Lebanon,
Virgin Radio Lebanon, Radio Hala, Al Arabiya 99, Hayat FM, Radio 9090, Monte
Carlo Doualiya, BBC Arabic, Sumer FM and Rotana FM.

**International:** Classic FM, Capital London, TSF Jazz, FIP, Radio Paradise,
BBC World Service and LBC News.

Frequencies shown in the GUI are decorative labels. The full list, with stream
URLs, lives in
[`src/main/resources/assets/fmradio/stations.json`](src/main/resources/assets/fmradio/stations.json).

## Configuration

On first launch the mod creates:

```text
config/fmradio/stations.json
config/fmradio/settings.json
```

Each station has this shape:

```json
{
  "name": "Quran Radio Cairo",
  "frequency": "98.2",
  "band": "FM",
  "genre": "Quran",
  "url": "https://stream.radiojar.com/8s5u5tpdtwzuv"
}
```

- `name` is shown in the list and the HUD.
- `frequency` and `band` are cosmetic; use `"band": "WEB"` for online-only
  stations.
- `genre` is a short country/style label.
- `url` must point directly at an **MP3** stream.

Supported: direct `http://` or `https://` MP3 streams, including Icecast and
Shoutcast, and servers that redirect. Not supported: AAC, OGG, HLS (`.m3u8`),
web pages and playlist files (`.pls`, `.m3u`).

> **Upgrading from 1.0.0:** the existing `config/fmradio/stations.json` is not
> overwritten. Back it up and delete it (or merge the new entries manually) to
> regenerate the 29-station default list.

## Build from source

```bash
# Windows
gradlew.bat build

# Linux / macOS
./gradlew build
```

The jar is written to `build/libs/fmradio-1.1.0.jar`. The project includes a
Gradle 9.8.2 wrapper, so a separate Gradle installation is not required. Java
21 is required.

## Verification status

- Built successfully with **Gradle 9.8.2** and **Java 21**.
- Loaded successfully on a dedicated **Fabric 1.21.1** server with Fabric API,
  without loading client audio classes on the server.
- All **29 default stations** returned `audio/mpeg` and decoded with JLayer
  during development.
- Development client logged `[FM Radio] Client ready with 29 station(s).`
- Opening the GUI and listening in-game still needs a manual play test.

## License

The mod's own code is released under the **MIT** license; see [`LICENSE`](LICENSE).

The jar bundles the unmodified **JLayer 1.0.1** MP3 decoder, which is
distributed under the **LGPL 2.1**. The full license text ships inside the jar
as `LICENSE-JLAYER.txt`; see [`THIRD_PARTY_NOTICES.md`](THIRD_PARTY_NOTICES.md)
for details.

Station names, stream URLs, brands and programme content belong to their
respective owners. This is a personal listening client; it does not re-broadcast,
record or redistribute any station's content.
