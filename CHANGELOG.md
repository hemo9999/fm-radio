# Changelog

All notable changes to this project are documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/)
and this project follows [Semantic Versioning](https://semver.org/).

## [1.1.0] - 2026-12-05

### Added

- Eight Quran recitation stations at the top of the preset list: Cairo,
  Saudi Arabia, Makkah, Algeria, Kuwait (Sheikh Al-Banna), Al-Hussary,
  Ayat Al Quran and Tartel.
- Five Arabic FM stations: Virgin Radio Lebanon, Radio Hala, Al Arabiya 99,
  Hayat FM and Radio 9090.
- Manual HTTP redirect handling, including the HTTPS to HTTP redirects used
  by Radio Jar and Zeno.
- Decoding of numeric HTML entities in ICY `StreamTitle` values.

### Changed

- The default station list now contains 29 stations (8 Quran + 21 FM and
  international stations).
- README updated with the new stations and upgrade instructions.

## [1.0.0] - 2026-12-05

### Added

- Fabric 1.21.1 portable FM radio item with a retro amber LCD interface.
- 16 real MP3 internet streams: Arabic, UK, French and eclectic stations.
- ICY `StreamTitle` support, presets, volume slider and an in-game HUD.
- Bundled JLayer 1.0.1 MP3 decoder (LGPL 2.1).
- Arabic and English in-game translations.
- Client-side audio with a server-safe common entrypoint.
