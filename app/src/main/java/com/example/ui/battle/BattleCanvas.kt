package com.example.ui.battle

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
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
import com.example.game.model.LandmarkKind
import com.example.game.model.MapLandmark
import com.example.game.model.PlacedDefense
import com.example.game.model.Point2D
import com.example.game.model.ProjectileEntity
import com.example.game.model.VisualEffect
import kotlin.math.PI
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin

private data class MapPalette(
    val groundTop: Color,
    val groundBottom: Color,
    val roadOuter: Color,
    val roadInner: Color,
    val roadDash: Color,
    val accent: Color
)

private fun paletteForMap(mapId: String): MapPalette = when (mapId) {
    "constantine" -> MapPalette(
        groundTop = Color(0xFFD6B995),
        groundBottom = Color(0xFFB5946E),
        roadOuter = Color(0xFF695645),
        roadInner = Color(0xFFD9C7B0),
        roadDash = Color(0xFF9F8770),
        accent = Color(0xFF47697E)
    )
    "timgad" -> MapPalette(
        groundTop = Color(0xFFEBD29E),
        groundBottom = Color(0xFFD4B06E),
        roadOuter = Color(0xFF8C6B3F),
        roadInner = Color(0xFFF2DFB6),
        roadDash = Color(0xFFC5A26B),
        accent = Color(0xFFBD8A3B)
    )
    "tassili" -> MapPalette(
        groundTop = Color(0xFFF2C27E),
        groundBottom = Color(0xFFDF9754),
        roadOuter = Color(0xFF9E5A27),
        roadInner = Color(0xFFF6D9A6),
        roadDash = Color(0xFFC98744),
        accent = Color(0xFF2E8B57)
    )
    "djurdjura" -> MapPalette(
        groundTop = Color(0xFFE4F0F7),
        groundBottom = Color(0xFFBDD8E8),
        roadOuter = Color(0xFF5D768A),
        roadInner = Color(0xFFD7E2EA),
        roadDash = Color(0xFF92ABBF),
        accent = Color(0xFF287354)
    )
    else -> MapPalette( // Casbah
        groundTop = Color(0xFFEFE5CE),
        groundBottom = Color(0xFFDCCBA8),
        roadOuter = Color(0xFF7B6B56),
        roadInner = Color(0xFFF7F0E0),
        roadDash = Color(0xFFCBBBA0),
        accent = Color(0xFF1576A8)
    )
}

