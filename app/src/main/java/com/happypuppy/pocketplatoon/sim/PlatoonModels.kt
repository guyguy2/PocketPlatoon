package com.happypuppy.pocketplatoon.sim

import kotlin.math.sqrt

enum class GameMode {
    CAMPAIGN,
    ARCADE_BLITZ,
}

enum class Ruleset(val label: String, val scoreMultiplier: Float) {
    TACTICAL("TACTICAL", 1.0f),
    CLASSIC_1993("CLASSIC 1993", 1.5f),
}

enum class GamePhase {
    INTRO,
    READY,
    MEMORIAL_HILL,
    PLAYING,
    PAUSED,
    PHASE_DEBRIEF,
    VICTORY,
    GAME_OVER,
}

enum class MusicMode(val label: String) {
    FULL_16BIT("FULL 16-BIT"),
    AMIGA_CLASSIC("AMIGA CLASSIC"),
    OFF("OFF"),
}

enum class ControlScheme(val label: String) {
    TWIN_STICK("TWIN-STICK"),
    TAP_COMMAND("TAP COMMAND"),
}

enum class OrdnanceType(
    val shortLabel: String,
    val blastRadius: Float,
    val baseDamage: Float,
    val maxRange: Float,
) {
    GRENADE("GREN", 46f, 90f, 210f),
    ROCKET("RKT", 52f, 120f, 340f),
    HOMING("HOMING", 56f, 150f, 420f),
    EMP("EMP", 72f, 0f, 220f),
    AIRSTRIKE("AIR", 88f, 165f, 320f),
}

enum class VehicleType(
    val label: String,
    val maxHp: Float,
    val speed: Float,
    val capacity: Int,
) {
    JEEP("JEEP", 200f, 215f, 4),
    SKIDOO("SKIDOO", 130f, 225f, 2),
    TANK("TANK", 420f, 135f, 4),
    CHOPPER("CHOPPER", 260f, 235f, 6),
}

enum class FireteamId(val shortLabel: String) {
    ALL("ALL"),
    ALPHA("A"),
    BRAVO("B"),
    CHARLIE("C"),
}

enum class BiomeId(val label: String, val backdropKey: String) {
    JUNGLE("EMERALD JUNGLE", "bg_biome_jungle"),
    ARCTIC("FROSTBITE", "bg_biome_arctic"),
    DESERT("SANDSTORM", "bg_biome_desert"),
    TIMEWARP("TEMPORAL RIFT", "bg_biome_timewarp"),
    XENO("XENO MOTHERSHIP", "bg_biome_xeno"),
}

enum class WeatherType {
    NONE,
    RAIN,
    SNOW,
    SANDSTORM,
    SPORES,
}

enum class TileType {
    GROUND,
    ROAD,
    MUD,
    SHALLOW_WATER,
    DEEP_WATER,
    QUICKSAND,
    ICE,
    BRIDGE,
    BRIDGE_DESTROYED,
    WALL,
    SANDBAGS,
    CRACKED_WALL,
    MINE,
    SPIKE_TRAP,
    TELEPORTER_PAD,
    SWITCH_PAD,
    LASER_GATE,
    LZ_PAD,
    TREE,
}

enum class EnemyKind(
    val maxHp: Float,
    val speed: Float,
    val fireInterval: Float,
    val range: Float,
    val damage: Float,
    val scoreValue: Int,
) {
    GRUNT(28f, 76f, 1.45f, 220f, 1f, 50),
    KNIGHT(55f, 106f, 1.15f, 72f, 1f, 85),
    MOBSTER(36f, 86f, 1.05f, 240f, 1f, 75),
    XENO(48f, 96f, 1.10f, 250f, 1f, 110),
}

enum class StructureKind(
    val maxHp: Float,
    val spawner: Boolean,
    val turret: Boolean,
    val scoreValue: Int,
) {
    HUT_JUNGLE(110f, true, false, 200),
    BUNKER_CONCRETE(170f, true, false, 300),
    CASTLE_TOWER(190f, true, false, 320),
    XENO_HIVE(210f, true, false, 380),
    TURRET_GUN(120f, false, true, 240),
    TURRET_ROCKET(150f, false, true, 320),
}

enum class PickupKind {
    AMMO_GRENADE,
    AMMO_ROCKET,
    AMMO_HOMING,
    AMMO_EMP,
    AMMO_AIRSTRIKE,
    MEDKIT,
    RANK_STAR,
    GOLDEN_STAR,
}

