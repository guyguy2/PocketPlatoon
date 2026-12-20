# Pocket Platoon - 16-Bit Cannon Fodder Spiritual Successor Design & Implementation Plan

## 1. Historical Research Summary (*Cannon Fodder 1, 2, 3* & Platform/Arcade Lineage)

### 1.1 *Cannon Fodder* (1993, Sensible Software - Amiga Original, MS-DOS/PC & Console Ports)
Created by Sensible Software (Jon Hare, Julian Jameson, Stuart Cambridge, and composer Richard Joseph) and published by Virgin Interactive, *Cannon Fodder* (1993) fused tiny-sprite top-down tactical squad command with rapid action shooting and sharp anti-war satire (*"War has never been so much fun"*):
- **Campaign & Multi-Phase Structure:** 24 missions split into 1 to 5 sequential **phases** each, commanding small squads of 1 to 6 named soldiers drawn from a pool of 360 recruits (starting famously with developer nods *Jools*, *Jops*, *Stoo*, and *RJ*).
- **Boot Hill (Permadeath & Recruit Queue):** Between missions, the iconic hillside **Boot Hill** graveyard records every fallen trooper with a white cross while fresh named recruits queue along the footpath below - turning casualties into a tangible running cost rather than abstract lives.
- **16-Tier Promotion System:** Every trooper who survives a mission phase advances one rank across **16 military ranks** (*Private*, *Corporal*, *Sergeant*, *Staff Sergeant*, *Sergeant First Class*, *Master Sergeant*, *Sergeant Major*, *Specialist 4*, *Specialist 6*, *Warrant Officer*, *Chief Warrant Officer*, *Captain*, *Major*, *Colonel*, *Brigadier General*, *General*), plus rare *Rank Boosta* field pickups. Each promotion incrementally improves **Fire Rate**, **Accuracy** (tighter bullet spread), and **Effective Range**, creating tense veteran-preservation vs. rookie-scouting decisions.
- **Squad Splitting (3 Fireteams):** Players can divide their active squad into up to **3 independent sub-squads** (Eagle, Snake, Puma icons) to hold choke points, guard bridges, or flank bunkers; unselected fireteams automatically defend themselves against approaching enemy infantry.
- **Asymmetrical Weapons & Friendly-Fire Rules:**
  - **Machine Gun:** Infinite ammo; never harms friendly troopers; lethal to infantry in 1 hit, but **cannot destroy enemy buildings, turrets, or armored vehicles**.
  - **Grenades & Bazooka Rockets:** Finite explosive pickups required to demolish spawner huts, gun turrets, and vehicles. Grenades arc over trees/walls; rockets travel in straight lines. Both **cause friendly fire** and can trigger chain-reacting fuel crates/barrels.
  - **Homing Missiles (*Missile Boosta*):** Heat-seeking ordnance curving around trees and cover to strike high-value *Tanx*, *Biggunz* turrets, and armed *Choppers*.
- **Vehicles & Terrain Hazards:**
  - **4 Core Vehicles:** *Jeeps* (fast open-terrain squad transport), *Skidoos* (snowmobiles for arctic maps), *Tanks* (heavy armor and structure-busting cannon), and *Helicopters* (*Choppers* capable of flying over deep water, cliffs, and walls).
  - **Biomes & Environmental Hazards:** Jungle, Arctic Snow (slippery ice physics), Desert, and Moorland. **Deep Water** slows troops and disables weapons while swimming; **Quicksand** sinks and kills trapped soldiers unless pulled free; **Hidden Mines & Spikes** punish careless routing; **Hostages** follow rescued squads to extraction while **Civilians** must never be harmed.
- **Platform Differences (Amiga vs. PC vs. Consoles):**
  - **Commodore Amiga (Reference Audio/Visual Standard):** Crisp 2D pixel art and Richard Joseph's Paula MOD theme song + digitized vocal samples, though Amiga 500 owners faced frequent multi-disk swapping.
  - **PC / MS-DOS:** Identical core gameplay running smoothly from hard drive with Sound Blaster audio.
  - **SNES:** Uniquely supported the **SNES Mouse** (making it the most playable console port), though Nintendo censorship softened edgy level titles (*"Bugger me I'm cold"* -> *"Blast it's cold!"*), removed poppy symbols, toned down gore, and used a muted CRT palette that made ground mines harder to spot.
  - **Sega Genesis / Mega Drive:** D-pad-only cursor movement made micro-management clumsy alongside a tighter viewport.
  - **Atari Jaguar & 3DO:** Expanded screen viewport and added CD/FMV multimedia cutscenes, but lacked native mouse support, limiting control precision.
  - **Game Boy Color (2000):** Faithfully downsized mission structure into chunky sprites and smaller maps for handheld play.

### 1.2 *Cannon Fodder 2: Once More Unto the Breach* (1994, Sensible Software - Amiga & MS-DOS/PC)
Released in November 1994, *Cannon Fodder 2* kept the original engine while pivoting to a surreal **alien-abduction time-travel campaign** spanning 24 missions (~3 phases each = 72 levels):
- **Five Distinct Era Theaters:** **Desert / Middle East** (opening military deployment) -> **Alien Mothership** (vivid green tech corridors, laser hazards, death pits) -> **Middle Ages** (stone castles, battlements, knights) -> **1920s Chicago** (urban brick alleys, prohibition mobsters) -> **Alien Planet** (surreal organic terrain, giant mushrooms, pulsing alien hives).
- **Puzzle-Tactical Level Design:** Co-designed with former *Amiga Power* writer Stuart Campbell, levels leaned heavily into tight choke points, switches, teleporter routes, and sudden difficulty spikes.
- **Historical Takeaways for Pocket Platoon:** Players loved the wild era variety and puzzle flanking, but criticized *CF2* for keeping identical modern weapons across every era and spiking early difficulty unfairly. Also note a key technical difference: memory limits caused the Amiga *CF2* release to drop the Boot Hill graves, whereas the MS-DOS version preserved them.

### 1.3 *Cannon Fodder 3* (2011/2012, Burut CT / GFI) & Arcade Run-and-Gun Lineage
- **Arcade Context:** Sensible Software never produced a coin-op arcade cabinet of *Cannon Fodder*, yet the series sits directly in the lineage of 1980s top-down coin-op run-and-guns (*Commando*, *Ikari Warriors*, *Dogs of War*). *Cannon Fodder 3* recaptured that immediate arcade responsiveness while modernizing tactical survivability:
  - **Dual Control Modernization:** Introduced **twin-stick / WASD + mouse** direct action controls alongside optional classic point-and-click.
  - **Soldier Health Bars & Checkpoints:** Replaced instant 1-bullet trooper deaths with unit health bars and mid-mission checkpoints (eliminating tedious 15-minute restarts after one stray sniper shot).
  - **Destructible Environments & Expanded Ordnance:** Added destructible walls/cover, **17 weapon types** (including EMP grenades, dynamite, and heavy airstrikes/carpet bombings), **8 vehicle classes**, stationary turret manning, and vehicle repair mechanics.
  - **Dynamic Weather, Diverse Objectives & Bosses:** Added rain, snow, wind, and day/night lighting; varied objectives (hostage rescue, base capture, defensive line holds, intel disc recovery); and dedicated **Boss fights** crowning major operations.
  - **Pitfalls to Avoid:** Critics faulted *CF3*'s 3D camera/art for losing Sensible Software's crisp 16-bit charm, repetitive late-game pacing, and rough localization.

