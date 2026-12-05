# Pocket Platoon

16-bit top-down tactical squad shooter for Android built with **libGDX 1.14.2 (Kotlin)**, synthesizing the tactical squad command of *Cannon Fodder* (1993), the multi-era time-travel variety of *Cannon Fodder 2* (1994), and the twin-stick responsiveness, destructible cover, and boss encounters of *Cannon Fodder 3* (2011) alongside coin-op run-and-gun arcade roots.

## Heritage & Key Features

- **120-Recruit Roster & Memorial Hill:** Drafts named troopers starting with `JULES`, `PIPS`, `STUBBS`, and `ROOK`. Fallen troopers are permanently recorded on the intermission **Memorial Hill** hillside ledger while replacements queue along the footpath.
- **16-Tier Rank Promotions:** Surviving phases and collecting field Rank Stars promote troopers from `Private (PVT)` to `General (GEN)`, tightening rifle spread, boosting fire rate, extending range, and speeding grenade throws.
- **3-Fireteam Squad Splitting & Overwatch AI:** Split squads into `ALPHA` (Cyan), `BRAVO` (Amber), and `CHARLIE` (Emerald) via the Left Fireteam Rail; unselected fireteams hold position and automatically fire rifles at approaching infantry.
- **4 Playable Vehicles:** Board and command `Jeeps` (road speed boost, 4 seats), `Skidoos` (zero-slide Arctic snow/ice traction), `Tanks` (crushes sandbags/mines, heavy 85-dmg cannon), and `Choppers` (flies over deep water and walls with safe disembark checks).
- **4 Theaters, 12 Missions (24 Phases) + 4 Sector Bosses:**
  - Theater 1: *Emerald Jungle* -> `IRON GOLIATH`
  - Theater 2: *Frostbite & Sandstorm* -> `FROSTFIRE DREADNOUGHT`
  - Theater 3: *Temporal Rift (Medieval & Noir '28)* -> `SYNDICATE ARMORED TRAIN`
  - Theater 4: *Xeno Mothership* -> `XENO OVERMIND CORE`
- **Asymmetrical Ordnance & Terrain Hazards:** Infinite rifles (zero friendly fire, ricochet off buildings/armor), parabolic Grenades, Bazooka Rockets, curve-steering Homing Missiles, 4.5s stun EMP Grenades, Airstrike Flares, fuel barrel chain reactions, `DEEP_WATER` swimming disarm, `QUICKSAND`, `ICE`, destructible `SANDBAGS`/`CRACKED_WALL`/`BRIDGE`, `MINE`/`SPIKE_TRAP`, `TELEPORTER_PAD`, and `SWITCH_PAD` laser gates.
- **Selectable Rulesets, Controls & Audio Modes:**
  - Rulesets: `TACTICAL` (3 HP bars, Checkpoint Beacons, Medkits, 35% friendly splash cap) and `CLASSIC 1993` (1-hit death, no checkpoints, full explosive friendly fire, 1.5x score).
  - Modes: `CAMPAIGN` (persistent save slot) and `ARCADE BLITZ` (endless wave gauntlet).
  - Controls: `TWIN-STICK` (default) and `TAP COMMAND` classic point-and-drag with `+32 u` upward aim offset, Left-Handed mirror toggle, and full hardware keyboard/mouse shortcuts.
  - Audio: `Full 16-Bit` (4 original chiptune tracks), `Amiga Classic` (march on Title/Memorial Hill + pure SFX in combat), and `Off`.

## Screenshot Gallery (`Pixel_10` Release Build)

| Title Screen | Memorial Hill Briefing |
|---|---|
| ![Title Screen](screenshots/01_title_ready.png) | ![Memorial Hill](screenshots/02_memorial_hill.png) |

| Campaign Gameplay (Twin-Stick) | Squad Split & Grenade Combat |
|---|---|
| ![Campaign Gameplay](screenshots/03_campaign_gameplay.png) | ![Squad Split and Combat](screenshots/04_squad_split_and_combat.png) |

| Arcade Blitz Mode | Operation Paused (Auto-Pause) |
|---|---|
| ![Arcade Blitz](screenshots/08_arcade_blitz.png) | ![Paused](screenshots/05_paused.png) |

| Settings | About |
|---|---|
| ![Settings](screenshots/06_settings.png) | ![About](screenshots/07_about.png) |

## Architecture

- `app/src/main/java/com/happypuppy/pocketplatoon/sim/` - 100% pure-Kotlin deterministic 60 Hz simulation (`PlatoonModels.kt`, `PlatoonLayout.kt`, `RecruitRoster.kt`, `TileMapSystem.kt`, `SquadAndVehicleSystem.kt`, `CombatAndOrdnanceSystem.kt`, `BossAiSystem.kt`, `MissionCatalog.kt`, `PlatoonEngine.kt`, `PlatoonSaveCodec.kt`) with zero `android.*` or `com.badlogic.gdx.*` imports.
- `app/src/main/java/com/happypuppy/pocketplatoon/render/` - Centralized sprite loader and 7-pass Y-sorted painter's-order renderer (`PlatoonSprites.kt`, `TileAndBackdropRenderer.kt`, `PlatoonWorldRenderer.kt`).
- `app/src/main/java/com/happypuppy/pocketplatoon/input/` - Pointer-isolated `Twin-Stick` / `Tap Command` + Fireteam Rail + Keyboard/Mouse input (`PlatoonInputController.kt`).
- `app/src/main/java/com/happypuppy/pocketplatoon/audio/` - Cooldown-throttled SFX, looping engine/rotor channels, and music modes (`PlatoonAudioController.kt`).
- `app/src/main/java/com/happypuppy/pocketplatoon/ui/` - HappyPuppyApps Option A dark-first HUD, Memorial Hill briefing overlay, modals, and pure-Kotlin splash controller.
- `app/src/test/java/com/happypuppy/pocketplatoon/sim/` - 60 deterministic JVM unit tests across 6 suites verifying rank scaling, squad splitting, terrain physics, boss telegraphs, graph traversability, >= 1.6x explosive economy across all 24 phases, and WCAG contrast ratios.

## Build & Verification Commands

```bash
JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
  ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
```

## License

Licensed under the [MIT](LICENSE) License.
