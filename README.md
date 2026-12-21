# Signed & Sealed

In-game documents, stamps, hand-drawn signatures, passports, visas, postal lockers, newsstands, electronic queues, checkpoint intercoms, and OfficeOS 98 computers for roleplay servers.

## 📖 Guide / Руководство
- 🇬🇧 **[Complete player & admin guide](docs/en/README.md)**
- 🇷🇺 **[Полное руководство для игроков и админов](docs/ru/README.md)**

## Features
- **3.0.0 — Global Republic Bureaucracy Update**:
  - Complete 256×256 pixel-art 3D `.obj` model & texture overhaul for every office/checkpoint block and Courier Drone.
  - **34 real CC0 foley sound effects** (full attribution in [CREDITS-SOUNDS.md](CREDITS-SOUNDS.md)).
  - **Checkpoint Intercom** on Shutter Windows with live status LED, visitor call bell, optional **Simple Voice Chat studio DSP** (`310–3200 Hz` speaker bandpass + presence EQ + soft saturation; zero hard dependency), plus **solo echo self-test** (`Shift+Right-Click` on intercom pillar / `/seal intercom test`) and `/seal intercom` diagnostics.
  - **Self-Service Parcel Lockers** (`2×2×1` multi-block, 12 visible cells, auto-codes `#POST-01`/`#POST-02`, PIN keypad, genuine Passport unlock, COD checkout, and **physical 3D Courier Drone delivery** directly to lockers).
  - **Street Press Newsstands** (`2×2×1` multi-block with striped awning, live 3D front-page display, configurable currency price, vault, and unlimited op mode).
  - **Electronic Queue System** (`1×2×1` Queue Ticket Kiosk + dynamically resizable **`1×1` / `2×1` / `3×1` / `2×2` LED Queue Display** with 3-row call history, full config GUI, and "Next!" call right from the Inspector's Desk).
  - **Wall Document Frames** (3 handcrafted frame styles × 2 sizes) for diplomas, licenses, decrees, passports, and newspapers.
  - **Unified Item Economy**: Tolls on Barrier Gates, direct fares on Ticket Gates, Visa Fees on Border Guard NPCs, and Cash on Delivery (COD) on Parcels & Parcel Lockers.
  - **OfficeOS 98 Pro Suite**: Wanted DB (auto-enforced by Barriers, Guards, Readers, and Gates with Alarm trigger), Citizen Dossiers, Checkpoint Teletype Wire, and built-in **Minesweeper 98**.
  - **QoL 3.0**: 1–16 batch photocopying with official red `КОПИЯ / COPY` watermark, clipboard Export/Import (`SSDOC1:` / `SSNEWS1:`), automatic local draft recovery, and multi-party `[Contract In Force]` notifications.
- Passports, ID cards, tickets, fines, newspapers with full layout editor, wax-sealed mail, 3D Courier Drones, 12 real-world postage stamps + 16×16 designer, UV/magnifier anti-forgery security, organizations, registry numbers, Border Guard NPCs, Barrier Gates with vehicle/contraband inspection, Clippy assistant, and opt-in nostalgic OfficeOS 98 retro mode.

## Current version
**3.0.0** — Forge 1.20.1 and NeoForge 1.21.1. Client and server must run the same MAJOR.MINOR version (`3.0.x`).

## Building
- NeoForge: `cd neo-proj && ./gradlew build` (Java 21)
- Forge: `cd forge-proj && ./gradlew build` (Java 17)

## Project Structure
This repository contains source code for both loaders:
- `forge-proj` — Source code for Forge (1.20.1)
- `neo-proj` — Source code for NeoForge (1.21.1)
- `tools/modelgen` — Procedural pixel-art 3D `.obj` + 256×256 texture generator for office & checkpoint blocks

## Links
- [CurseForge Page](https://www.curseforge.com/minecraft/mc-mods/signed-sealed)
- [Changelog 3.0.0](CHANGELOG-3.0.0.md)
- [Changelog 2.6.1](CHANGELOG-2.6.1.md)
- [Changelog 2.6.0](CHANGELOG-2.6.0.md)
- [Changelog 2.5.2](CHANGELOG-2.5.2.md)
- [Changelog 2.5.1](CHANGELOG-2.5.1.md)
- [Changelog 2.5.0](CHANGELOG-2.5.0.md)

## License
This project is licensed under the MIT License - see the [LICENSE](LICENSE) file for details.