### 1.4 Feature Blend Matrix & Mobile Touch UX Solutions
**Pocket Platoon** merges the strongest ideas from all three entries plus coin-op arcade lineage in cohesive 16-bit Amiga AGA / SNES pixel art:
- **From *Cannon Fodder 1*:** Memorial Hill casualty markers & waiting recruit queue, 16-tier rank promotions boosting RoF/accuracy/range, 3-fireteam squad splitting with auto-defending idle teams, spawner buildings, Jeeps/Skidoos/Tanks/Choppers, water/quicksand/ice physics, Homing Missiles, hostages/civilians, and an optional *Amiga Classic* combat-SFX audio mode.
- **From *Cannon Fodder 2*:** Multi-era Time-Warp theaters (Medieval Keep, 1920s Noir City, Xeno Mothership), teleporter flank loops, and gate switch puzzles - smoothed with fair progression curves and keeping Memorial Hill intact on all playthroughs (like MS-DOS).
- **From *Cannon Fodder 3* & Coin-Op Arcade:** Modern dual-stick `TWIN-STICK` default alongside `TAP COMMAND` classic mode; default `TACTICAL` HP bars, Medkits, and Checkpoint Beacons (with opt-in `CLASSIC 1993` 1-hit permadeath mode); destructible sandbags/cracked walls; EMP Grenades and Airstrike Flares; weather effects; 4 Sector Bosses; plus an endless coin-op **`ARCADE BLITZ`** wave mode.

| Mobile UX Friction Point | Root Cause on Smartphones | Pocket Platoon Mobile Solution |
|---|---|---|
| **Thumb Occlusion While Aiming & Throwing** | Point-and-click taps under a finger hide enemies, mines, and blast arcs. | **Dual Control Modes (`TWIN-STICK` Default + `TAP COMMAND`):** `TWIN-STICK` places translucent left move + right aim sticks in the bottom corners with a crisp aim laser and live parabolic grenade arc + blast ring preview; `TAP COMMAND` applies a `+32 u` upward aim offset on drag-throws. |
| **Tiny Soldier & Hazard Readability** | 16-bit tiny troopers and subtle mines vanish against detailed ground tiles on 6-inch screens. | **High-Contrast Layer Separation:** Biome terrain is attenuated (`0.76x` brightness), troopers wear crisp `2 px` dark outlines + color-coded fireteam rings (`ALPHA` Cyan, `BRAVO` Amber, `CHARLIE` Emerald), and mines/spikes show distinct metallic/trench specular glints. |
| **Squad Splitting Clumsiness on Glass** | Right-click / keyboard hotkeys for 3 sub-squads do not translate cleanly to mobile. | **Left-Edge Fireteam Rail (`>= 48 u` targets):** Instant one-tap pills (`ALL`, `A`, `B`, `C`) plus a `SPLIT / REGROUP` button let players station overwatch squads or flank switches with one thumb tap. |
| **Accidental Friendly-Fire Squad Wipes** | Fat-fingered grenade or rocket taps easily blow up your own veterans. | **Blast Preview & Safe Ruleset Tiers:** Rifle fire never harms allies; aiming explosives draws an amber/crimson ring that pulses red if an ally stands inside. Default `TACTICAL` limits friendly splash to `35%` warning damage (`CLASSIC 1993` restores full authentic friendly lethality). |
| **Vehicle Boarding & Exit Ambiguity** | Double-tapping crowded tiles accidentally exits choppers over water or misses jeeps. | **Contextual `BOARD / EXIT` Button (`>= 56 u`):** Appears cleanly next to the right stick when within `42 u` of a vehicle; `EXIT` from a Chopper safely blocks disembarking over `DEEP_WATER` or cliffs with a clear toast cue. |
| **Mid-Firefight Interruptions** | Incoming calls, `HOME`, or Android back gesture cause silent deaths on resume. | **Auto-Pause + Safe Resume:** Android `onPause()` and `BACK` immediately pause `PLAYING -> PAUSED`, silence vehicle/rotor audio loops, and show the clean Option A Resume modal. |

---

## 2. Project Identity, Recommended Decisions & Toolchain

- **Title:** Pocket Platoon
- **Repository Directory:** `/Users/guy/dev/android/games/pocket-platoon/`
- **Package ID:** `com.happypuppy.pocketplatoon`
- **Engine & Language:** libGDX `1.14.2` (Kotlin, JVM `17` target)
- **Recommended Design & UX Decisions:**
  1. **Play-Safe Original IP & Satirical Tone (`E10+`):** Original naming (**Pocket Platoon**, *Iron Dominion* / *Xeno Rift* antagonists) with zero Codemasters, Sensible Software, or EA trademarks; anti-war satire delivered cleanly through **Memorial Hill** wooden grave markers and a 120-name humorous recruit roster (`JULES`, `PIPS`, `STUBBS`, `ROOK`, `MACK`, `BRIGGS`, `CHIPS`, `SPIKE`, etc.) using retro smoke-puffs and popped helmets instead of blood/gore.
  2. **Landscape Orientation (`sensorLandscape`) & `ExtendViewport(960f, 540f)`:** Gives wide horizontal tactical sightlines matching classic Amiga/PC *Cannon Fodder* maps and comfortable dual-thumb twin-stick ergonomics. Cover-aspect intermission backdrops and full-bleed scrolling tilemaps eliminate pillarboxing on 20:9 displays like `Pixel_10`.
  3. **Dual Play Modes & Selectable Rulesets:**
     - **`CAMPAIGN` (Default):** 4 Theaters x 3 Missions x 2 Phases = **12 Missions (24 playable phases)** across Jungle, Arctic/Desert, Temporal Rift (Medieval Castle + 1920s Noir City), and Xeno Mothership, each culminating in a Sector Boss. Choose **`TACTICAL`** ruleset (default: `3 HP` trooper bars, capturable Checkpoint Beacons, field Medkits, `35%` friendly-blast cap) or **`CLASSIC 1993`** ruleset (1-hit trooper death, zero checkpoints, full explosive friendly fire, `+50%` score multiplier). Persistent Campaign Save Slot (`CONTINUE` / `NEW CAMPAIGN`) preserves living veteran ranks, recruit queue, and Memorial Hill markers.
     - **`ARCADE BLITZ`:** Endless coin-op top-down survival gauntlet with escalating enemy squads, parachute ammo/vehicle drops, score combo multiplier, and a separate Arcade High Score.
  4. **Audio Modes (`Full 16-Bit`, `Amiga Classic`, `Off`):** `Full 16-Bit` (default) plays original 16-bit tracks across Title, Memorial Hill, Combat, and Bosses; `Amiga Classic` plays the satirical march on Title/Memorial Hill and switches combat to pure punchy 4-channel Paula-style SFX; `Off` mutes music.
  5. **Pure-Kotlin Deterministic `60 Hz` Simulation (`sim/`):** Zero `android.*` or `com.badlogic.gdx.*` imports inside `sim/`, enabling sub-second JVM unit tests and mathematical map/ammo solvability proofs.
