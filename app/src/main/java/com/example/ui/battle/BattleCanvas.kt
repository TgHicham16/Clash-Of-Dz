package com.example.ui.battle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import com.example.game.model.AirdropCrate
import com.example.game.model.AirdropKind
import com.example.game.model.DefenseType
import com.example.game.model.EffectKind
import com.example.game.model.EnemyEntity
import com.example.game.model.EnemyType
import com.example.game.model.GameState
import com.example.game.model.MapConfig
import com.example.game.model.PlacedDefense
import com.example.game.model.Point2D
import com.example.game.model.ProjectileEntity
import com.example.game.model.VisualEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun BattleCanvas(
    map: MapConfig,
    gameStateProvider: () -> GameState,
    selectedCard: DefenseType,
    selectedSlotId: Int?,
    equippedSkin: String,
    pulseEmptySlots: Boolean,
    onTapPoint: (Point2D) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "battleAnim")
    val pulseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val wingPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 440, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wings"
    )
    val ambientPhaseState = infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 6000, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "ambient"
    )

    Box(
        modifier = modifier
            .fillMaxSize()
            .testTag("battlefield_canvas")
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    if (size.width > 0 && size.height > 0) {
                        val normX = (offset.x / size.width.toFloat()).coerceIn(0f, 1f)
                        val normY = (offset.y / size.height.toFloat()).coerceIn(0f, 1f)
                        onTapPoint(Point2D(normX, normY))
                    }
                }
            }
            .drawWithCache {
                val cache = CachedMapGeometry.build(map, size)
                val scratchPath = Path()

                onDrawBehind {
                    val gameState = gameStateProvider()
                    val pulse = pulseState.value
                    val wingPhase = wingPhaseState.value
                    val ambientPhase = ambientPhaseState.value

                    val w = size.width
                    val h = size.height
                    val unit = minOf(w, h)

                    // 1-3. Cached terrain, cobblestone roads, animated biome accents & 2.5D landmarks
                    drawCachedTerrainAndLandmarks(cache, ambientPhase)

                    // 4. Swirling enemy invasion portal at top of path
                    val spawnPt = cache.map.groundWaypoints.firstOrNull()
                    if (spawnPt != null) {
                        drawSpawnPortal(
                            center = Offset(spawnPt.x * w, spawnPt.y * h),
                            unit = unit,
                            pulse = pulse,
                            ambientPhase = ambientPhase
                        )
                    }

                    // 5. Recessed 2.5D Defense Build Slots
                    val canAffordSelected = gameState.energy >= selectedCard.buildCost
                    for (slot in cache.map.slots) {
                        var occupied = false
                        for (d in gameState.defenses) {
                            if (d.slotId == slot.id) {
                                occupied = true
                                break
                            }
                        }
                        if (!occupied) {
                            drawEmptySlot(
                                center = Offset(slot.position.x * w, slot.position.y * h),
                                radius = unit * 0.052f,
                                highlight = canAffordSelected,
                                pulse = if (pulseEmptySlots || canAffordSelected) pulse else 0f
                            )
                        }
                    }

                    // 6. Selected defense tactical range indicator
                    val selectedDefense = if (selectedSlotId != null) {
                        gameState.defenses.firstOrNull { it.slotId == selectedSlotId }
                    } else null
                    if (selectedDefense != null) {
                        val rangeBonus = 1f + (selectedDefense.level - 1) * 0.08f
                        val rPx = selectedDefense.type.range * rangeBonus * unit
                        val c = Offset(selectedDefense.position.x * w, selectedDefense.position.y * h)
                        drawCircle(
                            color = Color(0xFF1BA3C6).copy(alpha = 0.14f),
                            radius = rPx,
                            center = c
                        )
                        drawCircle(
                            color = Color(0xFF56DCF0).copy(alpha = 0.78f),
                            radius = rPx,
                            center = c,
                            style = Stroke(width = unit * 0.006f, pathEffect = cache.rangeDashEffect)
                        )
                    }

                    // 7. Placed 2.5D Evolving Defenses (Lv 1 -> 3)
                    for (def in gameState.defenses) {
                        drawPlacedDefense(
                            defense = def,
                            isSelected = def.slotId == selectedSlotId,
                            w = w,
                            h = h,
                            unit = unit,
                            ambientPhase = ambientPhase,
                            pulse = pulse
                        )
                    }

                    // 8. Upgraded Algerian Fortress Castle with Maqam Echahid finial & waving pennant
                    drawCastle(
                        center = Offset(cache.map.castlePosition.x * w, cache.map.castlePosition.y * h),
                        unit = unit,
                        hpRatio = gameState.castleHp.toFloat() / gameState.maxCastleHp.coerceAtLeast(1),
                        skin = equippedSkin,
                        ambientPhase = ambientPhase,
                        pulse = pulse,
                        scratchPath = scratchPath
                    )

                    // 9. Ground enemies first, then Flying enemies above (zero intermediate list allocations)
                    for (enemy in gameState.enemies) {
                        if (!enemy.flying) {
                            drawEnemy(enemy, w, h, unit, wingPhase, pulse, scratchPath)
                        }
                    }
                    for (enemy in gameState.enemies) {
                        if (enemy.flying) {
                            drawEnemy(enemy, w, h, unit, wingPhase, pulse, scratchPath)
                        }
                    }

                    // 10. High-contrast Projectiles with motion trails
                    for (proj in gameState.projectiles) {
                        drawProjectile(proj, w, h, unit)
                    }

                    // 11. Multi-layer Combat VFX
                    for (eff in gameState.effects) {
                        drawEffect(eff, w, h, unit, scratchPath)
                    }

                    // 12. Swaying Tactical Airdrop Crates
                    for (crate in gameState.airdrops) {
                        drawAirdrop(crate, w, h, unit, pulse, ambientPhase)
                    }

                    // 13. Global Freeze Frost Vignette
                    if (gameState.globalFreezeSec > 0f) {
                        val alpha = (gameState.globalFreezeSec / 5f).coerceIn(0.16f, 0.34f)
                        drawRect(
                            brush = Brush.radialGradient(
                                colors = listOf(Color.Transparent, Color(0xFF5AD8FA).copy(alpha = alpha)),
                                center = Offset(w * 0.5f, h * 0.5f),
                                radius = maxOf(w, h) * 0.72f
                            ),
                            size = size
                        )
                    }
                }
            }
    )
}

