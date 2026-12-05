package com.happypuppy.pocketplatoon.render

import com.badlogic.gdx.Gdx
import com.badlogic.gdx.graphics.Texture
import com.badlogic.gdx.graphics.Texture.TextureFilter
import com.badlogic.gdx.graphics.g2d.BitmapFont
import com.happypuppy.pocketplatoon.sim.BiomeId
import com.happypuppy.pocketplatoon.sim.BossType
import com.happypuppy.pocketplatoon.sim.EnemyKind
import com.happypuppy.pocketplatoon.sim.StructureKind
import com.happypuppy.pocketplatoon.sim.VehicleType

/**
 * Centralized GPU texture & font registry for Pocket Platoon.
 * All assets are disposed cleanly in dispose().
 */
class PlatoonSprites {
    val font: BitmapFont = BitmapFont(Gdx.files.internal("fonts/arcade_ui.fnt")).apply {
        region.texture.setFilter(TextureFilter.Linear, TextureFilter.Linear)
    }
    val happyPuppyLogo: Texture = loadLinear("images/happy_puppy_logo.png")

    // 6 Widescreen Backdrops
    val bgMemorialHill: Texture = loadLinear("sprites/bg_memorial_hill.png")
    val bgBiomeJungle: Texture = loadLinear("sprites/bg_biome_jungle.png")
    val bgBiomeArctic: Texture = loadLinear("sprites/bg_biome_arctic.png")
    val bgBiomeDesert: Texture = loadLinear("sprites/bg_biome_desert.png")
    val bgBiomeTimewarp: Texture = loadLinear("sprites/bg_biome_timewarp.png")
    val bgBiomeXeno: Texture = loadLinear("sprites/bg_biome_xeno.png")

    // Troopers & NPCs (9)
    val trooperAllyIdle: Texture = loadLinear("sprites/trooper_ally_idle.png")
    val trooperAllyRun: Texture = loadLinear("sprites/trooper_ally_run.png")
    val trooperAllySwim: Texture = loadLinear("sprites/trooper_ally_swim.png")
    val enemyGrunt: Texture = loadLinear("sprites/enemy_grunt.png")
    val enemyKnight: Texture = loadLinear("sprites/enemy_knight.png")
    val enemyMobster: Texture = loadLinear("sprites/enemy_mobster.png")
    val enemyXeno: Texture = loadLinear("sprites/enemy_xeno.png")
    val npcHostage: Texture = loadLinear("sprites/npc_hostage.png")
    val npcCivilian: Texture = loadLinear("sprites/npc_civilian.png")

    // Vehicles (5)
    val vehJeep: Texture = loadLinear("sprites/veh_jeep.png")
    val vehSkidoo: Texture = loadLinear("sprites/veh_skidoo.png")
    val vehTankBody: Texture = loadLinear("sprites/veh_tank_body.png")
    val vehTankTurret: Texture = loadLinear("sprites/veh_tank_turret.png")
    val vehChopper: Texture = loadLinear("sprites/veh_chopper.png")

    // Structures & Turrets (8)
    val structHutJungle: Texture = loadLinear("sprites/struct_hut_jungle.png")
    val structBunkerConcrete: Texture = loadLinear("sprites/struct_bunker_concrete.png")
    val structCastleTower: Texture = loadLinear("sprites/struct_castle_tower.png")
    val structXenoHive: Texture = loadLinear("sprites/struct_xeno_hive.png")
    val structRubble: Texture = loadLinear("sprites/struct_rubble.png")
    val turretGun: Texture = loadLinear("sprites/turret_gun.png")
    val turretRocket: Texture = loadLinear("sprites/turret_rocket.png")
    val propCheckpointFlag: Texture = loadLinear("sprites/prop_checkpoint_flag.png")

    // Destructibles, Traps & Pickups (10)
    val propSandbags: Texture = loadLinear("sprites/prop_sandbags.png")
    val propFuelBarrel: Texture = loadLinear("sprites/prop_fuel_barrel.png")
    val propAmmoCrate: Texture = loadLinear("sprites/prop_ammo_crate.png")
    val propMedkit: Texture = loadLinear("sprites/prop_medkit.png")
    val propRankStar: Texture = loadLinear("sprites/prop_rank_star.png")
    val propMine: Texture = loadLinear("sprites/prop_mine.png")
    val propSpikes: Texture = loadLinear("sprites/prop_spikes.png")
    val propTeleporter: Texture = loadLinear("sprites/prop_teleporter.png")
    val propMemorialMarker: Texture = loadLinear("sprites/prop_memorial_marker.png")
    val propTreeCover: Texture = loadLinear("sprites/prop_tree_cover.png")