- **Build & Google Play Compliance:**
  - Gradle `9.9.2`, Android Gradle Plugin `9.5.2` (built-in Kotlin; do not apply `org.jetbrains.kotlin.android`), Gradle daemon pinned to JDK 21 via `gradle/gradle-daemon-jvm.properties`, Java 21 test toolchain, Kotlin JVM `17` target.
  - `minSdk = 26`, `compileSdk = 36`, `targetSdk = 36` (enforced via `androidComponents` release variant policy gate).
  - `abiFilters += listOf("arm64-v8a", "x86_64")`.
  - Extract `natives-arm64-v8a` and `natives-x86_64` `.so` files into git-ignored `app/src/main/jniLibs/` via `:app:copyAndroidNatives`, with `packaging.jniLibs.useLegacyPackaging = false` for 16 KB ELF page alignment.
  - Release build: `isMinifyEnabled = true`, `isShrinkResources = true`, explicit `app/proguard-rules.pro` keeping `com.badlogic.gdx.**` and native methods, `ndk.debugSymbolLevel = "SYMBOL_TABLE"`.
  - Zero `INTERNET` permission in `AndroidManifest.xml` (100% offline-first, no ads, no telemetry).
  - Dependencies: `androidx.core:core-splashscreen:1.2.0`, `com.badlogicgames.gdx:gdx:1.14.2`, `com.badlogicgames.gdx:gdx-backend-android:1.14.2`, `junit:junit:4.13.2`.
  - Workspace compliance: MIT `LICENSE` (`Copyright (c) 2026 guyguy2`), `AGENTS.md`, `CLAUDE.md -> AGENTS.md` symlink, and shared skills synced via:
    ```bash
    bash /Users/guy/dev/android/android-hub/scripts/sync-skills.sh --repo /Users/guy/dev/android/games/pocket-platoon
    ```
- **Reference Templates:**
  - `/Users/guy/dev/android/games/chopper-and-buggy/` (landscape `960x540` dual-thumb libGDX + Option A modals + Gradle 9.9.2/AGP 9.5.2)
  - `/Users/guy/dev/android/games/sky-talon-1945/` (multi-theater campaign + transforming bosses + campaign fairness proofs)
  - `/Users/guy/dev/android/games/root-beer-rush/` (16-bit `#FF00FF` sprite alpha-cut + normalized `.wav` audio scripts)
  - `/Users/guy/dev/android/games/common_ui/STANDARDS.md`, `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md`, `/Users/guy/dev/android/games/common_ui/libgdx/LIBGDX_GUIDE.md`
- **Canonical Emulator:** `Pixel_10` on `-s emulator-5564` (never bare `adb`, use `-read-only` for parallel instances, never install test builds on physical phones).

---

## 3. Gameplay Mechanics, Pure-Kotlin Simulation (`sim/`), Roster, Vehicles & 4-Theater Campaign

All simulation rules, rank math, squad AI, tile physics, ordnance trajectories, vehicle handling, boss patterns, mission definitions, and save serialization live in 100% pure Kotlin under `app/src/main/java/com/happypuppy/pocketplatoon/sim/` with zero `android.*` or `com.badlogic.gdx.*` imports.

### 3.1 Landscape `960 x 540` Y-Up Layout & Camera (`PlatoonLayout.kt`)
Using libGDX Y-up virtual coordinates (`x = 0..960`, `y = 0..540`, expanded cleanly by `ExtendViewport` on ultra-wide screens):

| Region (u) | Dimensions | Role & Contents |
|---|---|---|
| `y = 486..540` | `960 x 54 u` | **Top Option A HUD Bar:** Theater-Mission-Phase pill (`T1-M2 P1`), Objective status (`HUTS 2/4`, `HOSTAGES 1/2`), Active Fireteam + Lead Rank + Alive Count, Selected Heavy Ordnance (`GREN`, `RKT`, `HOMING`, `EMP`, `AIR`), Score/HI (`tabular`), and `>= 48 u` Pause button (respects display cutouts). |
| `x = 12..68, y = 236..468` | `56 x 232 u` | **Left Fireteam Rail:** Four `>= 48 x 48 u` (`8 u` gap) squad selector buttons (`ALL`, `A`, `B`, `C`) + `SPLIT / REGROUP` pill. |
| `x = 0..960, y = 0..486` | Full Viewport | **Scrolling Tile Battlefield:** `32 u` tile grid (`36x24` up to `56x36` tiles = `1152x768` to `1792x1152 u`). Camera tracks the active fireteam centroid with smooth exponential damping plus a `+48 u` look-ahead offset along the aim vector, clamped cleanly to map boundaries. |
| `y = 16..184` | Dual Corners | **Translucent Touch Controls (`TWIN-STICK`):** Left Move Stick (`116 u` diameter, `12%` deadzone); Right Aim/Fire Stick (`116 u` diameter, fires rifles past `25%` deflection or via Auto-Fire assist) flanked by `>= 54 x 54 u` pointer-isolated `GREN`, `HEAVY` (tap to fire / long-press or adjacent `CYCLE` pill to switch), and contextual `BOARD / EXIT` buttons (`>= 18 u` safe bezel margin). |

### 3.2 Fixed-Timestep Engine & Determinism (`PlatoonEngine.kt`)
- **Fixed Step:** `STEP = 1f / 60f` (`60 Hz`), `rawDt` clamped `<= 0.05f`, max `4` substeps per render frame.
- **Deterministic PRNG:** Pure-Kotlin `SplitMix64` drives spawner timers, AI patrol jitter, crate drops, and Arcade Blitz waves for reproducible unit tests.

### 3.3 Recruit Roster, 16-Tier Promotions & Memorial Hill (`RecruitRoster.kt`)
- **120-Name Humorous Recruit Pool:** Opens with classic developer-homage quartet `JULES`, `PIPS`, `STUBBS`, `ROOK`, followed by 116 original memorable callsigns (`MACK`, `BRIGGS`, `CHIPS`, `SPIKE`, `DUKE`, `TANK`, `BLINK`, `SCOUT`, `FIZZ`, ...).
- **16-Rank Promotion Table & Stat Scaling:** Surviving a mission phase promotes every living squad member `+1` rank (capped at `16`). Field **`Rank Star`** pickups promote the collecting trooper `+3` ranks immediately (or to `16` on `Golden Veteran Star` in late missions).

| Rank # | Title | Abbrev | Rifle Interval (s) | Spread Half-Angle (deg) | Effective Range (u) | Grenade Speed Mult |
|---|---|---|---|---|---|---|
| `1` | Private | `PVT` | `0.260` | `7.5` | `220` | `1.00x` |
| `2` | Corporal | `CPL` | `0.250` | `7.0` | `228` | `1.02x` |
| `3` | Sergeant | `SGT` | `0.240` | `6.5` | `235` | `1.03x` |
| `4` | Staff Sergeant | `SSG` | `0.230` | `6.0` | `242` | `1.05x` |
| `5` | Sergeant First Class | `SFC` | `0.220` | `5.6` | `250` | `1.06x` |
| `6` | Master Sergeant | `MSG` | `0.210` | `5.1` | `258` | `1.08x` |
| `7` | Sergeant Major | `SGM` | `0.200` | `4.7` | `265` | `1.09x` |
| `8` | Specialist 4 | `SP4` | `0.192` | `4.2` | `272` | `1.11x` |
| `9` | Specialist 6 | `SP6` | `0.184` | `3.8` | `280` | `1.12x` |
| `10` | Warrant Officer | `WO1` | `0.176` | `3.4` | `288` | `1.14x` |
| `11` | Chief Warrant Officer | `CWO` | `0.168` | `3.0` | `295` | `1.15x` |
| `12` | Captain | `CPT` | `0.160` | `2.6` | `302` | `1.17x` |
| `13` | Major | `MAJ` | `0.150` | `2.2` | `310` | `1.18x` |
| `14` | Colonel | `COL` | `0.140` | `1.8` | `318` | `1.20x` |
| `15` | Brigadier General | `BG` | `0.130` | `1.5` | `324` | `1.21x` |
| `16` | General | `GEN` | `0.120` | `1.2` | `330` | `1.22x` |