enum class BossType(val title: String, val maxHp: Float, val spriteKey: String) {
    IRON_GOLIATH("IRON GOLIATH", 720f, "boss_iron_goliath"),
    FROSTFIRE_DREADNOUGHT("FROSTFIRE DREADNOUGHT", 860f, "boss_frostfire_dreadnought"),
    SYNDICATE_ARMORED_TRAIN("SYNDICATE ARMORED TRAIN", 980f, "boss_syndicate_train"),
    XENO_OVERMIND_CORE("XENO OVERMIND CORE", 1180f, "boss_xeno_overmind"),
}

data class GridPos(val col: Int, val row: Int)

data class Trooper(
    val id: Int,
    val name: String,
    var rank: Int = 1,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var aimAngleRad: Float = 0f,
    var hp: Int = 3,
    var maxHp: Int = 3,
    var fireteam: FireteamId = FireteamId.ALPHA,
    var anchorX: Float = x,
    var anchorY: Float = y,
    var vehicleId: Int? = null,
    var fireCooldown: Float = 0f,
    var quicksandTimer: Float = 0f,
    var teleportCooldown: Float = 0f,
    var moving: Boolean = false,
    var inDeepWater: Boolean = false,
    var kills: Int = 0,
    var alive: Boolean = true,
)

data class EnemyUnit(
    val id: Int,
    val kind: EnemyKind,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var aimAngleRad: Float = 3.14159f,
    var hp: Float = kind.maxHp,
    var maxHp: Float = kind.maxHp,
    var fireCooldown: Float = 0.6f,
    var empTimer: Float = 0f,
    var patrolOriginX: Float = x,
    var patrolOriginY: Float = y,
    var patrolTimer: Float = 0f,
    var alive: Boolean = true,
)

data class Structure(
    val id: Int,
    val kind: StructureKind,
    val x: Float,
    val y: Float,
    val radius: Float = 26f,
    var hp: Float = kind.maxHp,
    var maxHp: Float = kind.maxHp,
    var spawnTimer: Float = 4.2f,
    var fireCooldown: Float = 1.6f,
    var empTimer: Float = 0f,
    var aimAngleRad: Float = 3.14159f,
    val mandatory: Boolean = true,
    var destroyed: Boolean = false,
)

data class Vehicle(
    val id: Int,
    val type: VehicleType,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var bodyAngleRad: Float = 0f,
    var turretAngleRad: Float = 0f,
    var hp: Float = type.maxHp,
    var maxHp: Float = type.maxHp,
    var primaryCooldown: Float = 0f,
    var secondaryCooldown: Float = 0f,
    var empTimer: Float = 0f,
    var friendlySlowTimer: Float = 0f,
    var occupiedByPlayer: Boolean = false,
    var destroyed: Boolean = false,
)

data class Hostage(
    val id: Int,
    var x: Float,
    var y: Float,
    var rescued: Boolean = false,
    var extracted: Boolean = false,
    var followingFireteam: FireteamId = FireteamId.ALPHA,
    var alive: Boolean = true,
)

data class Civilian(
    val id: Int,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var wanderTimer: Float = 0f,
    var alive: Boolean = true,
)

data class FuelBarrel(
    val id: Int,
    val x: Float,
    val y: Float,
    var hp: Float = 22f,
    var detonated: Boolean = false,
)

data class PickupItem(
    val id: Int,
    val kind: PickupKind,
    val x: Float,
    val y: Float,
    val amount: Int,
    var collected: Boolean = false,
)

data class CheckpointBeacon(
    val id: Int,
    val x: Float,
    val y: Float,
    var captured: Boolean = false,
)

enum class ProjectileKind {
    PLAYER_BULLET,
    ENEMY_BULLET,
    GRENADE,
    ROCKET,
    HOMING_MISSILE,
    EMP_GRENADE,
    AIRSTRIKE_FLARE,
    AIRSTRIKE_BOMB,
    TANK_SHELL,
    BOSS_MORTAR,
}