@Composable
fun BattleCanvas(
    gameState: GameState,
    selectedCard: DefenseType,
    selectedSlotId: Int?,
    equippedSkin: String,
    pulseEmptySlots: Boolean,
    onTapPoint: (Point2D) -> Unit,
    modifier: Modifier = Modifier
) {
    val infiniteTransition = rememberInfiniteTransition(label = "battleAnim")
    val pulse by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 1200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse"
    )
    val wingPhase by infiniteTransition.animateFloat(
        initialValue = 0f,
        targetValue = (2f * PI).toFloat(),
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 480, easing = LinearEasing),
            repeatMode = RepeatMode.Restart
        ),
        label = "wings"
    )

    Canvas(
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
    ) {
        val w = size.width
        val h = size.height
        val unit = minOf(w, h)
        val palette = paletteForMap(gameState.map.id)

        // 1. Cartoon ground backdrop
        drawRect(
            brush = Brush.verticalGradient(listOf(palette.groundTop, palette.groundBottom)),
            size = size
        )

        // Map-specific terrain feature (e.g. Constantine canyon gorge or Casbah sea edge)
        if (gameState.map.id == "constantine") {
            drawRect(
                brush = Brush.horizontalGradient(
                    colors = listOf(Color(0xFF4F3E32), Color(0xFF283845), Color(0xFF4F3E32)),
                    startX = w * 0.36f,
                    endX = w * 0.64f
                ),
                topLeft = Offset(w * 0.38f, 0f),
                size = Size(w * 0.24f, h * 0.78f)
            )
        } else if (gameState.map.id == "casbah") {
            drawRect(
                brush = Brush.verticalGradient(
                    listOf(Color(0xFF1995B8).copy(alpha = 0.28f), Color.Transparent)
                ),
                topLeft = Offset.Zero,
                size = Size(w, h * 0.14f)
            )
        }

        // 2. Winding ground road
        drawWindingPath(gameState.map.groundWaypoints, palette, w, h, unit)

        // Subtle air corridor hint
        drawAirRouteHint(gameState.map.airWaypoints, w, h)

        // 3. Heritage Landmarks
        for (landmark in gameState.map.landmarks) {
            drawLandmark(landmark, w, h, unit)
        }

        // 4. Spawn portal at top of path
        val spawnPt = gameState.map.groundWaypoints.firstOrNull()
        if (spawnPt != null) {
            val sx = spawnPt.x * w
            val sy = spawnPt.y * h
            drawCircle(
                color = Color(0xFF3E1818),
                radius = unit * 0.045f,
                center = Offset(sx, sy)
            )
            drawCircle(
                color = Color(0xFFE04538),
                radius = unit * (0.032f + 0.005f * pulse),
                center = Offset(sx, sy),
                style = Stroke(width = unit * 0.008f)
            )
        }

        // 5. Defense build slots
        val canAffordSelected = gameState.energy >= selectedCard.buildCost
        for (slot in gameState.map.slots) {
            val placed = gameState.defenses.firstOrNull { it.slotId == slot.id }
            val center = Offset(slot.position.x * w, slot.position.y * h)
            if (placed == null) {
                drawEmptySlot(
                    center = center,
                    radius = unit * 0.052f,
                    highlight = canAffordSelected,
                    pulse = if (pulseEmptySlots || canAffordSelected) pulse else 0f
                )
            }
        }

        // 6. Selected defense range indicator
        val selectedDefense = gameState.defenses.firstOrNull { it.slotId == selectedSlotId }
        if (selectedDefense != null) {
            val rangeBonus = 1f + (selectedDefense.level - 1) * 0.08f
            val rPx = selectedDefense.type.range * rangeBonus * unit
            val c = Offset(selectedDefense.position.x * w, selectedDefense.position.y * h)
            drawCircle(
                color = Color(0xFF1BA3C6).copy(alpha = 0.16f),
                radius = rPx,
                center = c
            )
            drawCircle(
                color = Color(0xFF1BA3C6).copy(alpha = 0.7f),
                radius = rPx,
                center = c,
                style = Stroke(
                    width = unit * 0.006f,
                    pathEffect = PathEffect.dashPathEffect(floatArrayOf(16f, 10f))
                )
            )
        }

        // 7. Placed defenses (Cool / Golden cartoon aesthetic)
        for (def in gameState.defenses) {
            drawPlacedDefense(
                defense = def,
                isSelected = def.slotId == selectedSlotId,
                w = w,
                h = h,
                unit = unit
            )
        }

        // 8. Algerian Castle at bottom
        drawCastle(
            center = Offset(gameState.map.castlePosition.x * w, gameState.map.castlePosition.y * h),
            unit = unit,
            hpRatio = gameState.castleHp.toFloat() / gameState.maxCastleHp.coerceAtLeast(1),
            skin = equippedSkin
        )

        // 9. Ground enemies first, then Flying enemies above with crisp ground shadows
        val groundEnemies = gameState.enemies.filterNot { it.flying }
        val flyingEnemies = gameState.enemies.filter { it.flying }
        for (enemy in groundEnemies) {
            drawEnemy(enemy, w, h, unit, wingPhase)
        }
        for (enemy in flyingEnemies) {
            drawEnemy(enemy, w, h, unit, wingPhase)
        }

        // 10. Projectiles
        for (proj in gameState.projectiles) {
            drawProjectile(proj, w, h, unit)
        }

        // 11. Visual effects (explosions, frost rings, lightning bolts, meteors)
        for (eff in gameState.effects) {
            drawEffect(eff, w, h, unit)
        }

        // 12. Tactical Airdrop Crates
        for (crate in gameState.airdrops) {
            drawAirdrop(crate, w, h, unit, pulse)
        }

        // 13. Global Freeze Frost Overlay
        if (gameState.globalFreezeSec > 0f) {
            val alpha = (gameState.globalFreezeSec / 5f).coerceIn(0.15f, 0.32f)
            drawRect(
                brush = Brush.radialGradient(
                    colors = listOf(Color.Transparent, Color(0xFF5AD8FA).copy(alpha = alpha)),
                    center = Offset(w * 0.5f, h * 0.5f),
                    radius = maxOf(w, h) * 0.7f
                ),
                size = size
            )
        }
    }
}