- **Memorial Hill Ledger:** Every fallen trooper is permanently recorded in `MemorialHillLedger` (`name`, `rankReached`, `missionLabel`) and drawn as a small hillside marker on the intermission Memorial Hill screen while incoming replacements march up the path. Losing all 120 recruits (or wiping out in `CLASSIC 1993` with zero replacements left) ends the campaign in `GAME_OVER`.

### 3.4 Squad Splitting, Overwatch AI, Hostages & Civilians (`SquadAndVehicleSystem.kt`)
- **Active Squad Size & Splitting:** Up to `6` troopers deploy per phase. Tapping `SPLIT` divides living troopers evenly into up to `3` fireteams (`ALPHA` Cyan, `BRAVO` Amber, `CHARLIE` Emerald); tapping `A`/`B`/`C` switches camera and stick control to that fireteam while `ALL` reunites command.
- **Unselected Fireteam Overwatch AI:** Idle fireteams hold formation around their anchor point and automatically fire rifles at hostile infantry within `210 u` line-of-sight (never spending limited explosives autonomously).
- **Hostages & Civilians:**
  - **Hostages:** Bound near guarded huts/cages; approaching within `36 u` frees them (`HOSTAGE RESCUED!`), causing them to follow the nearest friendly fireteam at `108 u/s` until reaching the green LZ Extraction Pad (`+500` pts each).
  - **Civilians:** Wander neutral streets/villages; immune to player rifle fire, but vulnerable to careless explosions (`-500` pt penalty + forfeits clean-op bonus in `TACTICAL`; fails phase if critical civilian objective in `CLASSIC 1993`).

### 3.5 Terrain Tile Physics, Hazards & Destructible Cover (`TileMapSystem.kt`)

| Tile Type | Walk Speed | Weapons Enabled | Special Physics & Tactical Rule |
|---|---|---|---|
| `GROUND` / `FLOOR` | `1.00x` (`128 u/s`) | Yes | Standard footing across jungle, snow, castle, city, and mothership floors. |
| `ROAD` | `1.15x` | Yes | Paved/packed lanes giving Jeeps and infantry faster transit. |
| `MUD` / `SWAMP` | `0.72x` | Yes | Slows infantry; Tanks/Jeeps maintain higher torque (`0.88x`). |
| `SHALLOW_WATER` | `0.65x` | Yes | Wadeable river banks with splash ripples; full weapon access. |
| `DEEP_WATER` | `0.45x` | **No** | Troopers swim helplessly with weapons holstered; only **Choppers** fly safely over. |
| `QUICKSAND` | `0.35x` | Yes | Pulls infantry toward center; `1.8 s` sink countdown before KO unless walked clear or rescued. |
| `ICE` | `1.05x` | Yes | Low traction (`0.94` momentum carry per step); **Skidoo** steers crisply with zero slide. |
| `BRIDGE` | `1.00x` | Yes | Crosses deep water; destructible wooden bridges collapse if bombed (blocking foot retries). |
| `SANDBAGS` / `CRACKED_WALL` | Blocked | Blocks Bullets | **Destructible Cover (*CF3*):** Holds back rifle fire until blasted open by Grenades, Rockets, Tank shells, or Airstrikes to create flanking shortcuts. |
| `MINE` / `SPIKE_TRAP` | Hazard | - | High-contrast glint tell; stepping within `14 u` detonates (`48 u` blast) or triggers instant KO (`CLASSIC 1993`). Can be safely cleared from range with Grenades/Rockets. |
| `TELEPORTER_PAD` | `1.00x` | Yes | Paired `A <-> B` warp pads (`1.2 s` per-unit cooldown) for Time-Warp / Xeno flank puzzles. |
| `SWITCH_PAD` | `1.00x` | Yes | Stepping onto pad (or parking a fireteam on hold) drops paired laser barriers / castle portcullises. |

### 3.6 Weapons, Heavy Ordnance & Friendly-Fire Rules (`CombatAndOrdnanceSystem.kt`)

| Weapon / Ordnance | Ammo | Projectile / Range | Blast Radius | Destroys Structures & Armor? | Friendly Fire Rule |
|---|---|---|---|---|---|
| **Rifle / SMG** | Infinite | Fast ray/tracer (`560 u/s`), range `220..330 u` by rank | None | No (ricochets off buildings, tanks & turrets) | **Zero** friendly fire. |
| **Grenade** | Pickup (`+5/crate`) | Lobbed parabolic arc (`z` height clears walls/trees), `max 210 u` | `46 u` | **Yes** (huts, sandbags, fences, light turrets) | `35%` warning splash (`TACTICAL`) / Lethal (`CLASSIC 1993`). |
| **Bazooka Rocket** | Pickup (`+3/crate`) | Fast straight line (`440 u/s`, `340 u` range) | `52 u` | **Yes** (heavy bunkers, tanks, turrets, gates) | Same explosive FF rule. |
| **Homing Missile** | Rare (`+2/crate`) | `360 u/s`, curves around cover (`4.2 rad/s` turn) locking nearest vehicle/turret/boss | `56 u` | **Yes** (bonus `+50%` armor penetration) | Same explosive FF rule. |
| **EMP Grenade (*CF3*)** | Pickup (`+2/crate`) | Lobbed arc | `72 u` | Disables turrets, vehicles, boss shields & laser gates for `4.5 s` | **Zero** flesh damage; briefly slows friendly vehicles `0.8 s`. |
| **Airstrike Flare (*CF3*)** | Rare (`1-2` late stages) | Thrown marker -> `1.2 s` smoke telegraph -> 4 staggered heavy bombs | `88 u` each | **Yes** (massive multi-building & boss clear) | High-contrast red danger zone warning before drop. |

- **Spawner Buildings & Fuel Chain Reactions:** Enemy huts, bunkers, castle towers, and xeno hives spawn infantry every `5.5..8.0 s` (capped at `<= 14` active hostiles per screen so mobile fights stay crisp and readable). Shooting red **Fuel Barrels / Ammo Depots** triggers a `64 u` chain explosion destroying nearby walls, infantry, and crates.

### 3.7 Four Playable Vehicles (`SquadAndVehicleSystem.kt`)

| Vehicle | Hull HP | Speed / Terrain Edge | Mounted Weapons | Tactical Role |
|---|---|---|---|---|
| **Jeep** | `200 HP` | `215 u/s` (`1.2x` on Road) | `360 deg` twin roof MG | Seats up to `4` troopers; fast raid & hostage extraction transport. |
| **Skidoo** | `130 HP` | `225 u/s` (ignores `ICE` slip) | Forward twin rapid MG + light rockets | High-speed Arctic pursuit & flank vehicle. |
| **Tank** | `420 HP` | `135 u/s` (crushes `SANDBAGS`, `MINES` & fences) | Heavy rotating Cannon (`85` dmg, `54 u` blast) + coaxial MG | Slow armored juggernaut that flattens enemy bunkers without spending squad rockets. |
| **Chopper** | `260 HP` | `235 u/s` (flies freely over `DEEP_WATER`, cliffs & walls) | Rapid nose autocannon + wing rockets | Ultimate air-mobility gunship; disembark locked over `DEEP_WATER`/walls. |

### 3.8 Four-Theater / 12-Mission (24-Phase) Campaign & 4 Sector Bosses (`MissionCatalog.kt`)