data class Projectile(
    val id: Int,
    val kind: ProjectileKind,
    val fromPlayer: Boolean,
    var x: Float,
    var y: Float,
    var z: Float = 0f,
    var vx: Float,
    var vy: Float,
    var vz: Float = 0f,
    var distanceTraveled: Float = 0f,
    val maxRange: Float = 360f,
    val blastRadius: Float = 0f,
    val damage: Float = 28f,
    var flightDuration: Float = 0f,
    var elapsed: Float = 0f,
    val ownerTrooperId: Int = -1,
    var active: Boolean = true,
)

data class TelegraphZone(
    val id: Int,
    var x: Float,
    var y: Float,
    val radius: Float,
    var remaining: Float,
    val totalDuration: Float,
    val damage: Float,
    val isAirstrike: Boolean = false,
    val isPlayerStrike: Boolean = false,
    var detonated: Boolean = false,
)

data class ExplosionFx(
    var x: Float,
    var y: Float,
    var radius: Float,
    var elapsed: Float = 0f,
    var duration: Float = 0.42f,
    var isEmp: Boolean = false,
    var active: Boolean = true,
)

data class ScorchMark(
    val x: Float,
    val y: Float,
    val radius: Float,
)

data class FloatingText(
    var text: String,
    var x: Float,
    var y: Float,
    var elapsed: Float = 0f,
    var duration: Float = 1.25f,
    var colorToken: Int = 0, // 0=primary, 1=warn, 2=danger, 3=success
)

data class BossEntity(
    val type: BossType,
    var x: Float,
    var y: Float,
    var vx: Float = 0f,
    var vy: Float = 0f,
    var hp: Float = type.maxHp,
    var maxHp: Float = type.maxHp,
    var shieldHp: Float = when (type) {
        BossType.IRON_GOLIATH -> 180f
        BossType.XENO_OVERMIND_CORE -> 240f
        else -> 0f
    },
    var maxShieldHp: Float = when (type) {
        BossType.IRON_GOLIATH -> 180f
        BossType.XENO_OVERMIND_CORE -> 240f
        else -> 0f
    },
    var phase2: Boolean = false,
    var airborne: Boolean = false,
    var empTimer: Float = 0f,
    var attackTimer: Float = 1.5f,
    var stateTimer: Float = 0f,
    var turretCarCount: Int = if (type == BossType.SYNDICATE_ARMORED_TRAIN) 3 else 0,
    var aimAngleRad: Float = 3.14159f,
    var defeated: Boolean = false,
)

data class OrdnanceInventory(
    var grenades: Int = 6,
    var rockets: Int = 2,
    var homing: Int = 0,
    var emp: Int = 0,
    var airstrike: Int = 0,
) {
    fun count(type: OrdnanceType): Int = when (type) {
        OrdnanceType.GRENADE -> grenades
        OrdnanceType.ROCKET -> rockets
        OrdnanceType.HOMING -> homing
        OrdnanceType.EMP -> emp
        OrdnanceType.AIRSTRIKE -> airstrike
    }

    fun add(type: OrdnanceType, delta: Int) {
        when (type) {
            OrdnanceType.GRENADE -> grenades = (grenades + delta).coerceAtLeast(0)
            OrdnanceType.ROCKET -> rockets = (rockets + delta).coerceAtLeast(0)
            OrdnanceType.HOMING -> homing = (homing + delta).coerceAtLeast(0)
            OrdnanceType.EMP -> emp = (emp + delta).coerceAtLeast(0)
            OrdnanceType.AIRSTRIKE -> airstrike = (airstrike + delta).coerceAtLeast(0)
        }
    }

    fun consume(type: OrdnanceType): Boolean {
        if (count(type) <= 0) return false
        add(type, -1)
        return true
    }

    fun copy(): OrdnanceInventory = OrdnanceInventory(grenades, rockets, homing, emp, airstrike)
}

data class FallenTrooper(
    val name: String,
    val rankReached: Int,
    val missionLabel: String,
)

data class TrooperPromotionEntry(
    val name: String,
    val oldRank: Int,
    val newRank: Int,
    val kills: Int,
)

data class PhaseDebriefSummary(
    val missionLabel: String,
    val missionTitle: String,
    val phaseScore: Int,
    val hostagesSaved: Int,
    val cleanCivilianBonus: Int,
    val promotions: List<TrooperPromotionEntry>,
    val fallenInPhase: List<FallenTrooper>,
    val campaignCompleted: Boolean,
)