private fun DrawScope.drawSpawnPortal(
    center: Offset,
    unit: Float,
    pulse: Float,
    ambientPhase: Float
) {
    val r = unit * 0.048f
    drawCircle(color = Color(0xFF2B0E12).copy(alpha = 0.85f), radius = r * 1.15f, center = center)
    drawCircle(color = Color(0xFF6B141E), radius = r * 0.82f, center = center)
    val startAngle = ambientPhase * 360f
    drawArc(
        color = Color(0xFFFF5252),
        startAngle = startAngle,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.92f, center.y - r * 0.92f),
        size = Size(r * 1.84f, r * 1.84f),
        style = Stroke(width = unit * 0.008f, cap = StrokeCap.Round)
    )
    drawArc(
        color = Color(0xFFFFB74D),
        startAngle = startAngle + 180f,
        sweepAngle = 110f,
        useCenter = false,
        topLeft = Offset(center.x - r * 0.92f, center.y - r * 0.92f),
        size = Size(r * 1.84f, r * 1.84f),
        style = Stroke(width = unit * 0.007f, cap = StrokeCap.Round)
    )
    drawCircle(
        color = Color(0xFFFF8A65).copy(alpha = 0.55f + 0.35f * pulse),
        radius = r * (0.36f + 0.12f * pulse),
        center = center
    )
}