private fun DrawScope.drawWindingPath(
    waypoints: List<Point2D>,
    palette: MapPalette,
    w: Float,
    h: Float,
    unit: Float
) {
    if (waypoints.size < 2) return
    val path = Path().apply {
        moveTo(waypoints.first().x * w, waypoints.first().y * h)
        for (i in 1 until waypoints.size) {
            lineTo(waypoints[i].x * w, waypoints[i].y * h)
        }
    }
    // Cartoon dark outline border
    drawPath(
        path = path,
        color = palette.roadOuter,
        style = Stroke(width = unit * 0.105f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Inner cobblestone road
    drawPath(
        path = path,
        color = palette.roadInner,
        style = Stroke(width = unit * 0.082f, cap = StrokeCap.Round, join = StrokeJoin.Round)
    )
    // Center directional dashes
    drawPath(
        path = path,
        color = palette.roadDash.copy(alpha = 0.55f),
        style = Stroke(
            width = unit * 0.012f,
            cap = StrokeCap.Round,
            join = StrokeJoin.Round,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(18f, 22f))
        )
    )
}

private fun DrawScope.drawAirRouteHint(waypoints: List<Point2D>, w: Float, h: Float) {
    if (waypoints.size < 2) return
    val path = Path().apply {
        moveTo(waypoints.first().x * w, waypoints.first().y * h)
        for (i in 1 until waypoints.size) {
            lineTo(waypoints[i].x * w, waypoints[i].y * h)
        }
    }
    drawPath(
        path = path,
        color = Color(0xFF1BA3C6).copy(alpha = 0.22f),
        style = Stroke(
            width = 3f,
            pathEffect = PathEffect.dashPathEffect(floatArrayOf(10f, 16f))
        )
    )
}

private fun DrawScope.drawLandmark(landmark: MapLandmark, w: Float, h: Float, unit: Float) {
    val cx = landmark.position.x * w
    val cy = landmark.position.y * h
    val s = unit * 0.055f * landmark.scale
    val outline = Color(0xFF2A2622)

    when (landmark.kind) {
        LandmarkKind.CASBAH_HOUSE -> {
            drawRoundRect(
                color = Color(0xFFFFFBF2),
                topLeft = Offset(cx - s, cy - s * 0.85f),
                size = Size(s * 2f, s * 1.7f),
                cornerRadius = CornerRadius(s * 0.25f, s * 0.25f)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(cx - s, cy - s * 0.85f),
                size = Size(s * 2f, s * 1.7f),
                cornerRadius = CornerRadius(s * 0.25f, s * 0.25f),
                style = Stroke(width = 3f)
            )
            // Classic Casbah blue door
            drawRoundRect(
                color = Color(0xFF1576A8),
                topLeft = Offset(cx - s * 0.3f, cy - s * 0.1f),
                size = Size(s * 0.6f, s * 0.85f),
                cornerRadius = CornerRadius(s * 0.3f, s * 0.3f)
            )
        }
        LandmarkKind.BLUE_ARCH_GATE -> {
            drawCircle(color = Color(0xFF1A8EC2), radius = s * 0.8f, center = Offset(cx, cy - s * 0.15f))
            drawCircle(color = Color(0xFFFFFBF2), radius = s * 0.45f, center = Offset(cx, cy))
        }
        LandmarkKind.SUSPENSION_BRIDGE -> {
            drawRoundRect(
                color = Color(0xFF8C7055),
                topLeft = Offset(cx - s * 1.9f, cy - s * 0.65f),
                size = Size(s * 3.8f, s * 1.3f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
            drawLine(
                color = Color(0xFF2E241C),
                start = Offset(cx - s * 1.9f, cy - s * 0.55f),
                end = Offset(cx + s * 1.9f, cy - s * 0.55f),
                strokeWidth = 4f
            )
            drawLine(
                color = Color(0xFF2E241C),
                start = Offset(cx - s * 1.9f, cy + s * 0.55f),
                end = Offset(cx + s * 1.9f, cy + s * 0.55f),
                strokeWidth = 4f
            )
        }
        LandmarkKind.CANYON_ROCK -> {
            drawCircle(color = Color(0xFF8E745B), radius = s * 0.9f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFA88D72), radius = s * 0.55f, center = Offset(cx - s * 0.25f, cy - s * 0.2f))
        }
        LandmarkKind.ROMAN_COLUMN -> {
            drawCircle(color = Color(0xFFDCC38E), radius = s * 0.62f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF6B522F), radius = s * 0.62f, center = Offset(cx, cy), style = Stroke(3f))
            drawCircle(color = Color(0xFFF7E7BF), radius = s * 0.36f, center = Offset(cx, cy))
        }
        LandmarkKind.PALM_TREE -> {
            drawCircle(color = Color(0xFF2A9D5C), radius = s * 0.95f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF47C77E), radius = s * 0.55f, center = Offset(cx - s * 0.2f, cy - s * 0.2f))
            drawCircle(color = Color(0xFF7B4F24), radius = s * 0.22f, center = Offset(cx, cy))
        }
        LandmarkKind.SAND_DUNE -> {
            drawOval(
                color = Color(0xFFE7AA59),
                topLeft = Offset(cx - s * 1.1f, cy - s * 0.55f),
                size = Size(s * 2.2f, s * 1.1f)
            )
        }
        LandmarkKind.PINE_TREE -> {
            drawCircle(color = Color(0xFF1E6E4E), radius = s * 0.95f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFEDF7FC), radius = s * 0.45f, center = Offset(cx, cy - s * 0.1f))
        }
        LandmarkKind.KABYLE_HOUSE -> {
            drawRoundRect(
                color = Color(0xFFF5EFE3),
                topLeft = Offset(cx - s, cy - s * 0.7f),
                size = Size(s * 2f, s * 1.4f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
            // Classic terracotta tiled roof
            drawRoundRect(
                color = Color(0xFFC94B32),
                topLeft = Offset(cx - s * 1.08f, cy - s * 0.85f),
                size = Size(s * 2.16f, s * 0.72f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
        }
    }
}

private fun DrawScope.drawEmptySlot(
    center: Offset,
    radius: Float,
    highlight: Boolean,
    pulse: Float
) {
    val pulseRadius = radius * (1f + 0.10f * pulse)
    if (highlight) {
        drawCircle(
            color = Color(0xFFFFD86B).copy(alpha = 0.28f + 0.22f * pulse),
            radius = pulseRadius * 1.18f,
            center = center
        )
    }
    drawCircle(
        color = Color(0xFF143852).copy(alpha = 0.78f),
        radius = radius,
        center = center
    )
    drawCircle(
        color = if (highlight) Color(0xFFFFD86B) else Color(0xFF8AA5BA),
        radius = radius,
        center = center,
        style = Stroke(width = radius * 0.16f)
    )
    val crossLen = radius * 0.42f
    val crossColor = if (highlight) Color(0xFFFFF4C2) else Color(0xFFBBD0E0)
    drawLine(
        color = crossColor,
        start = Offset(center.x - crossLen, center.y),
        end = Offset(center.x + crossLen, center.y),
        strokeWidth = radius * 0.18f,
        cap = StrokeCap.Round
    )
    drawLine(
        color = crossColor,
        start = Offset(center.x, center.y - crossLen),
        end = Offset(center.x, center.y + crossLen),
        strokeWidth = radius * 0.18f,
        cap = StrokeCap.Round
    )
}

private fun DrawScope.drawPlacedDefense(
    defense: PlacedDefense,
    isSelected: Boolean,
    w: Float,
    h: Float,
    unit: Float
) {
    val center = Offset(defense.position.x * w, defense.position.y * h)
    val r = unit * 0.056f
    val outline = Color(0xFF102233)

    val (baseColor, accentColor) = when (defense.type) {
        DefenseType.ARCHER -> Color(0xFF1677B5) to Color(0xFFFFD15C)
        DefenseType.CANNON -> Color(0xFF475B6E) to Color(0xFFE5A012)
        DefenseType.FROST -> Color(0xFF28B5DC) to Color(0xFFD9FAFF)
        DefenseType.LIGHTNING -> Color(0xFF5D44D8) to Color(0xFFFFE57F)
    }

    // Soft ground shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.25f),
        topLeft = Offset(center.x - r * 1.05f, center.y + r * 0.35f),
        size = Size(r * 2.1f, r * 0.9f)
    )

    if (isSelected) {
        drawCircle(
            color = Color(0xFFFFD86B),
            radius = r * 1.24f,
            center = center,
            style = Stroke(width = r * 0.18f)
        )
    }

    // Tower pedestal
    drawCircle(color = baseColor, radius = r, center = center)
    drawCircle(color = outline, radius = r, center = center, style = Stroke(width = 4f))
    drawCircle(color = accentColor.copy(alpha = 0.28f), radius = r * 0.72f, center = center)

    // Aim direction
    val targetAngle = defense.lastTargetPos?.let { t ->
        atan2((t.y * h - center.y).toDouble(), (t.x * w - center.x).toDouble()).toFloat()
    } ?: (-PI / 2.0).toFloat()

    when (defense.type) {
        DefenseType.ARCHER -> {
            // Golden crossbow turret
            val tip = Offset(center.x + cos(targetAngle) * r * 0.9f, center.y + sin(targetAngle) * r * 0.9f)
            drawLine(
                color = accentColor,
                start = center,
                end = tip,
                strokeWidth = r * 0.28f,
                cap = StrokeCap.Round
            )
            drawCircle(color = Color.White, radius = r * 0.34f, center = center)
            drawCircle(color = outline, radius = r * 0.34f, center = center, style = Stroke(2.5f))
        }
        DefenseType.CANNON -> {
            // Heavy rotating barrel
            val tip = Offset(center.x + cos(targetAngle) * r * 1.05f, center.y + sin(targetAngle) * r * 1.05f)
            drawLine(
                color = Color(0xFF1F2A36),
                start = center,
                end = tip,
                strokeWidth = r * 0.54f,
                cap = StrokeCap.Round
            )
            drawCircle(color = accentColor, radius = r * 0.42f, center = center)
        }
        DefenseType.FROST -> {
            // Ice crystal spire
            for (k in 0 until 6) {
                val a = k * (PI / 3.0).toFloat()
                drawLine(
                    color = accentColor,
                    start = center,
                    end = Offset(center.x + cos(a) * r * 0.75f, center.y + sin(a) * r * 0.75f),
                    strokeWidth = r * 0.16f,
                    cap = StrokeCap.Round
                )
            }
            drawCircle(color = Color.White, radius = r * 0.28f, center = center)
        }
        DefenseType.LIGHTNING -> {
            // Tesla rings & orb
            drawCircle(color = accentColor, radius = r * 0.56f, center = center, style = Stroke(r * 0.14f))
            drawCircle(color = Color(0xFFFFF7B0), radius = r * 0.32f, center = center)
        }
    }

    if (defense.muzzleFlashSec > 0f) {
        val flashPos = Offset(center.x + cos(targetAngle) * r * 1.1f, center.y + sin(targetAngle) * r * 1.1f)
        drawCircle(color = Color(0xFFFFF59D).copy(alpha = 0.85f), radius = r * 0.35f, center = flashPos)
    }

    // Level indicator dots (Lv 1 -> 3)
    val starSpacing = r * 0.48f
    val startX = center.x - (defense.level - 1) * starSpacing * 0.5f
    for (lvl in 0 until defense.level) {
        val dotCenter = Offset(startX + lvl * starSpacing, center.y - r * 0.92f)
        drawCircle(color = Color(0xFF1A242F), radius = r * 0.21f, center = dotCenter)
        drawCircle(color = Color(0xFFFFD54F), radius = r * 0.15f, center = dotCenter)
    }
}

private fun DrawScope.drawCastle(
    center: Offset,
    unit: Float,
    hpRatio: Float,
    skin: String
) {
    val cw = unit * 0.28f
    val ch = unit * 0.15f
    val outline = Color(0xFF1B1917)

    val (wallColor, domeColor, gateColor) = when (skin) {
        "royal_gold" -> Triple(Color(0xFFF4C542), Color(0xFF1A8EC2), Color(0xFF6B3E00))
        "emerald_crescent" -> Triple(Color(0xFFE7F2EC), Color(0xFF148A5A), Color(0xFF0E5E3E))
        "sahara_sunset" -> Triple(Color(0xFFE59D5A), Color(0xFFD64B2F), Color(0xFF6E2F14))
        else -> Triple(Color(0xFFF5D08A), Color(0xFF1BA3C6), Color(0xFF7A4B23))
    }

    // Shadow
    drawOval(
        color = Color.Black.copy(alpha = 0.28f),
        topLeft = Offset(center.x - cw * 0.62f, center.y + ch * 0.12f),
        size = Size(cw * 1.24f, ch * 0.55f)
    )

    // Left & Right side turrets
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(center.x - cw * 0.54f, center.y - ch * 0.58f),
        size = Size(cw * 0.24f, ch * 0.92f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(center.x - cw * 0.54f, center.y - ch * 0.58f),
        size = Size(cw * 0.24f, ch * 0.92f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(3.5f)
    )
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(center.x + cw * 0.30f, center.y - ch * 0.58f),
        size = Size(cw * 0.24f, ch * 0.92f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(center.x + cw * 0.30f, center.y - ch * 0.58f),
        size = Size(cw * 0.24f, ch * 0.92f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(3.5f)
    )

    // Center palace wall
    drawRoundRect(
        color = wallColor,
        topLeft = Offset(center.x - cw * 0.36f, center.y - ch * 0.45f),
        size = Size(cw * 0.72f, ch * 0.85f),
        cornerRadius = CornerRadius(12f, 12f)
    )
    drawRoundRect(
        color = outline,
        topLeft = Offset(center.x - cw * 0.36f, center.y - ch * 0.45f),
        size = Size(cw * 0.72f, ch * 0.85f),
        cornerRadius = CornerRadius(12f, 12f),
        style = Stroke(3.5f)
    )

    // Heritage dome on top
    drawCircle(
        color = domeColor,
        radius = cw * 0.18f,
        center = Offset(center.x, center.y - ch * 0.48f)
    )
    drawCircle(
        color = outline,
        radius = cw * 0.18f,
        center = Offset(center.x, center.y - ch * 0.48f),
        style = Stroke(3f)
    )

    // Arched fortress gate
    drawRoundRect(
        color = gateColor,
        topLeft = Offset(center.x - cw * 0.12f, center.y - ch * 0.08f),
        size = Size(cw * 0.24f, ch * 0.46f),
        cornerRadius = CornerRadius(cw * 0.12f, cw * 0.12f)
    )

    // Castle HP Bar underneath
    val barW = cw * 0.95f
    val barH = unit * 0.018f
    val barTop = center.y + ch * 0.46f
    drawRoundRect(
        color = Color(0xFF1A2530),
        topLeft = Offset(center.x - barW * 0.5f, barTop),
        size = Size(barW, barH),
        cornerRadius = CornerRadius(barH, barH)
    )
    val hpColor = when {
        hpRatio > 0.55f -> Color(0xFF28C76F)
        hpRatio > 0.28f -> Color(0xFFFFB72B)
        else -> Color(0xFFE04538)
    }
    drawRoundRect(
        color = hpColor,
        topLeft = Offset(center.x - barW * 0.5f + 2f, barTop + 2f),
        size = Size(((barW - 4f) * hpRatio.coerceIn(0f, 1f)).coerceAtLeast(0f), barH - 4f),
        cornerRadius = CornerRadius(barH, barH)
    )
}

private fun DrawScope.drawEnemy(
    enemy: EnemyEntity,
    w: Float,
    h: Float,
    unit: Float,
    wingPhase: Float
) {
    val groundCenter = Offset(enemy.position.x * w, enemy.position.y * h)
    val r = enemy.type.radius * unit
    val outline = Color(0xFF261210)

    // Distinct ground shadow: larger offset for flying enemies to make air units unmistakable!
    if (enemy.flying) {
        drawOval(
            color = Color.Black.copy(alpha = 0.34f),
            topLeft = Offset(groundCenter.x - r * 0.95f, groundCenter.y + r * 0.55f),
            size = Size(r * 1.9f, r * 0.72f)
        )
    } else {
        drawOval(
            color = Color.Black.copy(alpha = 0.22f),
            topLeft = Offset(groundCenter.x - r * 0.85f, groundCenter.y + r * 0.35f),
            size = Size(r * 1.7f, r * 0.65f)
        )
    }

    val hoverOffset = if (enemy.flying) -r * 0.85f + sin(wingPhase) * r * 0.14f else 0f
    val bodyCenter = Offset(groundCenter.x, groundCenter.y + hoverOffset)

    val baseFill = when {
        enemy.hitFlashSec > 0f -> Color.White
        enemy.slowTimerSec > 0f -> Color(0xFF66DDF7)
        enemy.type == EnemyType.INFANTRY -> Color(0xFFE84A3C)
        enemy.type == EnemyType.ARMORED -> Color(0xFFB83B28)
        enemy.type == EnemyType.FLYING -> Color(0xFFF57C20)
        else -> Color(0xFFA81D2B) // BOSS
    }

    if (enemy.flying) {
        // Cartoon flapping wings
        val wingSpread = r * (1.25f + 0.22f * sin(wingPhase))
        val wingLift = -r * 0.25f + cos(wingPhase) * r * 0.25f
        drawOval(
            color = Color(0xFFFFB74D),
            topLeft = Offset(bodyCenter.x - wingSpread, bodyCenter.y + wingLift - r * 0.35f),
            size = Size(wingSpread * 2f, r * 0.7f)
        )
        drawOval(
            color = outline,
            topLeft = Offset(bodyCenter.x - wingSpread, bodyCenter.y + wingLift - r * 0.35f),
            size = Size(wingSpread * 2f, r * 0.7f),
            style = Stroke(2.5f)
        )
    }

    // Body
    drawCircle(color = baseFill, radius = r, center = bodyCenter)
    drawCircle(color = outline, radius = r, center = bodyCenter, style = Stroke(width = if (enemy.type.isBossUnit) 4.5f else 3f))

    // Type details
    when (enemy.type) {
        EnemyType.ARMORED -> {
            drawCircle(
                color = Color(0xFFE0B45A),
                radius = r * 0.62f,
                center = bodyCenter,
                style = Stroke(width = r * 0.24f)
            )
        }
        EnemyType.BOSS -> {
            // Golden warlord crown
            val crownPath = Path().apply {
                moveTo(bodyCenter.x - r * 0.6f, bodyCenter.y - r * 0.65f)
                lineTo(bodyCenter.x - r * 0.3f, bodyCenter.y - r * 1.15f)
                lineTo(bodyCenter.x, bodyCenter.y - r * 0.8f)
                lineTo(bodyCenter.x + r * 0.3f, bodyCenter.y - r * 1.15f)
                lineTo(bodyCenter.x + r * 0.6f, bodyCenter.y - r * 0.65f)
                close()
            }
            drawPath(crownPath, color = Color(0xFFFFD54F))
            drawPath(crownPath, color = outline, style = Stroke(2.5f))
        }
        else -> {
            // Cartoon expressive eyes
            drawCircle(color = Color.White, radius = r * 0.2f, center = Offset(bodyCenter.x - r * 0.28f, bodyCenter.y - r * 0.1f))
            drawCircle(color = Color.White, radius = r * 0.2f, center = Offset(bodyCenter.x + r * 0.28f, bodyCenter.y - r * 0.1f))
            drawCircle(color = outline, radius = r * 0.1f, center = Offset(bodyCenter.x - r * 0.26f, bodyCenter.y - r * 0.08f))
            drawCircle(color = outline, radius = r * 0.1f, center = Offset(bodyCenter.x + r * 0.26f, bodyCenter.y - r * 0.08f))
        }
    }

    // Health bar above enemy if damaged or Boss
    if (enemy.hp < enemy.maxHp || enemy.type.isBossUnit) {
        val ratio = (enemy.hp / enemy.maxHp.coerceAtLeast(1f)).coerceIn(0f, 1f)
        val bw = r * 2.2f
        val bh = (unit * 0.011f).coerceAtLeast(5f)
        val topY = bodyCenter.y - r * (if (enemy.type.isBossUnit) 1.45f else 1.32f)
        drawRoundRect(
            color = Color(0xFF1F1B1A),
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

private fun DrawScope.drawProjectile(proj: ProjectileEntity, w: Float, h: Float, unit: Float) {
    val pos = Offset(proj.position.x * w, proj.position.y * h)
    when (proj.type) {
        DefenseType.ARCHER -> {
            val ang = atan2((proj.targetPos.y - proj.from.y).toDouble(), (proj.targetPos.x - proj.from.x).toDouble()).toFloat()
            val tail = Offset(pos.x - cos(ang) * unit * 0.028f, pos.y - sin(ang) * unit * 0.028f)
            drawLine(color = Color(0xFFFFE082), start = tail, end = pos, strokeWidth = 5f, cap = StrokeCap.Round)
            drawCircle(color = Color.White, radius = 4f, center = pos)
        }
        DefenseType.CANNON -> {
            drawCircle(color = Color(0xFF212121), radius = unit * 0.016f, center = pos)
            drawCircle(color = Color(0xFFFF9800), radius = unit * 0.008f, center = pos)
        }
        DefenseType.FROST -> {
            drawCircle(color = Color(0xFF4DD0E1), radius = unit * 0.015f, center = pos)
            drawCircle(color = Color.White, radius = unit * 0.007f, center = pos)
        }
        DefenseType.LIGHTNING -> Unit
    }
}

private fun DrawScope.drawEffect(eff: VisualEffect, w: Float, h: Float, unit: Float) {
    val progress = 1f - (eff.ttlSec / eff.maxTtlSec.coerceAtLeast(0.01f)).coerceIn(0f, 1f)
    val alpha = (1f - progress).coerceIn(0f, 1f)
    val c = Offset(eff.position.x * w, eff.position.y * h)
    val r = eff.radius * unit * (0.45f + 0.75f * progress)

    when (eff.kind) {
        EffectKind.CANNON_EXPLOSION -> {
            drawCircle(color = Color(0xFFFF9800).copy(alpha = alpha * 0.45f), radius = r, center = c)
            drawCircle(color = Color(0xFFFFEB3B).copy(alpha = alpha * 0.7f), radius = r * 0.55f, center = c)
        }
        EffectKind.FROST_RING -> {
            drawCircle(
                color = Color(0xFF4DD0E1).copy(alpha = alpha * 0.75f),
                radius = r,
                center = c,
                style = Stroke(width = 6f * alpha)
            )
        }
        EffectKind.LIGHTNING_STRIKE -> {
            val end = eff.endPosition?.let { Offset(it.x * w, it.y * h) } ?: c
            val mid = Offset((c.x + end.x) * 0.5f + 12f, (c.y + end.y) * 0.5f - 10f)
            val bolt = Path().apply {
                moveTo(c.x, c.y)
                lineTo(mid.x, mid.y)
                lineTo(end.x, end.y)
            }
            drawPath(bolt, color = Color(0xFF7C4DFF).copy(alpha = alpha), style = Stroke(9f, cap = StrokeCap.Round))
            drawPath(bolt, color = Color(0xFFFFF59D).copy(alpha = alpha), style = Stroke(4f, cap = StrokeCap.Round))
        }
        EffectKind.METEOR_IMPACT -> {
            drawCircle(color = Color(0xFFE53935).copy(alpha = alpha * 0.55f), radius = r * 1.15f, center = c)
            drawCircle(color = Color(0xFFFFD54F).copy(alpha = alpha * 0.85f), radius = r * 0.6f, center = c)
        }
        EffectKind.BUILD_SPARKLE -> {
            drawCircle(
                color = Color(0xFFFFD86B).copy(alpha = alpha),
                radius = r,
                center = c,
                style = Stroke(width = 5f)
            )
        }
        EffectKind.CASTLE_HIT -> {
            drawCircle(color = Color(0xFFE04538).copy(alpha = alpha * 0.5f), radius = r, center = c)
        }
        EffectKind.AIRDROP_BURST -> {
            drawCircle(color = Color(0xFF28C76F).copy(alpha = alpha * 0.5f), radius = r, center = c)
        }
    }
}

private fun DrawScope.drawAirdrop(
    crate: AirdropCrate,
    w: Float,
    h: Float,
    unit: Float,
    pulse: Float
) {
    val c = Offset(crate.position.x * w, crate.position.y * h)
    val r = unit * 0.052f
    val crateColor = if (crate.rewardKind == AirdropKind.ENERGY_PACK) Color(0xFFD638B5) else Color(0xFFE04538)

    // Pulsing tap ring
    drawCircle(
        color = Color(0xFFFFE082).copy(alpha = 0.4f + 0.35f * pulse),
        radius = r * (1.28f + 0.22f * pulse),
        center = c,
        style = Stroke(width = 5f)
    )
    // Parachute canopy
    drawArc(
        color = Color.White,
        startAngle = 180f,
        sweepAngle = 180f,
        useCenter = true,
        topLeft = Offset(c.x - r * 0.9f, c.y - r * 1.45f),
        size = Size(r * 1.8f, r * 1.1f)
    )
    // Crate box
    drawRoundRect(
        color = crateColor,
        topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.55f),
        size = Size(r * 1.24f, r * 1.1f),
        cornerRadius = CornerRadius(10f, 10f)
    )
    drawRoundRect(
        color = Color(0xFFFFD86B),
        topLeft = Offset(c.x - r * 0.62f, c.y - r * 0.55f),
        size = Size(r * 1.24f, r * 1.1f),
        cornerRadius = CornerRadius(10f, 10f),
        style = Stroke(4f)
    )
}