| Theater | Missions (Phases) | Biome, Hazards & Weather | Key Enemies, Vehicles & Objectives | Sector Boss (`End of Theater`) |
|---|---|---|---|---|
| **1. Emerald Jungle (*CF1* Roots)** | `M1 - M3` (`6` phases) | `bg_biome_jungle`, Shallow/Deep Rivers, wooden bridges, sandbags, fuel depots, light rain | Enemy Grunts, Bamboo Huts, Gun Turrets, **Jeep**, Hostage rescue & HQ clear | **`IRON GOLIATH` (`M3-P2`):** Multi-turret armored siege tank with destructible tread shields and telegraphed `0.9 s` mortar circles. |
| **2. Frostbite & Sandstorm (*CF1* + *CF3*)** | `M4 - M6` (`6` phases) | `bg_biome_arctic` & `bg_biome_desert`, Ice lakes, Quicksand pits, landmines, blowing snow/sand | Winter Troopers, Concrete Bunkers, Rocket Turrets, **Skidoo**, **Tank**, **Chopper** | **`FROSTFIRE DREADNOUGHT` (`M6-P2`):** Heavy twin-rotor gunship alternating airborne rocket passes with grounded missile pod reloads. |
| **3. Temporal Rift: Medieval & Noir '28 (*CF2*)** | `M7 - M9` (`6` phases) | `bg_biome_timewarp`, Castle stone walls, switch-gated portcullises, Noir city alleys, civilian streets | **Medieval Knights** (armored rushers), **1920s Mobsters**, Castle Towers, **Tank** & **Jeep** | **`SYNDICATE ARMORED TRAIN` (`M9-P2`):** Rolling rail-fortress with 3 detachable turret cars and an EMP-vulnerable shield core. |
| **4. Xeno Mothership (*CF2* + *CF3* Finale)** | `M10 - M12` (`6` phases) | `bg_biome_xeno`, Paired `TELEPORTER_PAD` chambers, `SWITCH_PAD` laser gates, cracked plasma bulkheads | **Xeno Troopers**, Bio-Hives, Plasma Turrets, **EMP Grenades**, **Airstrike Flares**, **Chopper** | **`XENO OVERMIND CORE` (`M12-P2`):** 2-phase alien bio-mech citadel core summoning shielded drones and rotating plasma sweeps (vulnerable to EMP + Homing Missiles). |

- **Mathematical Mission Fairness Invariants (`MissionFairnessTest.kt`):**
  1. **Guaranteed Traversability:** Graph flood-fill over every phase tilemap (`GROUND`, `ROAD`, `BRIDGE`, `SHALLOW_WATER`, `TELEPORTER_PAD`, `SWITCH_PAD` / `CRACKED_WALL` breachable paths, plus `Chopper` flight tiles) proves a reachable route from squad spawn to every mandatory structure, hostage, and LZ pad.
  2. **Guaranteed Explosive Economy (`>= 1.6x` Margin):** Total available explosive capacity per phase (starting ordnance + reachable crates + explosive barrels + Tank/Chopper cannons) is verified `>= 1.6x` the minimum explosive damage needed to destroy all mandatory spawners, turrets, gates, and bosses.
  3. **Fair Boss Telegraphing:** Every boss mortar, airstrike, or sweep attack broadcasts `>= 0.75 s` visual danger zone + audio telegraph before impact.

### 3.9 Canonical `GamePhase` State Machine & Persistence (`PlatoonSaveCodec.kt`)

```text
INTRO ---> READY (TITLE) ---> MEMORIAL_HILL (BRIEFING) ---> PLAYING <---> PAUSED (BACK / onPause)
                                    ^                          |              |
                                    |                          v              v
                              PHASE_DEBRIEF <---------- (PHASE CLEAR)   (RESTART / MENU)
                                    |
                                    v
                            VICTORY / GAME_OVER
```

*(Plus `ARCADE_BLITZ` quick-launch from `READY` into endless wave survival and back to `GAME_OVER` / `READY`.)*

- **Corruption-Safe Persistence (`PlatoonSaveCodec.kt`):** Persists `campaignHighScore`, `arcadeHighScore`, `bestTheaterReached`, `activeCampaignSlot` (theater, mission, phase, ruleset `TACTICAL` / `CLASSIC_1993`, living squad roster with name/rank/kills, next recruit queue index, `MemorialHillLedger` fallen list, carried ordnance), `soundEnabled`, `musicMode` (`FULL_16BIT`, `AMIGA_CLASSIC`, `OFF`), `hapticsEnabled`, `controlScheme` (`TWIN_STICK`, `TAP_COMMAND`), `leftHanded`, `autoFireAssist`, and `reducedMotion`, falling back cleanly on corrupt or missing save data.

---

## 4. 16-Bit Art Direction, Sprite & Backdrop Pipeline, and Normalized Audio

Follow `/Users/guy/dev/android/games/common_ui/ASSET_PIPELINE.md` strictly for cohesive, license-safe 16-bit art and audio.

### 4.1 Visual Asset Direction & Processing (`scripts/process_sprites.py`)
- **Unified Style Prefix (`image-generator` subagents):**
  > `1990s 16-bit Amiga AGA and SNES top-down tactical military pixel art in the spirit of Sensible Software, crisp dark outlines, bold readable tiny-trooper silhouettes, vibrant retro shading, strictly NO text, NO letters, NO numbers, NO watermarks, NO UI chrome.`
- **Chroma-Key Rules:** All foreground sprites generated `1:1` on flat solid `#FF00FF` magenta with generous margins, zero baked ground shadow (rendered dynamically in engine), and **strictly zero pink or magenta colors anywhere on any sprite** (Xeno enemies, hives, and plasma use deep indigo `#4C1D95`, acid lime `#84CC16`, and electric cyan `#22D3EE` instead of pink/magenta).
- **Post-Processing & Contact-Sheet QA:**
  - `scripts/process_sprites.py` runs via `uv run --no-project --with pillow --with numpy`: corner-seeded 4-neighbor BFS flood-fill alpha-cut, enclosed interior cutout pass (critical for Chopper rotor frames, Jeep rollbars, Tank treads, and explosion rings), 2px magenta edge despill, tight-crop + resize, and dark checkerboard (`#1C1412` / `#2C201C`) contact-sheet output inspected visually before Phase 3.

### 4.2 Complete Visual Asset Manifest (`app/src/main/assets/`)

- **6 Widescreen Backdrops (`sprites/bg_*.png`, `1024 x 576`, `0.76x` attenuated brightness + edge vignette, cover-aspect):**
  1. `bg_memorial_hill.png` (Rolling emerald Amiga hillside beneath dramatic twilight sky with stone footpath for Memorial Hill intermission)
  2. `bg_biome_jungle.png` (Lush 16-bit tropical foliage border & dirt trails for Theater 1)
  3. `bg_biome_arctic.png` (Snowdrifts & frosted pine ridges for Theater 2 snow phases)
  4. `bg_biome_desert.png` (Sun-baked ochre dunes & rocky mesa edges for Theater 2 desert phases)
  5. `bg_biome_timewarp.png` (Split slate castle courtyard / 1920s brick street tileset backdrop for Theater 3)
  6. `bg_biome_xeno.png` (Indigo-and-emerald biomechanical hull floor & glowing conduits for Theater 4)