sealed class SimEvent {
    data object RifleShot : SimEvent()
    data object VetBurstShot : SimEvent()
    data object GrenadeThrow : SimEvent()
    data object GrenadeBounce : SimEvent()
    data object RocketFire : SimEvent()
    data object HomingLock : SimEvent()
    data object EmpBlast : SimEvent()
    data object AirstrikeWhistle : SimEvent()
    data object ExplosionSmall : SimEvent()
    data object ExplosionBuilding : SimEvent()
    data object ExplosionChain : SimEvent()
    data object MetalRicochet : SimEvent()
    data object TrooperHit : SimEvent()
    data object TrooperDown : SimEvent()
    data object WaterSplash : SimEvent()
    data object QuicksandPull : SimEvent()
    data object MineClick : SimEvent()
    data object TeleporterWarp : SimEvent()
    data object GateUnlock : SimEvent()
    data object VehicleBoard : SimEvent()
    data object CratePickup : SimEvent()
    data object MedkitHeal : SimEvent()
    data object RankPromote : SimEvent()
    data object HostageSaved : SimEvent()
    data object CheckpointCapture : SimEvent()
    data object UiClick : SimEvent()
    data class Toast(val message: String, val isWarning: Boolean = false) : SimEvent()
    data class HapticPulse(val heavy: Boolean = false) : SimEvent()
}

data class InputState(
    var moveX: Float = 0f,
    var moveY: Float = 0f,
    var aimX: Float = 0f,
    var aimY: Float = 0f,
    var firingRifle: Boolean = false,
    var tapMoveTargetX: Float? = null,
    var tapMoveTargetY: Float? = null,
)

data class GameSettings(
    var soundEnabled: Boolean = true,
    var musicMode: MusicMode = MusicMode.FULL_16BIT,
    var hapticsEnabled: Boolean = true,
    var controlScheme: ControlScheme = ControlScheme.TWIN_STICK,
    var leftHanded: Boolean = false,
    var autoFireAssist: Boolean = false,
    var reducedMotion: Boolean = false,
    var preferredRuleset: Ruleset = Ruleset.TACTICAL,
)

data class TrooperSaveRecord(
    val name: String,
    val rank: Int,
    val kills: Int,
)

data class CampaignSaveSlot(
    val theater: Int = 1,
    val mission: Int = 1,
    val phase: Int = 1,
    val ruleset: Ruleset = Ruleset.TACTICAL,
    val score: Int = 0,
    val nextRecruitIndex: Int = 4,
    val roster: List<TrooperSaveRecord> = emptyList(),
    val fallenLedger: List<FallenTrooper> = emptyList(),
    val inventory: OrdnanceInventory = OrdnanceInventory(),
)

data class SaveData(
    var campaignHighScore: Int = 0,
    var arcadeHighScore: Int = 0,
    var bestTheaterReached: Int = 1,
    var settings: GameSettings = GameSettings(),
    var activeCampaignSlot: CampaignSaveSlot? = null,
)

data class AimPreview(
    val active: Boolean = false,
    val ordnance: OrdnanceType = OrdnanceType.GRENADE,
    val targetX: Float = 0f,
    val targetY: Float = 0f,
    val blastRadius: Float = 46f,
    val allyInBlast: Boolean = false,
    val arcPointsX: FloatArray = FloatArray(10),
    val arcPointsY: FloatArray = FloatArray(10),
)

class SplitMix64(seed: Long) {
    private var state: Long = seed

    fun nextLong(): Long {
        state += -0x61c8864680b583ebL
        var z = state
        z = (z xor (z ushr 30)) * -0x40a7b892e31b1a47L
        z = (z xor (z ushr 27)) * -0x6b2d0f27285b3f85L
        return z xor (z ushr 31)
    }

    fun nextFloat(): Float {
        val v = (nextLong() ushr 40).toInt() and 0xFFFFFF
        return v / 16777216f
    }

    fun nextInt(bound: Int): Int {
        if (bound <= 1) return 0
        val raw = (nextLong() ushr 1) % bound.toLong()
        return raw.toInt()
    }

    fun range(min: Float, max: Float): Float = min + (max - min) * nextFloat()
}

internal fun distSq(ax: Float, ay: Float, bx: Float, by: Float): Float {
    val dx = bx - ax
    val dy = by - ay
    return dx * dx + dy * dy
}

internal fun dist(ax: Float, ay: Float, bx: Float, by: Float): Float = sqrt(distSq(ax, ay, bx, by))