private fun DrawScope.drawEmptySlot(
    center: Offset,
    radius: Float,
    highlight: Boolean,
    pulse: Float
) {
    val pulseRadius = radius * (1f + 0.09f * pulse)
    // Soft shadow under stone pad
    drawOval(
        color = Color.Black.copy(alpha = 0.24f),
        topLeft = Offset(center.x - radius * 1.05f, center.y + radius * 0.28f),
        size = Size(radius * 2.1f, radius * 0.85f)
    )
    if (highlight) {
        drawCircle(
            color = Color(0xFFFFD86B).copy(alpha = 0.24f + 0.22f * pulse),
            radius = pulseRadius * 1.24f,
            center = center
        )
    }
    // Recessed stone base
    drawCircle(color = Color(0xFF0E2A40).copy(alpha = 0.88f), radius = radius, center = center)
    drawCircle(color = Color(0xFF1A4362).copy(alpha = 0.85f), radius = radius * 0.78f, center = center)
    drawCircle(
        color = if (highlight) Color(0xFFFFD86B) else Color(0xFF7D9CB5),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.16f)
    )
    val crossLen = radius * 0.40f
    val crossColor = if (highlight) Color(0xFFFFF4C2) else Color(0xFFBBD0E0)
    drawLine(
        color = crossColor,
        start = Offset(center.x - crossLen, center.y),
        end = Offset(center.x + crossLen, center.y),
        strokeWidth = radius * 0.17f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = crossColor,
        start = Offset(center.x, center.y - crossLen),
        end = Offset(center.x, center.y + crossLen),
        strokeWidth = radius * 0.17f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPlacedDefense(
    defense: PlacedDefense,
    isSelected: Boolean,
    w: Float,
    h: Float,
    unit: Float,
    ambientPhase: Float,
    pulse: Float
) {
    val center = Offset(defense.position.x * w, defense.position.y * h)
    val r = unit * (0.056f + (defense.level - 1) * 0.0035f)
    val outline = Color(0xFF0E1E2E)

    val (baseDark, baseLight, accentColor) = when (defense.type) {
        DefenseType.ARCHER -> Triple(Color(0xFF0D4E7C), Color(0xFF1E88CC), Color(0xFFFFD15C))
        DefenseType.CANNON -> Triple(Color(0xFF2B3947), Color(0xFF53697D), Color(0xFFF2A91D))
        DefenseType.FROST -> Triple(Color(0xFF0E6C8C), Color(0xFF33C3EA), Color(0xFFE0FCFF))
        DefenseType.LIGHTNING -> Triple(Color(0xFF342294), Color(0xFF6B52EC), Color(0xFFFFE57F))
    }

    // 2.5D Ground cast shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.30f),
        topLeft = Offset(center.x - r * 1.12f, center.y + r * 0.36f),
        size = Size(r * 2.24f, r * 0.96f)
    )

    if (isSelected) {
        drawCircle(
            color = Color(0xFFFFD86B).copy(alpha = 0.25f + 0.15f * pulse),
            radius = r * 1.38f,
            center = center
        )
        drawCircle(
            color = Color(0xFFFFD86B),
            radius = r * 1.24f,
            center = center,
            style = Stroke(width = r * 0.16f)
        )
    }

    // Stacked 2.5D stone/metal tower pedestal
    drawCircle(color = baseDark, radius = r, center = Offset(center.x, center.y + r * 0.12f))
    drawCircle(color = baseLight, radius = r * 0.96f, center = center)
    // Specular upper bevel
    drawCircle(color = Color.White.copy(alpha = 0.16f), radius = r * 0.72f, center = Offset(center.x - r * 0.12f, center.y - r * 0.14f))
    // Outer ring (upgrades to burnished gold trim at Lv 2 & Lv 3!)
    drawCircle(
        color = if (defense.level >= 2) Color(0xFFFFCF54) else outline,
        radius = r,
        center = center,
        style = Stroke(width = if (defense.level >= 3) 4.8f else 3.6f)
    )
    if (defense.level >= 2) {
        drawCircle(color = outline, radius = r * 1.04f, center = center, style = Stroke(width = 2.2f))
    }

    // Aim direction & smooth recoil kickback when firing
    val targetAngle = defense.lastTargetPos?.let { t ->
        atan2((t.y * h - center.y).toDouble(), (t.x * w - center.x).toDouble()).toFloat()
    } ?: (-PI / 2.0).toFloat()
    val cosA = cos(targetAngle)
    val sinA = sin(targetAngle)
    val perpX = -sinA
    val perpY = cosA
    val recoil = if (defense.muzzleFlashSec > 0f) (defense.muzzleFlashSec / 0.14f).coerceIn(0f, 1f) * r * 0.24f else 0f
    val recoilCenter = Offset(center.x - cosA * recoil, center.y - sinA * recoil)

    when (defense.type) {
        DefenseType.ARCHER -> {
            // Bow limbs + taut string + golden crossbow rail
            val bowHub = Offset(recoilCenter.x + cosA * r * 0.42f, recoilCenter.y + sinA * r * 0.42f)
            val bowSpan = r * (0.58f + (defense.level - 1) * 0.08f)
            val leftLimb = Offset(bowHub.x + perpX * bowSpan - cosA * r * 0.18f, bowHub.y + perpY * bowSpan - sinA * r * 0.18f)
            val rightLimb = Offset(bowHub.x - perpX * bowSpan - cosA * r * 0.18f, bowHub.y - perpY * bowSpan - sinA * r * 0.18f)
            drawLine(color = Color(0xFFFFF3C4), start = leftLimb, end = rightLimb, strokeWidth = 2.4f)
            drawLine(color = Color(0xFF7B4817), start = bowHub, end = leftLimb, strokeWidth = r * 0.22f, cap = StrokeCap.Round)
            drawLine(color = Color(0xFF7B4817), start = bowHub, end = rightLimb, strokeWidth = r * 0.22f, cap = StrokeCap.Round)
            val tip = Offset(recoilCenter.x + cosA * r * 1.02f, recoilCenter.y + sinA * r * 1.02f)
            drawLine(color = accentColor, start = recoilCenter, end = tip, strokeWidth = r * 0.24f, cap = StrokeCap.Round)
            if (defense.level >= 3) {
                // Lv 3 golden trim crown
                drawCircle(color = Color(0xFFFFE082), radius = r * 0.36f, center = recoilCenter)
            } else {
                drawCircle(color = Color.White, radius = r * 0.30f, center = recoilCenter)
            }
            drawCircle(color = outline, radius = r * 0.32f, center = recoilCenter, style = Stroke(2.2f))
        }
        DefenseType.CANNON -> {
            if (defense.level >= 3) {
                // Lv 3 twin-barrel heavy siege cannon!
                val sep = r * 0.24f
                for (side in listOf(-1f, 1f)) {
                    val bStart = Offset(recoilCenter.x + perpX * sep * side, recoilCenter.y + perpY * sep * side)
                    val bTip = Offset(bStart.x + cosA * r * 1.08f, bStart.y + sinA * r * 1.08f)
                    drawLine(color = Color(0xFF18222D), start = bStart, end = bTip, strokeWidth = r * 0.34f, cap = StrokeCap.Round)
                    drawLine(color = Color(0xFF53697D), start = bStart, end = Offset(bStart.x + cosA * r * 0.85f, bStart.y + sinA * r * 0.85f), strokeWidth = r * 0.14f, cap = StrokeCap.Round)
                }
            } else {
                val tip = Offset(recoilCenter.x + cosA * r * 1.10f, recoilCenter.y + sinA * r * 1.10f)
                drawLine(color = Color(0xFF18222D), start = recoilCenter, end = tip, strokeWidth = r * 0.56f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF6B8196), start = recoilCenter, end = Offset(recoilCenter.x + cosA * r * 0.88f, recoilCenter.y + sinA * r * 0.88f), strokeWidth = r * 0.20f, cap = StrokeCap.Round)
            }
            // Brass turret cap
            drawCircle(color = accentColor, radius = r * 0.44f, center = recoilCenter)
            drawCircle(color = Color(0xFFFFF1B8), radius = r * 0.18f, center = Offset(recoilCenter.x - r * 0.10f, recoilCenter.y - r * 0.10f))
            drawCircle(color = outline, radius = r * 0.44f, center = recoilCenter, style = Stroke(2.4f))
        }
        DefenseType.FROST -> {
            // Rotating glacial crystal star + orbiting ice shards at Lv 2/3
            val rot = ambientPhase * (2f * PI).toFloat() * 0.45f
            for (k in 0 until 6) {
                val a = rot + k * (PI / 3.0).toFloat()
                val len = r * (0.76f + (defense.level - 1) * 0.08f)
                drawLine(
                    color = accentColor,
                    start = center,
                    end = Offset(center.x + cos(a) * len, center.y + sin(a) * len),
                    strokeWidth = r * 0.16f,
                    cap = StrokeCap.Round
                )
            }
            if (defense.level >= 2) {
                val shardCount = if (defense.level >= 3) 3 else 2
                for (sIdx in 0 until shardCount) {
                    val oa = -rot * 1.8f + sIdx * (2f * PI / shardCount).toFloat()
                    drawCircle(
                        color = Color(0xFF9DF6FF),
                        radius = r * 0.16f,
                        center = Offset(center.x + cos(oa) * r * 0.88f, center.y + sin(oa) * r * 0.88f)
                    )
                }
            }
            drawCircle(color = Color(0xFF74ECFF), radius = r * 0.36f, center = center)
            drawCircle(color = Color.White, radius = r * 0.22f, center = center)
        }
        DefenseType.LIGHTNING -> {
            // Stepped copper Tesla coil + pulsing electric plasma orb + orbiting sparks
            drawCircle(color = Color(0xFFE09F3E), radius = r * 0.66f, center = center, style = Stroke(r * 0.14f))
            drawCircle(color = accentColor, radius = r * 0.46f, center = center, style = Stroke(r * 0.10f))
            drawCircle(
                color = Color(0xFF8C6DFF).copy(alpha = 0.55f + 0.35f * pulse),
                radius = r * (0.42f + 0.08f * pulse),
                center = center
            )
            drawCircle(color = Color(0xFFFFF8C2), radius = r * 0.28f, center = center)
            val sparkCount = defense.level + 1
            val orbitRot = ambientPhase * (2f * PI).toFloat() * 1.5f
            for (sIdx in 0 until sparkCount) {
                val oa = orbitRot + sIdx * (2f * PI / sparkCount).toFloat()
                drawCircle(
                    color = Color(0xFFFFF59D),
                    radius = r * 0.12f,
                    center = Offset(center.x + cos(oa) * r * 0.78f, center.y + sin(oa) * r * 0.78f)
                )
            }
        }
    }

    // Muzzle flash burst
    if (defense.muzzleFlashSec > 0f) {
        val flashPos = Offset(center.x + cosA * r * 1.14f, center.y + sinA * r * 1.14f)
        drawCircle(color = Color(0xFFFFB74D).copy(alpha = 0.55f), radius = r * 0.52f, center = flashPos)
        drawCircle(color = Color(0xFFFFFDE7).copy(alpha = 0.92f), radius = r * 0.28f, center = flashPos)
    }

    // Level indicator gold stars (Lv 1 -> 3)
    val starSpacing = r * 0.48f
    val startX = center.x - (defense.level - 1) * starSpacing * 0.5f
    for (lvl in 0 until defense.level) {
        val dotCenter = Offset(startX + lvl * starSpacing, center.y - r * 0.95f)
        drawCircle(color = Color(0xFF141D28), radius = r * 0.22f, center = dotCenter)
        drawCircle(color = Color(0xFFFFD54F), radius = r * 0.15f, center = dotCenter)
        drawCircle(color = Color(0xFFFFF9C4), radius = r * 0.06f, center = Offset(dotCenter.x - r * 0.04f, dotCenter.y - r * 0.04f))
    }
}