- **42 Alpha-Cut Sprites (`sprites/`):**
  - **Troopers & NPCs (`9`):** `trooper_ally_idle.png` (`32px`), `trooper_ally_run.png` (`32px`), `trooper_ally_swim.png` (`30px`), `enemy_grunt.png` (`32px`), `enemy_knight.png` (`34px`), `enemy_mobster.png` (`32px`), `enemy_xeno.png` (`34px`), `npc_hostage.png` (`30px`), `npc_civilian.png` (`30px`)
  - **Vehicles (`5`):** `veh_jeep.png` (`56px`), `veh_skidoo.png` (`48px`), `veh_tank_body.png` (`68px`), `veh_tank_turret.png` (`52px`), `veh_chopper.png` (`76px`)
  - **Structures & Turrets (`8`):** `struct_hut_jungle.png` (`64px`), `struct_bunker_concrete.png` (`68px`), `struct_castle_tower.png` (`72px`), `struct_xeno_hive.png` (`68px`), `struct_rubble.png` (`64px`), `turret_gun.png` (`40px`), `turret_rocket.png` (`44px`), `prop_checkpoint_flag.png` (`40px`)
  - **Destructibles, Traps & Pickups (`10`):** `prop_sandbags.png` (`36px`), `prop_fuel_barrel.png` (`32px`), `prop_ammo_crate.png` (`32px`), `prop_medkit.png` (`28px`), `prop_rank_star.png` (`28px`), `prop_mine.png` (`24px`), `prop_spikes.png` (`32px`), `prop_teleporter.png` (`40px`), `prop_memorial_marker.png` (`28px`), `prop_tree_cover.png` (`52px`)
  - **4 Sector Bosses (`4`):** `boss_iron_goliath.png` (`128px`), `boss_frostfire_dreadnought.png` (`132px`), `boss_syndicate_train.png` (`144px`), `boss_xeno_overmind.png` (`136px`)
  - **Ordnance & FX (`6`):** `fx_grenade.png` (`18px`), `fx_rocket.png` (`24px`), `fx_missile_homing.png` (`26px`), `fx_explosion_1.png` (`48px`), `fx_explosion_2.png` (`64px`), `fx_explosion_3.png` (`76px`)
- **Branding, Fonts & System Splash:**
  - `fonts/arcade_ui.fnt` + `fonts/arcade_ui.png` (tabular monospace figures + crisp Option A UI glyphs)
  - `images/happy_puppy_logo.png` (copied from `/Users/guy/dev/android/common/puppy_logo_w_word.png` for `INTRO` & `ABOUT`)
  - `res/drawable-xxxhdpi/splash_branding_happy_puppy.webp` (`800x320`) + `values/styles.xml` `#0B1020` Android 12+ system splash + adaptive vector helmet-and-star launcher icon (`res/mipmap-anydpi-v26/`).

### 4.3 Strict Painter's Order (`PlatoonWorldRenderer.kt`)
Batch passes cleanly with zero per-frame allocations and `GameUiPrimitives.beginBlendedShapes()` (`GL_BLEND` re-enabled after `SpriteBatch.end()`):
1. **Biome & Tilemap Pass (`SpriteBatch` + `ShapeRenderer`):** Cover-aspect biome backdrop + tilemap ground, roads, rivers, ice, quicksand ripples, bridges, and persistent scorch craters.
2. **Ground Props & Traps Pass (`SpriteBatch`):** Mines, spikes, teleporters, switch pads, rubble craters, and checkpoint flags.
3. **Dynamic Shadows Pass (`ShapeRenderer` with `GL_BLEND`):** Soft translucent oval shadows under troopers, lobbed grenades, and Choppers.
4. **Y-Sorted Battlefield Pass (`SpriteBatch`):** Sandbags, fuel barrels, trees, spawner buildings, turrets, ground vehicles (Tank body + rotating turret, Jeep, Skidoo), bosses, hostages, civilians, and troopers.
5. **Airborne Layer Pass (`SpriteBatch`):** Airborne Choppers (with animated rotor blur), lobbed grenades scaled by altitude `z`, bazooka rockets, homing missiles, and airstrike bombs.
6. **Vector FX & Tactical Overlay Pass (`ShapeRenderer` with `GL_BLEND`):** Fireteam selection rings (`ALPHA` Cyan, `BRAVO` Amber, `CHARLIE` Emerald), rifle tracer lines, live parabolic grenade arc + blast-radius warning ring, EMP shockwave rings, unit HP pips (`TACTICAL`), boss telegraph zones, and weather particles (snow/rain gated on `reducedMotion`).
7. **HUD, Fireteam Rail, Touch Deck & Modals (`SpriteBatch` + `ShapeRenderer`):** Floating status popups (`PROMOTED!`, `HOSTAGE SAVED!`, `CHECKPOINT!`), Option A Top HUD bar, Left Fireteam Rail, Bottom Touch Controls, Memorial Hill screen, and Modal Overlays.

### 4.4 Audio Manifest (`scripts/generate_sfx.py`)
Synthesize all audio as `22050 Hz` 16-bit mono PCM `.wav` files (zero licensing risk, instant `SoundPool` load, verified via `ffmpeg -af volumedetect`):
- **26 Peak-Normalized SFX (`-0.7 dB` peak, `>= 45 ms` per-sound cooldown, max 8 concurrent streams):**
  - Combat (`8`): `rifle_shot.wav`, `rifle_vet_burst.wav`, `grenade_throw.wav`, `grenade_bounce.wav`, `rocket_fire.wav`, `homing_lock.wav`, `emp_blast.wav`, `airstrike_whistle.wav`
  - Explosions & Impacts (`6`): `explosion_small.wav`, `explosion_building.wav`, `explosion_chain.wav`, `metal_ricochet.wav`, `trooper_hit.wav`, `trooper_down.wav`
  - Hazards & Tactics (`6`): `water_splash.wav`, `quicksand_pull.wav`, `mine_click.wav`, `teleporter_warp.wav`, `gate_unlock.wav`, `vehicle_board.wav`
  - Progression & UI (`6`): `crate_pickup.wav`, `medkit_heal.wav`, `rank_promote.wav`, `hostage_saved.wav`, `checkpoint_capture.wav`, `ui_click.wav`
- **2 Mechanical Loops (`-4.5 dB` peak, stopped cleanly on `PAUSED`, `PHASE_DEBRIEF`, `GAME_OVER`, and `onPause()`):** `loop_vehicle_engine.wav`, `loop_chopper_rotor.wav`
- **4 Original 16-Bit Music Tracks (`-6.0 dB` peak):**
  1. `music/memorial_hill_march.wav` (Satirical Amiga MOD-style military snare march & bassline for Title & Memorial Hill)
  2. `music/combat_patrol_theme.wav` (Driving 16-bit action groove for Jungle & Frostbite/Desert theaters)
  3. `music/timewarp_xeno_theme.wav` (Punchy synth-bass & arpeggio anthem for Medieval, Noir & Xeno Mothership theaters)
  4. `music/boss_assault_theme.wav` (High-urgency 16-bit boss fight theme)

---

## 5. Mobile Touch Controls, Option A Dark-First UI & Accessibility

### 5.1 Multi-Touch & Control Presets (`PlatoonInputController.kt`)
- **Viewport Unprojection & Pointer Isolation:** All touch pointers unprojected via `ExtendViewport(960f, 540f)` tracking distinct `pointerId` values so moving, aiming, fireteam switching, and grenade/vehicle triggers never collide.
- **2 Control Presets (Persisted in Settings):**
  1. **`TWIN-STICK` (Default):** Left virtual analog stick steers active fireteam/vehicle (`12%` deadzone); right virtual stick aims `360 deg` and fires rifles past `25%` deflection (or aims smoothly with optional `AUTO-FIRE ASSIST` enabled). Dedicated `>= 54 u` right-hand buttons (`GREN`, `HEAVY`, `CYCLE`, and contextual `BOARD / EXIT`) sit cleanly clear of screen edges (`>= 18 u`).
  2. **`TAP COMMAND` (Classic Amiga/PC Feel):** Tap terrain to march active fireteam to waypoint; tap-and-drag toward target with `+32 u` upward clearance to aim and fire; tap `GREN` / `HEAVY` then tap/drag target to lob explosives with live blast preview.