    // 4 Sector Bosses
    val bossIronGoliath: Texture = loadLinear("sprites/boss_iron_goliath.png")
    val bossFrostfireDreadnought: Texture = loadLinear("sprites/boss_frostfire_dreadnought.png")
    val bossSyndicateTrain: Texture = loadLinear("sprites/boss_syndicate_train.png")
    val bossXenoOvermind: Texture = loadLinear("sprites/boss_xeno_overmind.png")

    // Ordnance & FX (6)
    val fxGrenade: Texture = loadLinear("sprites/fx_grenade.png")
    val fxRocket: Texture = loadLinear("sprites/fx_rocket.png")
    val fxMissileHoming: Texture = loadLinear("sprites/fx_missile_homing.png")
    val fxExplosion1: Texture = loadLinear("sprites/fx_explosion_1.png")
    val fxExplosion2: Texture = loadLinear("sprites/fx_explosion_2.png")
    val fxExplosion3: Texture = loadLinear("sprites/fx_explosion_3.png")

    private val allTextures = listOf(
        happyPuppyLogo,
        bgMemorialHill, bgBiomeJungle, bgBiomeArctic, bgBiomeDesert, bgBiomeTimewarp, bgBiomeXeno,
        trooperAllyIdle, trooperAllyRun, trooperAllySwim,
        enemyGrunt, enemyKnight, enemyMobster, enemyXeno, npcHostage, npcCivilian,
        vehJeep, vehSkidoo, vehTankBody, vehTankTurret, vehChopper,
        structHutJungle, structBunkerConcrete, structCastleTower, structXenoHive, structRubble,
        turretGun, turretRocket, propCheckpointFlag,
        propSandbags, propFuelBarrel, propAmmoCrate, propMedkit, propRankStar,
        propMine, propSpikes, propTeleporter, propMemorialMarker, propTreeCover,
        bossIronGoliath, bossFrostfireDreadnought, bossSyndicateTrain, bossXenoOvermind,
        fxGrenade, fxRocket, fxMissileHoming, fxExplosion1, fxExplosion2, fxExplosion3,
    )

    fun backdropFor(biome: BiomeId): Texture = when (biome) {
        BiomeId.JUNGLE -> bgBiomeJungle
        BiomeId.ARCTIC -> bgBiomeArctic
        BiomeId.DESERT -> bgBiomeDesert
        BiomeId.TIMEWARP -> bgBiomeTimewarp
        BiomeId.XENO -> bgBiomeXeno
    }

    fun enemyTexture(kind: EnemyKind): Texture = when (kind) {
        EnemyKind.GRUNT -> enemyGrunt
        EnemyKind.KNIGHT -> enemyKnight
        EnemyKind.MOBSTER -> enemyMobster
        EnemyKind.XENO -> enemyXeno
    }

    fun structureTexture(kind: StructureKind, destroyed: Boolean): Texture {
        if (destroyed) return structRubble
        return when (kind) {
            StructureKind.HUT_JUNGLE -> structHutJungle
            StructureKind.BUNKER_CONCRETE -> structBunkerConcrete
            StructureKind.CASTLE_TOWER -> structCastleTower
            StructureKind.XENO_HIVE -> structXenoHive
            StructureKind.TURRET_GUN -> turretGun
            StructureKind.TURRET_ROCKET -> turretRocket
        }
    }

    fun bossTexture(type: BossType): Texture = when (type) {
        BossType.IRON_GOLIATH -> bossIronGoliath
        BossType.FROSTFIRE_DREADNOUGHT -> bossFrostfireDreadnought
        BossType.SYNDICATE_ARMORED_TRAIN -> bossSyndicateTrain
        BossType.XENO_OVERMIND_CORE -> bossXenoOvermind
    }

    fun vehicleTexture(type: VehicleType): Texture = when (type) {
        VehicleType.JEEP -> vehJeep
        VehicleType.SKIDOO -> vehSkidoo
        VehicleType.TANK -> vehTankBody
        VehicleType.CHOPPER -> vehChopper
    }

    fun explosionTexture(progress: Float): Texture = when {
        progress < 0.33f -> fxExplosion1
        progress < 0.68f -> fxExplosion2
        else -> fxExplosion3
    }

    private fun loadLinear(path: String): Texture =
        Texture(Gdx.files.internal(path)).apply {
            setFilter(TextureFilter.Linear, TextureFilter.Linear)
        }

    fun dispose() {
        font.dispose()
        for (tex in allTextures) {
            tex.dispose()
        }
    }
}