private fun DrawScope.drawCastle(
    center: Offset,
    unit: Float,
    hpRatio: Float,
    skin: String,
    ambientPhase: Float,
    pulse: Float,
    scratchPath: Path
) {
    val cw = unit * 0.30f
    val ch = unit * 0.16f
    val outline = Color(0xFF1B1917)

    val (wallColor, wallShadow, domeColor, gateColor) = when (skin) {
        "royal_gold" -> QuadColor(Color(0xFFF6CB4E), Color(0xFFC9931B), Color(0xFF1A8EC2), Color(0xFF5D3500))
        "emerald_crescent" -> QuadColor(Color(0xFFECF7F1), Color(0xFFBBD6C7), Color(0xFF138B59), Color(0xFF0B4E33))
        "sahara_sunset" -> QuadColor(Color(0xFFECAA6A), Color(0xFFB86E34), Color(0xFFD64B2F), Color(0xFF5F2510))
        else -> QuadColor(Color(0xFFF8D99B), Color(0xFFD2A663), Color(0xFF1697BD), Color(0xFF6B3E1C))
    }

    // Soft ambient shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.32f),
        topLeft = Offset(center.x - cw * 0.64f, center.y + ch * 0.10f),
        size = Size(cw * 1.28f, ch * 0.58f)
    )

    // Left & Right crenellated watchtowers
    for (xMul in listOf(-0.56f, 0.32f)) {
        val tx = center.x + cw * xMul
        val ty = center.y - ch * 0.62f
        val tw = cw * 0.24f
        val th = ch * 0.96f
        drawRoundRect(color = wallShadow, topLeft = Offset(tx, ty + th * 0.12f), size = Size(tw, th * 0.88f), cornerRadius = CornerRadius(10f, 10f))
        drawRoundRect(color = wallColor, topLeft = Offset(tx, ty), size = Size(tw, th * 0.85f), cornerRadius = CornerRadius(10f, 10f))
        drawRoundRect(color = outline, topLeft = Offset(tx, ty), size = Size(tw, th), cornerRadius = CornerRadius(10f, 10f), style = Stroke(3.2f))
        // Arched tower window
        drawRoundRect(
            color = Color(0xFF1B3045),
            topLeft = Offset(tx + tw * 0.34f, ty + th * 0.26f),
            size = Size(tw * 0.32f, th * 0.28f),
            cornerRadius = CornerRadius(tw * 0.16f, tw * 0.16f)
        )
        // Battlement merlons
        for (m in 0..2) {
            drawRoundRect(
                color = wallColor,
                topLeft = Offset(tx + m * tw * 0.36f, ty - ch * 0.12f),
                size = Size(tw * 0.26f, ch * 0.16f),
                cornerRadius = CornerRadius(3f, 3f)
            )
        }
    }

    // Central Citadel Keep
    drawRoundRect(
        color = wallShadow,
        topLeft = Offset(center.x - cw * 0.36f, center.y - ch * 0.38f),
        size = Size(cw * 0.72f, ch * 0.80f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(center.x - cw * 0.36f, center.y - ch * 0.46f),
        size = Size(cw * 0.72f, ch * 0.74f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(center.x - cw * 0.36f, center.y - ch * 0.46f),
        size = Size(cw * 0.72f, ch * 0.88f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(3.2f)
    )

    // Jewel-toned central dome with specular sheen
    val domeCenter = Offset(center.x, center.y - ch * 0.50f)
    drawCircle(color = domeColor, radius = cw * 0.18f, center = domeCenter)
    drawCircle(color = Color.White.copy(alpha = 0.24f), radius = cw * 0.08f, center = Offset(domeCenter.x - cw * 0.05f, domeCenter.y - cw * 0.05f))
    drawCircle(color = outline, radius = cw * 0.18f, center = domeCenter, style = Stroke(2.8f))

    // Iconic Golden Maqam Echahid 3-palm finial crowning the castle dome!
    val finialBaseY = domeCenter.y - cw * 0.16f
    val finialTopY = finialBaseY - ch * 0.42f
    drawLine(color = Color(0xFFFFD86B), start = Offset(center.x - cw * 0.055f, finialBaseY), end = Offset(center.x - cw * 0.01f, finialTopY), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFFFFD86B), start = Offset(center.x + cw * 0.055f, finialBaseY), end = Offset(center.x + cw * 0.01f, finialTopY), strokeWidth = 3.5f, cap = StrokeCap.Round)
    drawLine(color = Color(0xFFFFF5C0), start = Offset(center.x, finialBaseY), end = Offset(center.x, finialTopY - ch * 0.04f), strokeWidth = 3f, cap = StrokeCap.Round)

    // Gently waving Algerian Emerald-White-Crimson Pennant on right turret
    val poleX = center.x + cw * 0.44f
    val poleTopY = center.y - ch * 1.05f
    drawLine(color = Color(0xFFFFD86B), start = Offset(poleX, center.y - ch * 0.62f), end = Offset(poleX, poleTopY), strokeWidth = 3f, cap = StrokeCap.Round)
    val wave = sin((ambientPhase * 4f * PI).toDouble()).toFloat() * ch * 0.08f
    scratchPath.reset()
    scratchPath.moveTo(poleX, poleTopY)
    scratchPath.lineTo(poleX + cw * 0.18f, poleTopY + ch * 0.10f + wave)
    scratchPath.lineTo(poleX, poleTopY + ch * 0.24f)
    scratchPath.close()
    drawPath(scratchPath, color = Color(0xFF149E5A))
    drawCircle(color = Color(0xFFE53935), radius = cw * 0.024f, center = Offset(poleX + cw * 0.06f, poleTopY + ch * 0.12f + wave * 0.4f))

    // Studded Arched Fortress Gate + Warm Entrance Torch Braziers
    drawRoundRect(
        color = gateColor,
        topLeft = Offset(center.x - cw * 0.13f, center.y - ch * 0.10f),
        size = Size(cw * 0.26f, ch * 0.50f),
        cornerRadius = CornerRadius(cw * 0.13f, cw * 0.13f)
    )
    drawRoundRect(
        color = Color(0xFFFFD54F),
        topLeft = Offset(center.x - cw * 0.13f, center.y - ch * 0.10f),
        size = Size(cw * 0.26f, ch * 0.50f),
        cornerRadius = CornerRadius(cw * 0.13f, cw * 0.13f),
        style = Stroke(2.2f)
    )
    // Flickering golden entrance braziers
    val flameR = cw * (0.032f + 0.008f * pulse)
    drawCircle(color = Color(0xFFFF9800).copy(alpha = 0.85f), radius = flameR, center = Offset(center.x - cw * 0.20f, center.y + ch * 0.16f))
    drawCircle(color = Color(0xFFFF9800).copy(alpha = 0.85f), radius = flameR, center = Offset(center.x + cw * 0.20f, center.y + ch * 0.16f))

    // Crisp Castle HP Bar underneath
    val barW = cw * 0.98f
    val barH = unit * 0.020f
    val barTop = center.y + ch * 0.48f
    drawRoundRect(
        color = Color(0xFF131E29),
        topLeft = Offset(center.x - barW * 0.5f, barTop),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barH, barH)
    )
    val hpColor = when {
        hpRatio > 0.55f -> Color(0xFF28C76F)
        hpRatio > 0.28f -> Color(0xFFFFB72B)
        else -> Color(0xFFE04538)
    }
    val fillW = ((barW - 4f) * hpRatio.coerceIn(0f, 1f)).coerceAtLeast(0f)
    if (fillW > 0f) {
        drawRoundRect(
            color = hpColor,
            topLeft = Offset(center.x - barW * 0.5f + 2f, barTop + 2f),
            size = Size(fillW, barH - 4f),
            cornerRadius = CornerRadius(barH, barH)
        )
    }
}