- **Left-Handed Layout Support:** Settings toggle mirrors the Left/Right sticks, Action buttons, and Fireteam Rail cleanly.
- **Hardware Keyboard & Mouse Support:** `WASD` / Arrow keys move squad/vehicle; Mouse cursor or `IJKL` aims (`Left Click` / `J` shoots, `Right Click` / `Space` throws Grenade, `E` fires Heavy Ordnance, `Tab` cycles Heavy Ordnance, `F` Board/Exit Vehicle, `1`/`2`/`3`/`0` selects Fireteam `A`/`B`/`C`/`ALL`, `Q` Split/Regroup, `P`/`Esc`/`BACK` Pause/Resume).

### 5.2 HappyPuppyApps Option A Dark-First UI & Modals (`PlatoonHudAndModals.kt`, `MemorialHillOverlay.kt`)
Follow `/Users/guy/dev/android/games/common_ui/STANDARDS.md`:
- **Shared Palette Tokens:** `bg_canvas = #0B1020`, `surface_hud = #11182C` (`95%` alpha), `surface_card_elevated = #18223D`, `border_subtle = #2B3A5C`, `scrim_modal = #070B16` (`72%` alpha), `text_primary = #F8FAFC`, `text_secondary = #94A3B8`, `accent_primary = #22D3EE`, `accent_warn = #F59E0B`, `accent_danger = #FB7185`, `accent_success = #34D399`.
- **Automated WCAG Contrast Check (`SaveCodecAndThemeTest.kt`):** Asserts `>= 4.5:1` text contrast and `>= 3.0:1` UI accent contrast across all surface/accent pairings.
- **Screens & Modals (`>= 48 u` touch targets, `<= 420 u` card width, tabular monospace digits):**
  - **System Splash & Studio Intro (`StartupSplashController.kt`):** Android 12+ `#0B1020` system splash (`splash_branding_happy_puppy.webp` + adaptive helmet/star icon), handing over seamlessly to `~1.1 s` tap-to-skip Happy Puppy Presents + Pocket Platoon intro.
  - **Title Screen (`READY`):** Primary **`CAMPAIGN`** CTA (`CONTINUE T#-M#` when a campaign save exists, or `NEW CAMPAIGN`), secondary **`ARCADE BLITZ`** CTA, Ruleset pill (`TACTICAL` / `CLASSIC 1993`), separate Campaign & Arcade High Scores, plus **`HOW TO PLAY`**, **`SETTINGS`**, and **`ABOUT`**.
  - **Memorial Hill & Mission Briefing (`MEMORIAL_HILL`):** Interactive 16-bit hillside scene (`bg_memorial_hill`) displaying wooden grave markers for every fallen trooper in the current campaign, queuing replacements marching up the path, active squad roster cards (name + rank chevron + RoF/Acc/Range tier), mission theater/objectives summary, and **`DEPLOY SQUAD`** CTA.
  - **Phase Debrief & Promotions (`PHASE_DEBRIEF`):** Lists each surviving soldier's `+1` rank promotion, kills, hostages saved, civilian bonus, and fallen markers before advancing to Memorial Hill / Next Phase.
  - **Pause, Victory & Game Over Modals (`PAUSED`, `VICTORY`, `GAME_OVER`):** Clean Option A summary cards with `RESUME`, `RESTART PHASE`, `SETTINGS`, `MAIN MENU`, and `NEW BEST!` callout.
  - **Settings Modal (Every Toggle Wired):** Audio & Feedback (Sound Effects `On/Off`, Music Mode `Full 16-Bit` / `Amiga Classic` / `Off`, Haptics `On/Off`), Controls (Preset `TWIN-STICK` / `TAP COMMAND`, Left-Handed Layout `Off/On`, Auto-Fire Assist `Off/On`), Gameplay (Ruleset `TACTICAL` / `CLASSIC 1993`), Accessibility (Reduced Motion `Off/On` OR'd with system `ANIMATOR_DURATION_SCALE == 0`), Data & About (Reset Progress confirmation modal with safe **`Cancel`** default + **About Pocket Platoon** with dynamic `versionName (versionCode)`, `"Offline-first - No data collected"` trust pill, Privacy Policy link, Rate on Play link).

---

## 6. Target Repository & Package Tree

```text
/Users/guy/dev/android/games/pocket-platoon/
├── AGENTS.md
├── CLAUDE.md -> AGENTS.md
├── LICENSE                                  # MIT License (Copyright (c) 2026 guyguy2)
├── README.md
├── DESIGN_PLAN.md                           # This research & implementation plan
├── build.gradle.kts
├── settings.gradle.kts
├── gradle.properties
├── gradle/
│   ├── libs.versions.toml
│   └── gradle-daemon-jvm.properties         # Toolchain pinned to JDK 21
├── screenshots/                             # Verified Pixel_10 emulator captures
├── scripts/
│   ├── process_sprites.py                   # Alpha-cut, interior cutout, 2px despill, contact sheet
│   └── generate_sfx.py                      # 26 SFX + 2 loops + 4 music WAVs + volumedetect audit
└── app/
    ├── build.gradle.kts                     # libGDX 1.14.2, targetSdk = 36, copyAndroidNatives, R8
    ├── proguard-rules.pro
    └── src/
        ├── main/
        │   ├── AndroidManifest.xml          # sensorLandscape, exported launcher, zero INTERNET perm
        │   ├── assets/
        │   │   ├── fonts/                   # arcade_ui.fnt + arcade_ui.png
        │   │   ├── images/                  # happy_puppy_logo.png
        │   │   ├── music/                   # memorial_hill_march, combat_patrol, timewarp_xeno, boss_assault
        │   │   ├── sfx/                     # 26 normalized WAV effects + 2 vehicle/rotor loops
        │   │   └── sprites/                 # 6 backdrops + 42 alpha-cut sprites
        │   ├── res/                         # Adaptive launcher icon + #0B1020 splash theme + strings.xml
        │   └── java/com/happypuppy/pocketplatoon/
        │       ├── AndroidLauncher.kt       # Splash hold, edge-to-edge dark bars, ANIMATOR_DURATION_SCALE
        │       ├── PocketPlatoonGdxGame.kt  # Thin ApplicationAdapter, ExtendViewport(960, 540), lifecycle
        │       ├── sim/                     # 100% PURE KOTLIN (zero android.* / com.badlogic.gdx.* imports)
        │       │   ├── PlatoonModels.kt     # GameMode, Ruleset, GamePhase, Rank, OrdnanceType, VehicleType, SimEvent
        │       │   ├── PlatoonLayout.kt     # Exact 960x540 HUD, Fireteam Rail, Stick & Button hitboxes
        │       │   ├── RecruitRoster.kt     # 120 humorous names, 16-rank stat table, MemorialHillLedger
        │       │   ├── TileMapSystem.kt     # Tile terrain, deep water, quicksand, ice, bridges, destructibles, warps
        │       │   ├── SquadAndVehicleSystem.kt # 3 fireteams, overwatch AI, hostages/civilians, 4 vehicles
        │       │   ├── CombatAndOrdnanceSystem.kt # Rifles, grenades, rockets, homing missiles, EMP, airstrike, spawners
        │       │   ├── BossAiSystem.kt      # 4 Sector Bosses (Iron Goliath, Frostfire, Train, Xeno Overmind)
        │       │   ├── MissionCatalog.kt    # 4 Theaters x 3 Missions (24 Phases) + Arcade Blitz schedules
        │       │   ├── PlatoonEngine.kt     # 60 Hz deterministic accumulator, camera tracking, phase transitions
        │       │   └── PlatoonSaveCodec.kt  # Corruption-safe campaign slot, Memorial Hill ledger & settings
        │       ├── render/
        │       │   ├── PlatoonSprites.kt    # Texture loader & centralized dispose()
        │       │   ├── TileAndBackdropRenderer.kt # Cover backdrops, cached/scorch terrain, water/quicksand ripples
        │       │   └── PlatoonWorldRenderer.kt    # Painter's order, Y-sort, aim/blast preview, GL_BLEND hygiene
        │       ├── input/
        │       │   └── PlatoonInputController.kt  # Pointer-isolated Twin-Stick / Tap Command, Rail, Keyboard/Mouse
        │       ├── audio/
        │       │   └── PlatoonAudioController.kt  # Cooldown SFX, vehicle/rotor loops, Full/Amiga Classic modes, haptics
        │       ├── ui/
        │       │   ├── GameUiPrimitives.kt  # Option A dark-first HUD bar, modal cards, buttons, hit-testing
        │       │   ├── StartupSplashController.kt # Tap-to-skip Happy Puppy intro controller
        │       │   ├── MemorialHillOverlay.kt     # Interactive Memorial Hill grave markers, roster & briefing
        │       │   └── PlatoonHudAndModals.kt     # Top HUD, Title, Debrief, Pause, Victory, Settings, About
        │       └── data/
        │           └── GameRepository.kt    # Local Preferences wrapper backed by PlatoonSaveCodec
        └── test/java/com/happypuppy/pocketplatoon/sim/
            ├── RecruitRosterAndRankTest.kt   # 120-recruit queue, 16-rank scaling, Memorial Hill recording
            ├── SquadSplitAndVehicleTest.kt   # 3-fireteam split/overwatch, hostages, Jeep/Skidoo/Tank/Chopper
            ├── TerrainAndHazardPhysicsTest.kt # Deep water disarm, quicksand sink, ice slip, mines, destructibles, warps
            ├── CombatOrdnanceAndBossTest.kt  # Rifle no-FF, explosive FF rules, homing curve, EMP stun, 4 bosses
            ├── MissionFairnessTest.kt        # Proves traversable paths & >= 1.6x explosive economy across 24 phases
            └── SaveCodecAndThemeTest.kt      # Campaign slot + Memorial Hill round-trip, corrupt fallback, WCAG >= 4.5:1
```

---

## 7. Phased Implementation & Verification Plan

### Phase 1: Repository Scaffold, Pure-Kotlin Simulation & Fairness Proofs
1. Scaffold `/Users/guy/dev/android/games/pocket-platoon/` with Gradle `9.9.2` / AGP `9.5.2` / libGDX `1.14.2` config (`targetSdk = 36`, `copyAndroidNatives`, `useLegacyPackaging = false`, `proguard-rules.pro`, `gradle-daemon-jvm.properties` JDK 21), `AGENTS.md`, `CLAUDE.md -> AGENTS.md`, MIT `LICENSE`, and sync shared skills via `sync-skills.sh`.
2. Implement all `sim/` modules (`PlatoonModels.kt`, `PlatoonLayout.kt`, `RecruitRoster.kt`, `TileMapSystem.kt`, `SquadAndVehicleSystem.kt`, `CombatAndOrdnanceSystem.kt`, `BossAiSystem.kt`, `MissionCatalog.kt`, `PlatoonEngine.kt`, `PlatoonSaveCodec.kt`) with zero Android or libGDX imports.
3. Write `>= 55` deterministic JVM unit tests across the 6 test suites, including `MissionFairnessTest.kt` proving path traversability, `>= 1.6x` explosive ammo sufficiency, and fair boss telegraph windows across all 24 campaign phases.

### Phase 2: Custom 16-Bit Art, Contact-Sheet QA & Normalized Audio
1. Launch parallel `image-generator` subagents using the unified 16-bit Amiga AGA / SNES Sensible-style pixel-art prefix to generate all `6` widescreen backdrops and `42` foreground sprites on flat `#FF00FF` magenta (strictly zero pink/magenta on subjects).
2. Run `scripts/process_sprites.py` via `uv` for corner BFS alpha-cut, enclosed interior cutout pass, 2px despill, tight-crop/resize, and dark checkerboard contact-sheet rendering; inspect the contact sheet visually and regenerate any asset with uncut pockets or fringe halos.
3. Copy `/Users/guy/dev/android/common/puppy_logo_w_word.png` to `assets/images/happy_puppy_logo.png` and wire `arcade_ui.fnt/.png` plus adaptive vector helmet-and-star launcher icon and `#0B1020` system splash resources.
4. Run `scripts/generate_sfx.py` to synthesize all `26` SFX (`-0.7 dB` peak), `2` loops (`-4.5 dB` peak), and `4` music tracks (`-6.0 dB` peak), and verify every WAV file with `ffmpeg -af volumedetect`.

### Phase 3: Rendering, Dual Touch Controls, Audio & Option A UI
1. Implement `PlatoonSprites.kt`, `TileAndBackdropRenderer.kt`, and `PlatoonWorldRenderer.kt` (strict painter's order, Y-sorting, dynamic shadows, live parabolic grenade arc & blast-radius ring, `GL_BLEND` hygiene, zero per-frame allocations).
2. Implement `PlatoonInputController.kt` (pointer-isolated `TWIN-STICK` / `TAP COMMAND`, Fireteam Rail `ALL`/`A`/`B`/`C`/`SPLIT`, contextual `BOARD/EXIT`, Left-Handed swap, hardware keyboard/mouse shortcuts) and `PlatoonAudioController.kt` (cooldown SFX, clean vehicle/rotor loop stop on pause/debrief/game over, `Full 16-Bit` / `Amiga Classic` / `Off` music modes, haptics, `reducedMotion`).
3. Implement `GameUiPrimitives.kt`, `StartupSplashController.kt`, `MemorialHillOverlay.kt`, `PlatoonHudAndModals.kt`, `GameRepository.kt`, `PocketPlatoonGdxGame.kt`, and `AndroidLauncher.kt`.

### Phase 4: Full Verification Gate, `Pixel_10` Smoke Test & Local Commit
1. Run full Gradle verification:
   ```bash
   JAVA_HOME="/Applications/Android Studio.app/Contents/jbr/Contents/Home" \
     ./gradlew :app:testDebugUnitTest :app:lintDebug :app:assembleRelease
   ```
2. Verify `16 KB` ELF page alignment (`align 2**14` or `2**16`) on all `lib/arm64-v8a/*.so` and `x86_64` entries inside `app-release.apk` via `llvm-objdump -p`.
3. Install and smoke-test `app-release.apk` on `Pixel_10` (`-s emulator-5564`):
   - Measure cold start via `am start -W`.
   - Exercise Title, Memorial Hill briefing & roster inspection, Campaign gameplay (`TWIN-STICK` + `TAP COMMAND`, Squad Split & Overwatch, Grenades/Rockets/Homing Missiles/EMP, Jeep/Skidoo/Tank/Chopper boarding, Water/Quicksand/Teleporter hazards, Sector Boss fight, Phase Debrief & Rank Promotions), `ARCADE BLITZ` mode, Pause/Resume + `HOME` auto-pause, Settings (`Amiga Classic` audio, `CLASSIC 1993` ruleset, Left-Handed layout), How To Play, and About screen.
   - Confirm clean `logcat` (zero crashes/ANRs/OpenGL errors) and capture verified screenshots into `screenshots/`.
4. Write `README.md` with screenshot gallery, *Cannon Fodder 1 / 2 / 3* heritage summary, architecture tree, and `[MIT](LICENSE)` link, then initialize local git and commit verified changes cleanly on `main` (never push to remote or publish to Google Play without explicit approval).
