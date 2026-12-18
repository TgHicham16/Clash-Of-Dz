package com.example.game.engine

import com.example.data.NumidianHeroConfig
import com.example.game.model.AirdropCrate
import com.example.game.model.AirdropKind
import com.example.game.model.BannerEvent
import com.example.game.model.BattlePhase
import com.example.game.model.DefenseType
import com.example.game.model.EffectKind
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyType
import com.example.game.model.GameCommand
import com.example.game.model.GameState
import com.example.game.model.MapConfig
import com.example.game.model.PlacedDefense
import com.example.game.model.Point2D
import com.example.game.model.ProjectileEntity
import com.example.game.model.UltimateSkillType
import com.example.game.model.VisualEffect
import kotlin.math.ceil

/**
 * Pure Kotlin real-time simulation engine for Clash of DZ.
 * Supports both Campaign arenas and Endless Survival Mode, plus Jugurtha's Numidian Hero aura & charge.
 */
class GameEngine(
    private val map: MapConfig,
    private val cardLevels: Map<DefenseType, Int> = emptyMap(),
    private val heroLevel: Int = 1
) {
    private val clampedHeroLevel = heroLevel.coerceIn(1, NumidianHeroConfig.MAX_LEVEL)
    private var nextEntityId = 1
    private var spawnTimerSec = 1.6f
    private var spawnedCount = 0
    private var firstAirdropTriggered = false
    private var secondAirdropTriggered = false
    private var nextEndlessAirdropSec = 28f
    private var lastEndlessBossWave = 0
    private var bossSpawned = false
    private var doubleEnergyAnnounced = false

    private val groundSegmentLengths: List<Float> = computeSegmentLengths(map.groundWaypoints)
    private val groundTotalLength: Float = groundSegmentLengths.sum().coerceAtLeast(0.001f)
    private val airSegmentLengths: List<Float> = computeSegmentLengths(map.airWaypoints)
    private val airTotalLength: Float = airSegmentLengths.sum().coerceAtLeast(0.001f)

    var state: GameState = GameState(map = map)
        private set

    fun dispatch(command: GameCommand): Boolean {
        when (command) {
            is GameCommand.TogglePause -> {
                if (state.phase == BattlePhase.RUNNING && command.paused) {
                    state = state.copy(phase = BattlePhase.PAUSED)
                    return true
                }
                if (state.phase == BattlePhase.PAUSED && !command.paused) {
                    state = state.copy(phase = BattlePhase.RUNNING)
                    return true
                }
                return false
            }
            is GameCommand.RescueCastle -> {
                if (state.phase != BattlePhase.DEFEAT || state.rescueUsed) return false
                val restoredHp = (state.maxCastleHp * 0.5f).toInt().coerceAtLeast(1)
                // Push back enemies near castle and clear immediate threat
                val pushedEnemies = state.enemies.map { e ->
                    e.copy(
                        pathProgress = (e.pathProgress - 0.25f).coerceAtLeast(0.05f),
                        position = samplePath(e.flying, (e.pathProgress - 0.25f).coerceAtLeast(0.05f)),
                        slowTimerSec = 3.0f
                    )
                }
                state = state.copy(
                    phase = BattlePhase.RUNNING,
                    castleHp = restoredHp,
                    rescueUsed = true,
                    energy = (state.energy + 4f).coerceAtMost(state.maxEnergy),
                    enemies = pushedEnemies,
                    effects = state.effects + VisualEffect(
                        id = nextEntityId++,
                        kind = EffectKind.BUILD_SPARKLE,
                        position = map.castlePosition,
                        radius = 0.24f,
                        ttlSec = 0.8f,
                        maxTtlSec = 0.8f
                    ),
                    bannerEvent = BannerEvent.CASTLE_RESCUED,
                    bannerTtlSec = 3.0f
                )
                return true
            }
            else -> Unit
        }

        if (state.phase != BattlePhase.RUNNING) return false

        return when (command) {
            is GameCommand.PlaceDefense -> handlePlaceDefense(command.slotId, command.defenseType)
            is GameCommand.UpgradeDefense -> handleUpgradeDefense(command.slotId)
            is GameCommand.SellDefense -> handleSellDefense(command.slotId)
            is GameCommand.SpawnEnemy -> handleSpawnEnemy(command.enemyType)
            is GameCommand.TriggerUltimate -> handleTriggerUltimate(command.skill)
            is GameCommand.CollectAirdrop -> handleCollectAirdrop(command.airdropId)
            else -> false
        }
    }

    private fun handlePlaceDefense(slotId: Int, type: DefenseType): Boolean {
        val slot = map.slots.firstOrNull { it.id == slotId } ?: return false
        if (state.defenses.any { it.slotId == slotId }) return false
        if (state.energy < type.buildCost) return false

        val placed = PlacedDefense(
            slotId = slotId,
            type = type,
            level = 1,
            position = slot.position,
            totalInvestedEnergy = type.buildCost
        )
        state = state.copy(
            energy = (state.energy - type.buildCost).coerceAtLeast(0f),
            defenses = state.defenses + placed,
            placedDefenseCount = state.placedDefenseCount + 1,
            effects = state.effects + VisualEffect(
                id = nextEntityId++,
                kind = EffectKind.BUILD_SPARKLE,
                position = slot.position,
                radius = 0.08f,
                ttlSec = 0.45f,
                maxTtlSec = 0.45f
            )
        )
        return true
    }

    private fun handleUpgradeDefense(slotId: Int): Boolean {
        val existing = state.defenses.firstOrNull { it.slotId == slotId } ?: return false
        if (existing.level >= 3) return false
        val cost = existing.type.upgradeCostFor(existing.level)
        if (cost <= 0 || state.energy < cost) return false

        val updated = existing.copy(
            level = existing.level + 1,
            totalInvestedEnergy = existing.totalInvestedEnergy + cost
        )
        state = state.copy(
            energy = (state.energy - cost).coerceAtLeast(0f),
            defenses = state.defenses.map { if (it.slotId == slotId) updated else it },
            upgradedDefenseCount = state.upgradedDefenseCount + 1,
            effects = state.effects + VisualEffect(
                id = nextEntityId++,
                kind = EffectKind.BUILD_SPARKLE,
                position = existing.position,
                radius = 0.10f,
                ttlSec = 0.5f,
                maxTtlSec = 0.5f
            )
        )
        return true
    }

    private fun handleSellDefense(slotId: Int): Boolean {
        val existing = state.defenses.firstOrNull { it.slotId == slotId } ?: return false
        val refund = (existing.totalInvestedEnergy * 0.5f).coerceAtLeast(1f)
        state = state.copy(
            energy = (state.energy + refund).coerceAtMost(state.maxEnergy),
            defenses = state.defenses.filterNot { it.slotId == slotId },
            effects = state.effects + VisualEffect(
                id = nextEntityId++,
                kind = EffectKind.BUILD_SPARKLE,
                position = existing.position,
                radius = 0.07f,
                ttlSec = 0.35f,
                maxTtlSec = 0.35f
            )
        )
        return true
    }

    private fun handleSpawnEnemy(type: EnemyType): Boolean {
        val startPos = samplePath(type.flying, 0f)
        val scaledHp = type.baseHp * map.enemyHpMultiplier * (1f + state.elapsedSec / 260f)
        val enemy = EnemyEntity(
            id = nextEntityId++,
            type = type,
            position = startPos,
            hp = scaledHp,
            maxHp = scaledHp,
            pathProgress = 0f,
            flying = type.flying
        )
        state = state.copy(enemies = state.enemies + enemy)
        return true
    }

    private fun handleTriggerUltimate(skill: UltimateSkillType): Boolean {
        if (state.ultimateCharge < 100f) return false
        val newEffects = mutableListOf<VisualEffect>()
        var updatedEnemies = state.enemies
        var killsDelta = 0
        var newFreezeSec = state.globalFreezeSec

        var updatedCastleHp = state.castleHp

        when (skill) {
            UltimateSkillType.METEOR_SHOWER -> {
                val surviving = mutableListOf<EnemyEntity>()
                for (enemy in updatedEnemies) {
                    val dmg = if (enemy.type.isBossUnit) 240f else 190f
                    val remaining = enemy.hp - dmg
                    newEffects.add(
                        VisualEffect(
                            id = nextEntityId++,
                            kind = EffectKind.METEOR_IMPACT,
                            position = enemy.position,
                            radius = 0.11f,
                            ttlSec = 0.65f,
                            maxTtlSec = 0.65f
                        )
                    )
                    if (remaining <= 0f) {
                        killsDelta++
                    } else {
                        surviving.add(enemy.copy(hp = remaining, hitFlashSec = 0.25f))
                    }
                }
                if (newEffects.isEmpty()) {
                    newEffects.add(
                        VisualEffect(
                            id = nextEntityId++,
                            kind = EffectKind.METEOR_IMPACT,
                            position = Point2D(0.5f, 0.45f),
                            radius = 0.16f,
                            ttlSec = 0.65f,
                            maxTtlSec = 0.65f
                        )
                    )
                }
                updatedEnemies = surviving
            }
            UltimateSkillType.FREEZE_SCREEN -> {
                newFreezeSec = 5.0f
                updatedEnemies = updatedEnemies.map { it.copy(slowTimerSec = 5.0f) }
                newEffects.add(
                    VisualEffect(
                        id = nextEntityId++,
                        kind = EffectKind.FROST_RING,
                        position = Point2D(0.5f, 0.48f),
                        radius = 0.46f,
                        ttlSec = 0.9f,
                        maxTtlSec = 0.9f
                    )
                )
            }
            UltimateSkillType.NUMIDIAN_CHARGE -> {
                // Jugurtha's Cavalry Charge: hero-scaled shockwave + Castle fortification heal
                val chargeDmg = NumidianHeroConfig.chargeDamage(clampedHeroLevel)
                val healAmount = (state.maxCastleHp * NumidianHeroConfig.castleHealPercent(clampedHeroLevel) / 100f)
                    .toInt().coerceAtLeast(10)
                updatedCastleHp = (state.castleHp + healAmount).coerceAtMost(state.maxCastleHp)

                val surviving = mutableListOf<EnemyEntity>()
                for (enemy in updatedEnemies) {
                    val remaining = enemy.hp - chargeDmg
                    newEffects.add(
                        VisualEffect(
                            id = nextEntityId++,
                            kind = EffectKind.AIRDROP_BURST,
                            position = enemy.position,
                            radius = 0.12f,
                            ttlSec = 0.6f,
                            maxTtlSec = 0.6f
                        )
                    )
                    if (remaining <= 0f) {
                        killsDelta++
                    } else {
                        surviving.add(
                            enemy.copy(
                                hp = remaining,
                                pathProgress = (enemy.pathProgress - 0.10f).coerceAtLeast(0.02f),
                                position = samplePath(enemy.flying, (enemy.pathProgress - 0.10f).coerceAtLeast(0.02f)),
                                hitFlashSec = 0.25f
                            )
                        )
                    }
                }
                newEffects.add(
                    VisualEffect(
                        id = nextEntityId++,
                        kind = EffectKind.BUILD_SPARKLE,
                        position = map.castlePosition,
                        radius = 0.24f,
                        ttlSec = 0.85f,
                        maxTtlSec = 0.85f
                    )
                )
                updatedEnemies = surviving
            }
        }

        state = state.copy(
            castleHp = updatedCastleHp,
            ultimateCharge = 0f,
            globalFreezeSec = newFreezeSec,
            enemies = updatedEnemies,
            totalKills = state.totalKills + killsDelta,
            ultimateUsedCount = state.ultimateUsedCount + 1,
            effects = state.effects + newEffects,
            bannerEvent = when (skill) {
                UltimateSkillType.METEOR_SHOWER -> BannerEvent.METEOR_SHOWER
                UltimateSkillType.FREEZE_SCREEN -> BannerEvent.ARENA_FROZEN
                UltimateSkillType.NUMIDIAN_CHARGE -> BannerEvent.NUMIDIAN_CHARGE
            },
            bannerTtlSec = 2.4f
        )
        return true
    }

    private fun handleCollectAirdrop(airdropId: Int): Boolean {
        val crate = state.airdrops.firstOrNull { it.id == airdropId } ?: return false
        val remainingCrates = state.airdrops.filterNot { it.id == airdropId }
        val newEffects = mutableListOf(
            VisualEffect(
                id = nextEntityId++,
                kind = EffectKind.AIRDROP_BURST,
                position = crate.position,
                radius = 0.15f,
                ttlSec = 0.6f,
                maxTtlSec = 0.6f
            )
        )

        when (crate.rewardKind) {
            AirdropKind.ENERGY_PACK -> {
                state = state.copy(
                    energy = (state.energy + 3f).coerceAtMost(state.maxEnergy),
                    airdrops = remainingCrates,
                    effects = state.effects + newEffects,
                    bannerEvent = BannerEvent.COLLECTED_ENERGY,
                    bannerTtlSec = 2.2f
                )
            }
            AirdropKind.BOMB_STRIKE -> {
                val surviving = mutableListOf<EnemyEntity>()
                var killsDelta = 0
                for (enemy in state.enemies) {
                    if (enemy.position.distanceTo(crate.position) <= 0.30f) {
                        val remaining = enemy.hp - 140f
                        if (remaining <= 0f) {
                            killsDelta++
                        } else {
                            surviving.add(enemy.copy(hp = remaining, hitFlashSec = 0.2f))
                        }
                    } else {
                        surviving.add(enemy)
                    }
                }
                newEffects.add(
                    VisualEffect(
                        id = nextEntityId++,
                        kind = EffectKind.CANNON_EXPLOSION,
                        position = crate.position,
                        radius = 0.24f,
                        ttlSec = 0.55f,
                        maxTtlSec = 0.55f
                    )
                )
                state = state.copy(
                    enemies = surviving,
                    totalKills = state.totalKills + killsDelta,
                    airdrops = remainingCrates,
                    effects = state.effects + newEffects,
                    bannerEvent = BannerEvent.BOMB_EXPLODED,
                    bannerTtlSec = 2.2f
                )
            }
        }
        return true
    }

    fun tick(rawDtSec: Float) {
        if (state.phase != BattlePhase.RUNNING) return
        val dt = rawDtSec.coerceIn(0.001f, 0.05f)

        val newElapsed = state.elapsedSec + dt
        val newRemaining = if (map.isEndless) 9999f else (map.durationSec - newElapsed).coerceAtLeast(0f)
        val waveNumber = if (map.isEndless) {
            (1 + (newElapsed / 18f).toInt()).coerceAtMost(100)
        } else {
            (1 + (newElapsed / 20f).toInt()).coerceAtMost(5)
        }
        val doubleEnergy = if (map.isEndless) waveNumber >= 4 else newRemaining <= 30f
        val energyRate = if (doubleEnergy) 1f / 0.95f else 1f / 2.0f
        val energy = (state.energy + energyRate * dt).coerceAtMost(state.maxEnergy)
        val newGlobalFreeze = (state.globalFreezeSec - dt).coerceAtLeast(0f)

        var bannerEvt = state.bannerEvent
        var bannerTtl = (state.bannerTtlSec - dt).coerceAtLeast(0f)
        if (bannerTtl <= 0f) bannerEvt = null

        if (doubleEnergy && !doubleEnergyAnnounced) {
            doubleEnergyAnnounced = true
            bannerEvt = BannerEvent.DOUBLE_ENERGY
            bannerTtl = 3.0f
        }

        // Update state timer & energy before wave director spawns
        state = state.copy(
            elapsedSec = newElapsed,
            remainingSec = newRemaining,
            energy = energy,
            doubleEnergyActive = doubleEnergy,
            globalFreezeSec = newGlobalFreeze,
            waveNumber = waveNumber,
            bannerEvent = bannerEvt,
            bannerTtlSec = bannerTtl
        )

        // Solo WaveDirector drives SpawnEnemy commands
        runWaveDirector(dt, newElapsed, newRemaining, waveNumber)

        // Tactical Airdrop triggers
        val currentAirdrops = state.airdrops.mapNotNull { crate ->
            val nextTtl = crate.ttlSec - dt
            if (nextTtl <= 0f) null
            else crate.copy(ttlSec = nextTtl, fallProgress = (crate.fallProgress + dt * 1.4f).coerceAtMost(1f))
        }.toMutableList()

        if (map.isEndless) {
            if (newElapsed >= nextEndlessAirdropSec) {
                nextEndlessAirdropSec += 32f
                val isEnergy = (waveNumber % 2 == 1)
                currentAirdrops.add(
                    AirdropCrate(
                        id = nextEntityId++,
                        position = if (isEnergy) Point2D(0.50f, 0.44f) else Point2D(0.46f, 0.56f),
                        rewardKind = if (isEnergy) AirdropKind.ENERGY_PACK else AirdropKind.BOMB_STRIKE
                    )
                )
                state = state.copy(
                    bannerEvent = if (isEnergy) BannerEvent.AIRDROP_ENERGY else BannerEvent.AIRDROP_BOMB,
                    bannerTtlSec = 2.6f
                )
            }
        } else {
            val progressRatio = newElapsed / map.durationSec
            if (!firstAirdropTriggered && progressRatio >= 0.42f) {
                firstAirdropTriggered = true
                currentAirdrops.add(
                    AirdropCrate(
                        id = nextEntityId++,
                        position = Point2D(0.50f, 0.44f),
                        rewardKind = AirdropKind.ENERGY_PACK
                    )
                )
                state = state.copy(
                    bannerEvent = BannerEvent.AIRDROP_ENERGY,
                    bannerTtlSec = 2.8f
                )
            }
            if (!secondAirdropTriggered && progressRatio >= 0.74f) {
                secondAirdropTriggered = true
                currentAirdrops.add(
                    AirdropCrate(
                        id = nextEntityId++,
                        position = Point2D(0.46f, 0.56f),
                        rewardKind = AirdropKind.BOMB_STRIKE
                    )
                )
                state = state.copy(
                    bannerEvent = BannerEvent.AIRDROP_BOMB,
                    bannerTtlSec = 2.8f
                )
            }
        }

        // Move enemies along ground or air path
        var castleHp = state.castleHp
        val newEffects = state.effects.mapNotNull { eff ->
            val nextTtl = eff.ttlSec - dt
            if (nextTtl <= 0f) null else eff.copy(ttlSec = nextTtl)
        }.toMutableList()

        val activeEnemies = mutableListOf<EnemyEntity>()
        for (enemy in state.enemies) {
            val slowed = enemy.slowTimerSec > 0f
            val speedFactor = when {
                newGlobalFreeze > 0f -> 0.08f
                slowed -> enemy.slowFactor
                else -> 1.0f
            }
            val totalLen = if (enemy.flying) airTotalLength else groundTotalLength
            val stepProgress = (enemy.type.baseSpeed * map.enemySpeedMultiplier * speedFactor * dt) / totalLen
            val nextProgress = enemy.pathProgress + stepProgress
            if (nextProgress >= 1f) {
                castleHp = (castleHp - enemy.type.castleDamage).coerceAtLeast(0)
                newEffects.add(
                    VisualEffect(
                        id = nextEntityId++,
                        kind = EffectKind.CASTLE_HIT,
                        position = map.castlePosition,
                        radius = 0.14f,
                        ttlSec = 0.4f,
                        maxTtlSec = 0.4f
                    )
                )
            } else {
                activeEnemies.add(
                    enemy.copy(
                        pathProgress = nextProgress,
                        position = samplePath(enemy.flying, nextProgress),
                        slowTimerSec = (enemy.slowTimerSec - dt).coerceAtLeast(0f),
                        hitFlashSec = (enemy.hitFlashSec - dt).coerceAtLeast(0f)
                    )
                )
            }
        }

        // Defenses acquire targets & fire
        val newProjectiles = state.projectiles.toMutableList()
        val updatedDefenses = state.defenses.map { def ->
            var cd = (def.cooldownSec - dt).coerceAtLeast(0f)
            val flash = (def.muzzleFlashSec - dt).coerceAtLeast(0f)
            var lastTarget = def.lastTargetPos
            var newFlash = flash

            if (cd <= 0f) {
                val rangeBonus = 1f + (def.level - 1) * 0.08f
                val effectiveRange = def.type.range * rangeBonus
                val target = activeEnemies
                    .filter { enemy ->
                        (def.type.canHitAir || !enemy.flying) &&
                            def.position.distanceTo(enemy.position) <= effectiveRange
                    }
                    .maxByOrNull { it.pathProgress }

                if (target != null) {
                    val cardLvl = (cardLevels[def.type] ?: 1).coerceIn(1, 5)
                    val cardMult = 1f + (cardLvl - 1) * 0.10f
                    val heroAuraMult = 1f + NumidianHeroConfig.passiveTowerBonusPercent(clampedHeroLevel) / 100f
                    val inBattleMult = 1f + (def.level - 1) * 0.35f
                    val dmg = def.type.baseDamage * cardMult * heroAuraMult * inBattleMult
                    val fireRateMult = 1f - (def.level - 1) * 0.08f
                    cd = (def.type.fireIntervalSec * fireRateMult).coerceAtLeast(0.28f)
                    lastTarget = target.position
                    newFlash = 0.16f

                    if (def.type == DefenseType.LIGHTNING) {
                        // Instant chain-bolt strike
                        newEffects.add(
                            VisualEffect(
                                id = nextEntityId++,
                                kind = EffectKind.LIGHTNING_STRIKE,
                                position = def.position,
                                endPosition = target.position,
                                radius = 0.05f,
                                ttlSec = 0.22f,
                                maxTtlSec = 0.22f
                            )
                        )
                        newProjectiles.add(
                            ProjectileEntity(
                                id = nextEntityId++,
                                type = def.type,
                                from = def.position,
                                position = target.position,
                                targetEnemyId = target.id,
                                targetPos = target.position,
                                damage = dmg,
                                splashRadius = 0f,
                                slowFactor = 1f,
                                slowDurationSec = 0f,
                                armorBonusMultiplier = def.type.armorBonusMultiplier,
                                progress = 1f
                            )
                        )
                    } else {
                        newProjectiles.add(
                            ProjectileEntity(
                                id = nextEntityId++,
                                type = def.type,
                                from = def.position,
                                position = def.position,
                                targetEnemyId = target.id,
                                targetPos = target.position,
                                damage = dmg,
                                splashRadius = def.type.splashRadius,
                                slowFactor = def.type.slowFactor,
                                slowDurationSec = def.type.slowDurationSec,
                                armorBonusMultiplier = def.type.armorBonusMultiplier,
                                progress = 0f
                            )
                        )
                    }
                }
            }
            def.copy(cooldownSec = cd, lastTargetPos = lastTarget, muzzleFlashSec = newFlash)
        }

        // Advance projectiles & resolve hits
        val enemyMap = activeEnemies.associateBy { it.id }.toMutableMap()
        val survivingProjectiles = mutableListOf<ProjectileEntity>()
        var killsDelta = 0
        var ultimateCharge = state.ultimateCharge

        for (proj in newProjectiles) {
            val speed = when (proj.type) {
                DefenseType.ARCHER -> 4.8f
                DefenseType.FROST -> 3.6f
                DefenseType.CANNON -> 2.9f
                DefenseType.LIGHTNING -> 10f
            }
            val nextProg = proj.progress + speed * dt
            val liveTarget = enemyMap[proj.targetEnemyId]
            val dest = liveTarget?.position ?: proj.targetPos

            if (nextProg >= 1f) {
                if (proj.splashRadius > 0f) {
                    newEffects.add(
                        VisualEffect(
                            id = nextEntityId++,
                            kind = if (proj.type == DefenseType.FROST) EffectKind.FROST_RING else EffectKind.CANNON_EXPLOSION,
                            position = dest,
                            radius = proj.splashRadius,
                            ttlSec = 0.36f,
                            maxTtlSec = 0.36f
                        )
                    )
                    val impactedIds = enemyMap.values.filter { e ->
                        (proj.type.canHitAir || !e.flying) && e.position.distanceTo(dest) <= proj.splashRadius
                    }.map { it.id }

                    for (eid in impactedIds) {
                        val e = enemyMap[eid] ?: continue
                        val appliedDmg = computeEffectiveDamage(proj, e)
                        val rem = e.hp - appliedDmg
                        if (rem <= 0f) {
                            enemyMap.remove(eid)
                            killsDelta++
                            ultimateCharge = (ultimateCharge + e.type.ultimateCharge).coerceAtMost(100f)
                        } else {
                            val nextSlowTimer = maxOf(e.slowTimerSec, proj.slowDurationSec)
                            val nextSlowFactor = if (proj.slowDurationSec > 0f) {
                                if (e.slowTimerSec > 0f) minOf(e.slowFactor, proj.slowFactor) else proj.slowFactor
                            } else {
                                e.slowFactor
                            }
                            enemyMap[eid] = e.copy(
                                hp = rem,
                                hitFlashSec = 0.14f,
                                slowTimerSec = nextSlowTimer,
                                slowFactor = nextSlowFactor
                            )
                        }
                    }
                } else if (liveTarget != null) {
                    val appliedDmg = computeEffectiveDamage(proj, liveTarget)
                    val rem = liveTarget.hp - appliedDmg
                    if (rem <= 0f) {
                        enemyMap.remove(liveTarget.id)
                        killsDelta++
                        ultimateCharge = (ultimateCharge + liveTarget.type.ultimateCharge).coerceAtMost(100f)
                    } else {
                        val nextSlowTimer = maxOf(liveTarget.slowTimerSec, proj.slowDurationSec)
                        val nextSlowFactor = if (proj.slowDurationSec > 0f) {
                            if (liveTarget.slowTimerSec > 0f) minOf(liveTarget.slowFactor, proj.slowFactor) else proj.slowFactor
                        } else {
                            liveTarget.slowFactor
                        }
                        enemyMap[liveTarget.id] = liveTarget.copy(
                            hp = rem,
                            hitFlashSec = 0.14f,
                            slowTimerSec = nextSlowTimer,
                            slowFactor = nextSlowFactor
                        )
                    }
                }
            } else {
                survivingProjectiles.add(
                    proj.copy(
                        targetPos = dest,
                        position = proj.from.lerp(dest, nextProg),
                        progress = nextProg
                    )
                )
            }
        }

        val finalEnemies = enemyMap.values.sortedBy { it.pathProgress }
        val nextPhase = when {
            castleHp <= 0 -> BattlePhase.DEFEAT
            !map.isEndless && newRemaining <= 0f && finalEnemies.isEmpty() -> BattlePhase.VICTORY
            else -> BattlePhase.RUNNING
        }

        state = state.copy(
            phase = nextPhase,
            castleHp = castleHp,
            ultimateCharge = ultimateCharge,
            totalKills = state.totalKills + killsDelta,
            defenses = updatedDefenses,
            enemies = finalEnemies,
            projectiles = survivingProjectiles,
            effects = newEffects,
            airdrops = currentAirdrops
        )
    }

    private fun runWaveDirector(dt: Float, elapsedSec: Float, remainingSec: Float, waveNumber: Int) {
        if (!map.isEndless && remainingSec <= 5f) return

        if (map.isEndless) {
            if (waveNumber >= 3 && waveNumber % 3 == 0 && waveNumber != lastEndlessBossWave) {
                lastEndlessBossWave = waveNumber
                dispatch(GameCommand.SpawnEnemy(EnemyType.BOSS))
                state = state.copy(
                    bannerEvent = BannerEvent.BOSS_SPAWNED,
                    bannerTtlSec = 2.8f
                )
            }
        } else if (!bossSpawned && remainingSec <= 26f) {
            bossSpawned = true
            dispatch(GameCommand.SpawnEnemy(EnemyType.BOSS))
            state = state.copy(
                bannerEvent = BannerEvent.BOSS_SPAWNED,
                bannerTtlSec = 3.0f
            )
        }

        spawnTimerSec -= dt
        if (spawnTimerSec > 0f) return

        spawnedCount++
        val enemyType = when {
            elapsedSec < 16f -> EnemyType.INFANTRY
            elapsedSec < 34f -> when {
                spawnedCount % 4 == 0 -> EnemyType.FLYING
                spawnedCount % 3 == 0 -> EnemyType.ARMORED
                else -> EnemyType.INFANTRY
            }
            elapsedSec < 58f -> when {
                map.id == "constantine" && spawnedCount % 2 == 0 -> EnemyType.FLYING
                spawnedCount % 3 == 0 -> EnemyType.ARMORED
                spawnedCount % 4 == 0 -> EnemyType.FLYING
                else -> EnemyType.INFANTRY
            }
            else -> when {
                spawnedCount % 3 == 0 -> EnemyType.FLYING
                spawnedCount % 2 == 0 -> EnemyType.ARMORED
                else -> EnemyType.INFANTRY
            }
        }
        dispatch(GameCommand.SpawnEnemy(enemyType))

        val baseCadence = if (map.isEndless) {
            (2.0f - waveNumber * 0.11f).coerceAtLeast(0.72f)
        } else {
            when {
                remainingSec <= 30f -> 1.05f
                elapsedSec >= 45f -> 1.40f
                elapsedSec >= 20f -> 1.80f
                else -> 2.20f
            }
        }
        spawnTimerSec = baseCadence
    }

    private fun computeEffectiveDamage(proj: ProjectileEntity, enemy: EnemyEntity): Float {
        var dmg = proj.damage
        if (enemy.type.armorReduction > 0f) {
            dmg *= if (proj.type == DefenseType.LIGHTNING) {
                proj.armorBonusMultiplier
            } else {
                (1f - enemy.type.armorReduction) * proj.armorBonusMultiplier
            }
        } else if (enemy.flying && proj.type == DefenseType.LIGHTNING) {
            dmg *= 1.35f
        }
        return dmg
    }

    private fun computeSegmentLengths(points: List<Point2D>): List<Float> {
        if (points.size < 2) return emptyList()
        return (0 until points.lastIndex).map { i -> points[i].distanceTo(points[i + 1]) }
    }

    private fun samplePath(flying: Boolean, progress: Float): Point2D {
        val points = if (flying) map.airWaypoints else map.groundWaypoints
        val segs = if (flying) airSegmentLengths else groundSegmentLengths
        val total = if (flying) airTotalLength else groundTotalLength
        if (points.isEmpty()) return map.castlePosition
        if (points.size == 1) return points.first()

        val clamped = progress.coerceIn(0f, 1f)
        var targetDist = clamped * total
        for (i in segs.indices) {
            val len = segs[i]
            if (targetDist <= len || i == segs.lastIndex) {
                val localT = if (len <= 0.0001f) 1f else (targetDist / len).coerceIn(0f, 1f)
                return points[i].lerp(points[i + 1], localT)
            }
            targetDist -= len
        }
        return points.last()
    }

    fun calculateRewards(): Pair<Int, Int> {
        if (map.isEndless) {
            val waves = state.waveNumber.coerceAtLeast(1)
            val gold = (40 + waves * 28 + state.totalKills * 2).coerceAtMost(450)
            val gems = (waves * 3).coerceIn(0, 45)
            return gold to gems
        }
        val stars = state.calculatedStars
        val won = state.phase == BattlePhase.VICTORY
        val gold = if (won) {
            map.baseRewardGold + stars * 35 + ceil(state.totalKills * 1.5f).toInt()
        } else {
            (25 + state.totalKills * 2).coerceAtMost(80)
        }
        val gems = if (won) {
            map.baseRewardGems + if (stars == 3) 10 else 0
        } else {
            0
        }
        return gold to gems
    }
}