private data class QuadColor(val a: Color, val b: Color, val c: Color, val d: Color)

private fun DrawScope.drawEnemy(
    enemy: EnemyEntity,
    w: Float,
    h: Float,
    unit: Float,
    wingPhase: Float,
    pulse: Float,
    scratchPath: Path
) {
    val groundCenter = Offset(enemy.position.x * w, enemy.position.y * h)
    val r = enemy.type.radius * unit
    val outline = Color(0xFF230F0D)

    // Boss pulsing warlord ground aura
    if (enemy.type.isBossUnit) {
        drawOval(
            color = Color(0xFFE53935).copy(alpha = 0.24f + 0.18f * pulse),
            topLeft = Offset(groundCenter.x - r * 1.45f, groundCenter.y + r * 0.08f),
            size = Size(r * 2.9f, r * 1.15f)
        )
    }

    // Crisp ground shadow (larger vertical offset for flying units for immediate air readability)
    if (enemy.flying) {
        drawOval(
            color = Color.Black.copy(alpha = 0.34f),
            topLeft = Offset(groundCenter.x - r * 0.95f, groundCenter.y + r * 0.58f),
            size = Size(r * 1.9f, r * 0.72f)
        )
    } else {
        drawOval(
            color = Color.Black.copy(alpha = 0.24f),
            topLeft = Offset(groundCenter.x - r * 0.88f, groundCenter.y + r * 0.36f),
            size = Size(r * 1.76f, r * 0.66f)
        )
    }

    // Smooth rhythmic walk-bob for ground troops, soaring hover for flyers
    val bobOffset = if (enemy.flying) {
        -r * 0.88f + sin(wingPhase) * r * 0.16f
    } else {
        -abs(sin(enemy.pathProgress * 46f)) * r * 0.22f
    }
    val bodyCenter = Offset(groundCenter.x, groundCenter.y + bobOffset)

    val baseFill = when {
        enemy.hitFlashSec > 0f -> Color.White
        enemy.slowTimerSec > 0f -> Color(0xFF56DCF0)
        enemy.type == EnemyType.INFANTRY -> Color(0xFFE84638)
        enemy.type == EnemyType.ARMORED -> Color(0xFF9F3120)
        enemy.type == EnemyType.FLYING -> Color(0xFFF57C20)
        else -> Color(0xFF9E1627) // BOSS
    }

    if (enemy.flying) {
        // Articulated dual flapping wings with darker feather tips
        val wingSpread = r * (1.35f + 0.24f * sin(wingPhase))
        val wingLift = -r * 0.24f + cos(wingPhase) * r * 0.28f
        drawOval(
            color = Color(0xFFFFB74D),
            topLeft = Offset(bodyCenter.x - wingSpread, bodyCenter.y + wingLift - r * 0.36f),
            size = Size(wingSpread * 2f, r * 0.72f)
        )
        drawOval(
            color = Color(0xFFE65100).copy(alpha = 0.45f),
            topLeft = Offset(bodyCenter.x - wingSpread * 0.85f, bodyCenter.y + wingLift - r * 0.18f),
            size = Size(wingSpread * 1.7f, r * 0.36f)
        )
        drawOval(
            color = outline,
            topLeft = Offset(bodyCenter.x - wingSpread, bodyCenter.y + wingLift - r * 0.36f),
            size = Size(wingSpread * 2f, r * 0.72f),
            style = Stroke(2.4f)
        )
    }

    // Body sphere + 2.5D top highlight
    drawCircle(color = baseFill, radius = r, center = bodyCenter)
    drawCircle(
        color = Color.White.copy(alpha = 0.20f),
        radius = r * 0.52f,
        center = Offset(bodyCenter.x - r * 0.22f, bodyCenter.y - r * 0.25f)
    )
    drawCircle(
        color = outline,
        radius = r,
        center = bodyCenter,
        style = Stroke(width = if (enemy.type.isBossUnit) 4.4f else 2.8f)
    )

    // Archetype silhouettes & gear
    when (enemy.type) {
        EnemyType.INFANTRY -> {
            // Round buckler shield + fierce eyes
            drawCircle(color = Color(0xFFD9A043), radius = r * 0.42f, center = Offset(bodyCenter.x + r * 0.62f, bodyCenter.y + r * 0.14f))
            drawCircle(color = outline, radius = r * 0.42f, center = Offset(bodyCenter.x + r * 0.62f, bodyCenter.y + r * 0.14f), style = Stroke(2f))
            drawEnemyEyes(bodyCenter, r, outline)
        }
        EnemyType.ARMORED -> {
            // Heavy riveted bronze armor rim + steel T-visor helm
            drawCircle(color = Color(0xFFE0B45A), radius = r * 0.68f, center = bodyCenter, style = Stroke(width = r * 0.24f))
            drawLine(color = Color(0xFF1F2730), start = Offset(bodyCenter.x - r * 0.38f, bodyCenter.y - r * 0.08f), end = Offset(bodyCenter.x + r * 0.38f, bodyCenter.y - r * 0.08f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
            drawLine(color = Color(0xFF1F2730), start = Offset(bodyCenter.x, bodyCenter.y - r * 0.08f), end = Offset(bodyCenter.x, bodyCenter.y + r * 0.38f), strokeWidth = r * 0.18f, cap = StrokeCap.Round)
        }
        EnemyType.BOSS -> {
            // Glowing crimson eyes + 3-peak jeweled golden Warlord crown (reusing scratchPath!)
            drawCircle(color = Color(0xFFFFF176), radius = r * 0.16f, center = Offset(bodyCenter.x - r * 0.28f, bodyCenter.y - r * 0.05f))
            drawCircle(color = Color(0xFFFFF176), radius = r * 0.16f, center = Offset(bodyCenter.x + r * 0.28f, bodyCenter.y - r * 0.05f))
            scratchPath.reset()
            scratchPath.moveTo(bodyCenter.x - r * 0.64f, bodyCenter.y - r * 0.62f)
            scratchPath.lineTo(bodyCenter.x - r * 0.34f, bodyCenter.y - r * 1.18f)
            scratchPath.lineTo(bodyCenter.x, bodyCenter.y - r * 0.80f)
            scratchPath.lineTo(bodyCenter.x + r * 0.34f, bodyCenter.y - r * 1.18f)
            scratchPath.lineTo(bodyCenter.x + r * 0.64f, bodyCenter.y - r * 0.62f)
            scratchPath.close()
            drawPath(scratchPath, color = Color(0xFFFFD54F))
            drawPath(scratchPath, color = outline, style = Stroke(2.6f, join = StrokeJoin.Round))
            drawCircle(color = Color(0xFFE53935), radius = r * 0.10f, center = Offset(bodyCenter.x, bodyCenter.y - r * 0.78f))
        }
        EnemyType.FLYING -> {
            drawEnemyEyes(bodyCenter, r, outline)
        }
    }

    // Frost crystal glaze when slowed
    if (enemy.slowTimerSec > 0f) {
        drawCircle(
            color = Color(0xFFCCF9FF).copy(alpha = 0.75f),
            radius = r * 1.08f,
            center = bodyCenter,
            style = Stroke(width = 2.6f)
        )
    }

    // Health bar above damaged enemy or Boss
    if (enemy.hp < enemy.maxHp || enemy.type.isBossUnit) {
        val ratio = (enemy.hp / enemy.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val bw = r * 2.25f
        val bh = (unit * 0.012f).coerceAtLeast(5f)
        val topY = bodyCenter.y - r * (if (enemy.type.isBossUnit) 1.50f else 1.35f)
        drawRoundRect(
            color = Color(0xFF1A1716),
            topLeft = Offset(bodyCenter.x - bw * 0.5f, topY),
            size = Size(bw, bh),
            cornerRadius = CornerRadius(bh, bh)
        )
        drawRoundRect(
            color = if (enemy.type.isBossUnit) Color(0xFFFFCA28) else Color(0xFFFF5252),
            topLeft = Offset(bodyCenter.x - bw * 0.5f + 1.5f, topY + 1.5f),
            size = Size((bw - 3f) * ratio, (bh - 3f).coerceAtLeast(1f)),
            cornerRadius = CornerRadius(bh, bh)
        )
    }
}

private fun DrawScope.drawEnemyEyes(center: Offset, r: Float, outline: Color) {
    drawCircle(color = Color.White, radius = r * 0.20f, center = Offset(center.x - r * 0.28f, center.y - r * 0.10f))
    drawCircle(color = Color.White, radius = r * 0.20f, center = Offset(center.x + r * 0.28f, center.y - r * 0.10f))
    drawCircle(color = outline, radius = r * 0.10f, center = Offset(center.x - r * 0.26f, center.y - r * 0.08f))
    drawCircle(color = outline, radius = r * 0.10f, center = Offset(center.x + r * 0.26f, center.y - r * 0.08f))
}

private fun DrawScope.drawProjectile(proj: ProjectileEntity, w: Float, h: Float, unit: Float) {
    val pos = Offset(proj.position.x * w, proj.position.y * h)
    val ang = atan2((proj.targetPos.y - proj.from.y).toDouble(), (proj.targetPos.x - proj.from.x).toDouble()).toFloat()
    val dx = cos(ang)
    val dy = sin(ang)

    when (proj.type) {
        DefenseType.ARCHER -> {
            // Glowing golden motion streak + fletched arrow
            val glowTail = Offset(pos.x - dx * unit * 0.044f, pos.y - dy * unit * 0.044f)
            val tail = Offset(pos.x - dx * unit * 0.028f, pos.y - dy * unit * 0.028f)
            drawLine(color = Color(0xFFFFD54F).copy(alpha = 0.38f), start = glowTail, end = pos, strokeWidth = 9f, cap = StrokeCap.Round)
            drawLine(color = Color(0xFFFFE57F), start = tail, end = pos, strokeWidth = 4.8f, cap = StrokeCap.Round)
            drawCircle(color = Color.White, radius = 4.2f, center = pos)
        }
        DefenseType.CANNON -> {
            // Fiery trail + iron cannonball with hot ember core
            val smoke = Offset(pos.x - dx * unit * 0.026f, pos.y - dy * unit * 0.026f)
            drawCircle(color = Color(0xFFFF9800).copy(alpha = 0.45f), radius = unit * 0.015f, center = smoke)
            drawCircle(color = Color(0xFF1C232B), radius = unit * 0.018f, center = pos)
            drawCircle(color = Color(0xFFFFAB40), radius = unit * 0.009f, center = Offset(pos.x - 2f, pos.y - 2f))
        }
        DefenseType.FROST -> {
            val trail = Offset(pos.x - dx * unit * 0.032f, pos.y - dy * unit * 0.032f)
            drawLine(color = Color(0xFF4DD0E1).copy(alpha = 0.45f), start = trail, end = pos, strokeWidth = 10f, cap = StrokeCap.Round)
            drawCircle(color = Color(0xFF26C6DA), radius = unit * 0.016f, center = pos)
            drawCircle(color = Color.White, radius = unit * 0.008f, center = pos)
        }
        DefenseType.LIGHTNING -> Unit
    }
}

private fun DrawScope.drawEffect(
    eff: VisualEffect,
    w: Float,
    h: Float,
    unit: Float,
    scratchPath: Path
) {
    val progress = 1f - (eff.ttlSec / eff.maxTtlSec.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val c = Offset(eff.position.x * w, eff.position.y * h)
    val r = eff.radius * unit * (0.42f + 0.80f * progress)

    when (eff.kind) {
        EffectKind.CANNON_EXPLOSION -> {
            drawCircle(color = Color(0xFFFF7043).copy(alpha = alpha * 0.35f), radius = r * 1.18f, center = c, style = Stroke(width = 7f * alpha))
            drawCircle(color = Color(0xFFFF9800).copy(alpha = alpha * 0.50f), radius = r, center = c)
            drawCircle(color = Color(0xFFFFF176).copy(alpha = alpha * 0.82f), radius = r * 0.52f, center = c)
        }
        EffectKind.FROST_RING -> {
            drawCircle(color = Color(0xFF4DD0E1).copy(alpha = alpha * 0.78f), radius = r, center = c, style = Stroke(width = 7f * alpha))
            drawCircle(color = Color.White.copy(alpha = alpha * 0.65f), radius = r * 0.68f, center = c, style = Stroke(width = 3.5f * alpha))
        }
        EffectKind.LIGHTNING_STRIKE -> {
            val end = eff.endPosition?.let { Offset(it.x * w, it.y * h) } ?: c
            val dx = end.x - c.x
            val dy = end.y - c.y
            val p1 = Offset(c.x + dx * 0.33f + 13f, c.y + dy * 0.33f - 11f)
            val p2 = Offset(c.x + dx * 0.67f - 12f, c.y + dy * 0.67f + 9f)
            scratchPath.reset()
            scratchPath.moveTo(c.x, c.y)
            scratchPath.lineTo(p1.x, p1.y)
            scratchPath.lineTo(p2.x, p2.y)
            scratchPath.lineTo(end.x, end.y)
            drawPath(scratchPath, color = Color(0xFF7C4DFF).copy(alpha = alpha * 0.85f), style = Stroke(12f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(scratchPath, color = Color(0xFF40C4FF).copy(alpha = alpha), style = Stroke(6.5f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawPath(scratchPath, color = Color(0xFFFFFFF0).copy(alpha = alpha), style = Stroke(2.8f, cap = StrokeCap.Round, join = StrokeJoin.Round))
            drawCircle(color = Color(0xFFFFF59D).copy(alpha = alpha * 0.9f), radius = unit * 0.020f * alpha, center = end)
        }
        EffectKind.METEOR_IMPACT -> {
            drawCircle(color = Color(0xFFD50000).copy(alpha = alpha * 0.42f), radius = r * 1.28f, center = c, style = Stroke(width = 9f * alpha))
            drawCircle(color = Color(0xFFE53935).copy(alpha = alpha * 0.60f), radius = r * 1.08f, center = c)
            drawCircle(color = Color(0xFFFFD54F).copy(alpha = alpha * 0.90f), radius = r * 0.56f, center = c)
        }
        EffectKind.BUILD_SPARKLE -> {
            drawCircle(color = Color(0xFFFFD86B).copy(alpha = alpha), radius = r, center = c, style = Stroke(width = 5.5f))
            drawCircle(color = Color.White.copy(alpha = alpha * 0.7f), radius = r * 0.58f, center = c, style = Stroke(width = 3f))
        }
        EffectKind.CASTLE_HIT -> {
            drawCircle(color = Color(0xFFE04538).copy(alpha = alpha * 0.55f), radius = r, center = c)
        }
        EffectKind.AIRDROP_BURST -> {
            drawCircle(color = Color(0xFF28C76F).copy(alpha = alpha * 0.55f), radius = r, center = c)
            drawCircle(color = Color(0xFFFFF59D).copy(alpha = alpha * 0.7f), radius = r * 0.6f, center = c, style = Stroke(4f))
        }
    }
}

private fun DrawScope.drawAirdrop(
    crate: AirdropCrate,
    w: Float,
    h: Float,
    unit: Float,
    pulse: Float,
    ambientPhase: Float
) {
    val sway = sin((ambientPhase * 4f * PI + crate.id).toDouble()).toFloat() * unit * 0.012f
    val c = Offset(crate.position.x * w + sway, crate.position.y * h)
    val r = unit * 0.052f
    val crateColor = if (crate.rewardKind == AirdropKind.ENERGY_PACK) Color(0xFFD638B5) else Color(0xFFE04538)

    // Pulsing tap beacon
    drawCircle(
        color = Color(0xFFFFE082).copy(alpha = 0.38f + 0.36f * pulse),
        radius = r * (1.30f + 0.24f * pulse),
        center = c,
        style = Stroke(width = 4.5f)
    )
    // Parachute rigging cords
    drawLine(color = Color(0xFFE0E0E0), start = Offset(c.x - r * 0.72f, c.y - r * 0.90f), end = Offset(c.x - r * 0.40f, c.y - r * 0.52f), strokeWidth = 2f)
    drawLine(color = Color(0xFFE0E0E0), start = Offset(c.x + r * 0.72f, c.y - r * 0.90f), end = Offset(c.x + r * 0.40f, c.y - r * 0.52f), strokeWidth = 2f)
    // Ribbed parachute canopy
    drawArc(
        color = Color(0xFFFFFDF7),
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(c.x - r * 0.94f, c.y - r * 1.48f),
        size = Size(r * 1.88f, r * 1.15f)
    )
    drawArc(
        color = crateColor.copy(alpha = 0.85f),
        startAngle = 215f,
        sweepAngle = 110f,
        useCenter = true,
        topLeft = Offset(c.x - r * 0.94f, c.y - r * 1.48f),
        size = Size(r * 1.88f, r * 1.15f)
    )
    // Banded supply crate
    drawRoundRect(
        color = crateColor,
        topLeft = Offset(c.x - r * 0.64f, c.y - r * 0.56f),
        size = Size(r * 1.28f, r * 1.12f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFFFFD86B),
        topLeft = Offset(c.x - r * 0.64f, c.y - r * 0.56f),
        size = Size(r * 1.28f, r * 1.12f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(3.8f)
    )
}
