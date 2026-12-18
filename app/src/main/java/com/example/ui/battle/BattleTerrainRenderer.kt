package com.example.ui.battle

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
import com.example.game.model.LandmarkKind
import com.example.game.model.MapConfig
import com.example.game.model.MapLandmark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.sin

internal data class MapPalette(
    val groundTop: Color,
    val groundMid: Color,
    val groundBottom: Color,
    val terrainPatch: Color,
    val roadShadow: Color,
    val roadOuter: Color,
    val roadInner: Color,
    val roadHighlight: Color,
    val roadDash: Color,
    val accent: Color
)

internal fun paletteForMap(mapId: String): MapPalette = when (mapId) {
    "constantine" -> MapPalette(
        groundTop = Color(0xFFCBBBA4),
        groundMid = Color(0xFFB9A68E),
        groundBottom = Color(0xFFA38E75),
        terrainPatch = Color(0xFF937D64),
        roadShadow = Color(0xFF3B2F25),
        roadOuter = Color(0xFF695848),
        roadInner = Color(0xFFDED2C0),
        roadHighlight = Color(0xFFECE3D5),
        roadDash = Color(0xFF9D8974),
        accent = Color(0xFF2B7A94)
    )
    "timgad" -> MapPalette(
        groundTop = Color(0xFFDDD3B3),
        groundMid = Color(0xFFCCC09B),
        groundBottom = Color(0xFFB8A981),
        terrainPatch = Color(0xFFA6966E),
        roadShadow = Color(0xFF534026),
        roadOuter = Color(0xFF836A44),
        roadInner = Color(0xFFECE2C7),
        roadHighlight = Color(0xFFF6EFE0),
        roadDash = Color(0xFFBBA373),
        accent = Color(0xFFB58638)
    )
    "tassili" -> MapPalette(
        groundTop = Color(0xFFE0C099),
        groundMid = Color(0xFFD0A67A),
        groundBottom = Color(0xFFBC8E62),
        terrainPatch = Color(0xFFAA7B50),
        roadShadow = Color(0xFF5F361C),
        roadOuter = Color(0xFF8E5830),
        roadInner = Color(0xFFEDD6B4),
        roadHighlight = Color(0xFFF6E6CD),
        roadDash = Color(0xFFBD8752),
        accent = Color(0xFF2A8558)
    )
    "djurdjura" -> MapPalette(
        groundTop = Color(0xFFDCEBF3),
        groundMid = Color(0xFFC6DDEA),
        groundBottom = Color(0xFFACCBE0),
        terrainPatch = Color(0xFF96BAD2),
        roadShadow = Color(0xFF334959),
        roadOuter = Color(0xFF597387),
        roadInner = Color(0xFFDCE7EE),
        roadHighlight = Color(0xFFEDF5FA),
        roadDash = Color(0xFF8BA5B8),
        accent = Color(0xFF226F50)
    )
    else -> MapPalette( // Casbah — lush Mediterranean sage-terrace & sunlit stone (ultra restful on eyes!)
        groundTop = Color(0xFFD6E3D4),
        groundMid = Color(0xFFC3D5C2),
        groundBottom = Color(0xFFADC4AE),
        terrainPatch = Color(0xFF98B39A),
        roadShadow = Color(0xFF423A2E),
        roadOuter = Color(0xFF756854),
        roadInner = Color(0xFFEEE7D6),
        roadHighlight = Color(0xFFF8F4EA),
        roadDash = Color(0xFFC4B69C),
        accent = Color(0xFF1779A8)
    )
}

internal data class CobbleStone(
    val x: Float,
    val y: Float,
    val rx: Float,
    val ry: Float,
    val shadeAlpha: Float
)

/**
 * Precomputed per-map geometry & brushes built ONCE per (mapId, canvasSize) inside drawWithCache.
 * Eliminates per-frame Path, Brush, and PathEffect allocations at 60 FPS.
 */
internal class CachedMapGeometry(
    val map: MapConfig,
    val width: Float,
    val height: Float,
    val palette: MapPalette,
    val groundBrush: Brush,
    val canyonBrush: Brush?,
    val seaBrush: Brush?,
    val roadPath: Path,
    val roadShadowPath: Path,
    val airPath: Path,
    val roadDashEffect: PathEffect,
    val airDashEffect: PathEffect,
    val rangeDashEffect: PathEffect,
    val cobbles: List<CobbleStone>,
    val snowFlakes: List<Offset>
) {
    companion object {
        fun build(map: MapConfig, size: Size): CachedMapGeometry {
            val w = size.width
            val h = size.height
            val unit = minOf(w, h).coerceAtLeast(1f)
            val palette = paletteForMap(map.id)

            val groundBrush = Brush.verticalGradient(
                colorStops = arrayOf(
                    0.0f to palette.groundTop,
                    0.52f to palette.groundMid,
                    1.0f to palette.groundBottom
                ),
                startY = 0f,
                endY = h
            )

            val canyonBrush = if (map.id == "constantine") {
                Brush.horizontalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF4A382B),
                        0.22f to Color(0xFF283A47),
                        0.50f to Color(0xFF1C4E63),
                        0.78f to Color(0xFF283A47),
                        1.0f to Color(0xFF4A382B)
                    ),
                    startX = w * 0.36f,
                    endX = w * 0.64f
                )
            } else null

            val seaBrush = if (map.id == "casbah") {
                Brush.verticalGradient(
                    colorStops = arrayOf(
                        0.0f to Color(0xFF0D7CA6).copy(alpha = 0.56f),
                        0.55f to Color(0xFF27A5C9).copy(alpha = 0.30f),
                        1.0f to Color.Transparent
                    ),
                    startY = 0f,
                    endY = h * 0.16f
                )
            } else null

            val roadPath = Path()
            val roadShadowPath = Path()
            val shadowDy = unit * 0.012f
            val waypoints = map.groundWaypoints
            if (waypoints.size >= 2) {
                roadPath.moveTo(waypoints.first().x * w, waypoints.first().y * h)
                roadShadowPath.moveTo(waypoints.first().x * w, waypoints.first().y * h + shadowDy)
                for (i in 1 until waypoints.size) {
                    val px = waypoints[i].x * w
                    val py = waypoints[i].y * h
                    roadPath.lineTo(px, py)
                    roadShadowPath.lineTo(px, py + shadowDy)
                }
            }

            // Generate deterministic cobblestone speckles along the road once
            val cobbles = mutableListOf<CobbleStone>()
            val stepPx = (unit * 0.048f).coerceAtLeast(12f)
            for (i in 0 until waypoints.lastIndex) {
                val ax = waypoints[i].x * w
                val ay = waypoints[i].y * h
                val bx = waypoints[i + 1].x * w
                val by = waypoints[i + 1].y * h
                val dist = hypot(bx - ax, by - ay)
                val count = (dist / stepPx).toInt().coerceAtLeast(1)
                val nx = if (dist > 0.01f) -(by - ay) / dist else 0f
                val ny = if (dist > 0.01f) (bx - ax) / dist else 0f
                for (k in 0 until count) {
                    val t = (k + 0.5f) / count
                    val lateral = (((i * 7 + k * 13) % 5) - 2) * unit * 0.0085f
                    val cx = ax + (bx - ax) * t + nx * lateral
                    val cy = ay + (by - ay) * t + ny * lateral
                    cobbles += CobbleStone(
                        x = cx,
                        y = cy,
                        rx = unit * (0.009f + ((k + i) % 3) * 0.0025f),
                        ry = unit * (0.006f + ((k * 3) % 2) * 0.002f),
                        shadeAlpha = if ((k + i) % 2 == 0) 0.14f else 0.22f
                    )
                }
            }

            val airPath = Path()
            if (map.airWaypoints.size >= 2) {
                airPath.moveTo(map.airWaypoints.first().x * w, map.airWaypoints.first().y * h)
                for (i in 1 until map.airWaypoints.size) {
                    airPath.lineTo(map.airWaypoints[i].x * w, map.airWaypoints[i].y * h)
                }
            }

            val snowFlakes = List(16) { idx ->
                Offset(
                    x = ((idx * 43 + 17) % 96 + 2) / 100f * w,
                    y = ((idx * 29 + 11) % 94 + 3) / 100f * h
                )
            }

            return CachedMapGeometry(
                map = map,
                width = w,
                height = h,
                palette = palette,
                groundBrush = groundBrush,
                canyonBrush = canyonBrush,
                seaBrush = seaBrush,
                roadPath = roadPath,
                roadShadowPath = roadShadowPath,
                airPath = airPath,
                roadDashEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.022f, unit * 0.028f)),
                airDashEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.014f, unit * 0.022f)),
                rangeDashEffect = PathEffect.dashPathEffect(floatArrayOf(unit * 0.020f, unit * 0.014f)),
                cobbles = cobbles,
                snowFlakes = snowFlakes
            )
        }
    }
}

internal fun DrawScope.drawCachedTerrainAndLandmarks(
    cache: CachedMapGeometry,
    ambientPhase: Float
) {
    val w = cache.width
    val h = cache.height
    val unit = minOf(w, h)
    val palette = cache.palette

    // 1. Rich multi-stop terrain ground backdrop
    drawRect(brush = cache.groundBrush, size = size)

    // Subtle organic contour relief patches for 2.5D depth
    drawOval(
        color = palette.terrainPatch.copy(alpha = 0.14f),
        topLeft = Offset(-w * 0.12f, h * 0.18f),
        size = Size(w * 0.48f, h * 0.24f)
    )
    drawOval(
        color = palette.terrainPatch.copy(alpha = 0.13f),
        topLeft = Offset(w * 0.60f, h * 0.48f),
        size = Size(w * 0.52f, h * 0.28f)
    )
    drawOval(
        color = Color.White.copy(alpha = 0.08f),
        topLeft = Offset(w * 0.16f, h * 0.64f),
        size = Size(w * 0.56f, h * 0.22f)
    )

    // 2. Map-specific animated terrain centerpiece
    when (cache.map.id) {
        "constantine" -> {
            cache.canyonBrush?.let { brush ->
                drawRect(
                    brush = brush,
                    topLeft = Offset(w * 0.37f, 0f),
                    size = Size(w * 0.26f, h * 0.80f)
                )
                // Canyon cliff rim highlights
                drawLine(
                    color = Color(0xFFE5CFAF).copy(alpha = 0.45f),
                    start = Offset(w * 0.37f, 0f),
                    end = Offset(w * 0.37f, h * 0.80f),
                    strokeWidth = 3f
                )
                drawLine(
                    color = Color(0xFFE5CFAF).copy(alpha = 0.45f),
                    start = Offset(w * 0.63f, 0f),
                    end = Offset(w * 0.63f, h * 0.80f),
                    strokeWidth = 3f
                )
                // Animated Rhumel gorge water rapids shimmer
                for (i in 0 until 5) {
                    val y = ((ambientPhase * 0.45f + i * 0.2f) % 1f) * h * 0.76f
                    drawLine(
                        color = Color(0xFF7BE0F5).copy(alpha = 0.34f),
                        start = Offset(w * 0.47f, y),
                        end = Offset(w * 0.53f, y + unit * 0.025f),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        "casbah" -> {
            cache.seaBrush?.let { brush ->
                drawRect(brush = brush, topLeft = Offset.Zero, size = Size(w, h * 0.16f))
                // Gentle animated Mediterranean sea waves
                for (i in 0 until 6) {
                    val shift = sin((ambientPhase * 2f * PI + i * 1.1).toDouble()).toFloat() * w * 0.025f
                    val wx = w * (0.08f + i * 0.16f) + shift
                    val wy = h * (0.035f + (i % 2) * 0.042f)
                    drawLine(
                        color = Color(0xFFE1F7FF).copy(alpha = 0.42f),
                        start = Offset(wx, wy),
                        end = Offset(wx + w * 0.085f, wy),
                        strokeWidth = 3f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
        "djurdjura" -> {
            // Gently drifting mountain snow sparkles
            for ((idx, pt) in cache.snowFlakes.withIndex()) {
                val dy = ((ambientPhase * 0.35f + idx * 0.09f) % 1f) * h
                val dx = sin((ambientPhase * 2f * PI + idx).toDouble()).toFloat() * unit * 0.018f
                drawCircle(
                    color = Color.White.copy(alpha = 0.55f),
                    radius = unit * (0.004f + (idx % 2) * 0.002f),
                    center = Offset((pt.x + dx).coerceIn(0f, w), dy)
                )
            }
        }
        "tassili" -> {
            // Subtle sunlit desert wind ripples
            for (i in 0 until 4) {
                val rx = ((ambientPhase * 0.25f + i * 0.25f) % 1f) * w
                val ry = h * (0.22f + i * 0.18f)
                drawLine(
                    color = Color(0xFFFFE7BA).copy(alpha = 0.24f),
                    start = Offset(rx, ry),
                    end = Offset(rx + w * 0.12f, ry - unit * 0.01f),
                    strokeWidth = 2.5f,
                    cap = StrokeCap.Round
                )
            }
        }
    }

    // 3. 2.5D Beveled Cobblestone Ground Road (from cached Path — zero allocation!)
    if (!cache.roadPath.isEmpty) {
        // 3D drop shadow under curb
        drawPath(
            path = cache.roadShadowPath,
            color = palette.roadShadow.copy(alpha = 0.34f),
            style = Stroke(width = unit * 0.118f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Raised outer stone curb
        drawPath(
            path = cache.roadPath,
            color = palette.roadOuter,
            style = Stroke(width = unit * 0.112f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Main inner stone surface
        drawPath(
            path = cache.roadPath,
            color = palette.roadInner,
            style = Stroke(width = unit * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Warm sunlit center crown
        drawPath(
            path = cache.roadPath,
            color = palette.roadHighlight.copy(alpha = 0.55f),
            style = Stroke(width = unit * 0.056f, cap = StrokeCap.Round, join = StrokeJoin.Round)
        )
        // Precomputed cobblestone pavers
        for (stone in cache.cobbles) {
            drawOval(
                color = palette.roadOuter.copy(alpha = stone.shadeAlpha),
                topLeft = Offset(stone.x - stone.rx, stone.y - stone.ry),
                size = Size(stone.rx * 2f, stone.ry * 2f)
            )
        }
        // Subtle dashed path guide
        drawPath(
            path = cache.roadPath,
            color = palette.roadDash.copy(alpha = 0.45f),
            style = Stroke(
                width = unit * 0.010f,
                cap = StrokeCap.Round,
                join = StrokeJoin.Round,
                pathEffect = cache.roadDashEffect
            )
        )
    }

    // 4. Air corridor tactical hint
    if (!cache.airPath.isEmpty) {
        drawPath(
            path = cache.airPath,
            color = Color(0xFF1BA3C6).copy(alpha = 0.25f),
            style = Stroke(width = 3.2f, pathEffect = cache.airDashEffect)
        )
    }

    // 5. High-Detail 2.5D Algerian Heritage Landmarks
    for (landmark in cache.map.landmarks) {
        drawDetailedLandmark(landmark, w, h, unit)
    }
}

private fun DrawScope.drawDetailedLandmark(landmark: MapLandmark, w: Float, h: Float, unit: Float) {
    val cx = landmark.position.x * w
    val cy = landmark.position.y * h
    val s = unit * 0.058f * landmark.scale
    val outline = Color(0xFF231F1B)

    when (landmark.kind) {
        LandmarkKind.CASBAH_HOUSE -> {
            // Ground drop shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.20f),
                topLeft = Offset(cx - s * 0.88f, cy - s * 0.55f),
                size = Size(s * 2.05f, s * 1.65f),
                cornerRadius = CornerRadius(s * 0.25f, s * 0.25f)
            )
            // Whitewashed lower facade
            drawRoundRect(
                color = Color(0xFFE7DEC9),
                topLeft = Offset(cx - s, cy - s * 0.82f),
                size = Size(s * 2f, s * 1.68f),
                cornerRadius = CornerRadius(s * 0.24f, s * 0.24f)
            )
            // Sunlit roof terrace parapet
            drawRoundRect(
                color = Color(0xFFFFFDF7),
                topLeft = Offset(cx - s * 0.94f, cy - s * 0.86f),
                size = Size(s * 1.88f, s * 1.10f),
                cornerRadius = CornerRadius(s * 0.20f, s * 0.20f)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(cx - s, cy - s * 0.82f),
                size = Size(s * 2f, s * 1.68f),
                cornerRadius = CornerRadius(s * 0.24f, s * 0.24f),
                style = Stroke(width = 2.8f)
            )
            // Casbah cobalt arched door + tiny sunlit courtyard window
            drawRoundRect(
                color = Color(0xFF1373A8),
                topLeft = Offset(cx - s * 0.30f, cy + s * 0.05f),
                size = Size(s * 0.60f, s * 0.78f),
                cornerRadius = CornerRadius(s * 0.30f, s * 0.30f)
            )
            drawCircle(
                color = Color(0xFF39A6DB),
                radius = s * 0.20f,
                center = Offset(cx - s * 0.45f, cy - s * 0.36f)
            )
            drawCircle(
                color = Color(0xFF39A6DB),
                radius = s * 0.20f,
                center = Offset(cx + s * 0.45f, cy - s * 0.36f)
            )
        }
        LandmarkKind.BLUE_ARCH_GATE -> {
            drawOval(
                color = Color.Black.copy(alpha = 0.22f),
                topLeft = Offset(cx - s * 0.9f, cy + s * 0.15f),
                size = Size(s * 1.8f, s * 0.72f)
            )
            drawCircle(color = Color(0xFF0E6E9E), radius = s * 0.88f, center = Offset(cx, cy - s * 0.12f))
            drawCircle(color = Color(0xFF28A4D6), radius = s * 0.66f, center = Offset(cx - s * 0.1f, cy - s * 0.2f))
            drawCircle(color = outline, radius = s * 0.88f, center = Offset(cx, cy - s * 0.12f), style = Stroke(2.6f))
            drawCircle(color = Color(0xFFFFD86B), radius = s * 0.20f, center = Offset(cx, cy - s * 0.14f))
        }
        LandmarkKind.SUSPENSION_BRIDGE -> {
            // Bridge gorge drop shadow
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.28f),
                topLeft = Offset(cx - s * 1.95f, cy - s * 0.35f),
                size = Size(s * 3.9f, s * 1.25f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
            // Stone road deck
            drawRoundRect(
                color = Color(0xFF9C7F62),
                topLeft = Offset(cx - s * 1.95f, cy - s * 0.68f),
                size = Size(s * 3.9f, s * 1.36f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
            drawRoundRect(
                color = Color(0xFFDCC7AE),
                topLeft = Offset(cx - s * 1.85f, cy - s * 0.44f),
                size = Size(s * 3.7f, s * 0.88f),
                cornerRadius = CornerRadius(s * 0.12f, s * 0.12f)
            )
            // Steel suspension cables & pylons
            drawLine(color = Color(0xFF2B221A), start = Offset(cx - s * 1.95f, cy - s * 0.56f), end = Offset(cx + s * 1.95f, cy - s * 0.56f), strokeWidth = 4f)
            drawLine(color = Color(0xFF2B221A), start = Offset(cx - s * 1.95f, cy + s * 0.56f), end = Offset(cx + s * 1.95f, cy + s * 0.56f), strokeWidth = 4f)
            for (side in listOf(-1.65f, 1.65f)) {
                drawRoundRect(
                    color = Color(0xFF6B543E),
                    topLeft = Offset(cx + s * side - s * 0.22f, cy - s * 0.82f),
                    size = Size(s * 0.44f, s * 1.64f),
                    cornerRadius = CornerRadius(6f, 6f)
                )
            }
        }
        LandmarkKind.CANYON_ROCK -> {
            drawOval(color = Color.Black.copy(alpha = 0.22f), topLeft = Offset(cx - s * 0.9f, cy + s * 0.2f), size = Size(s * 1.9f, s * 0.7f))
            drawCircle(color = Color(0xFF7D634B), radius = s * 0.92f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFA28568), radius = s * 0.66f, center = Offset(cx - s * 0.18f, cy - s * 0.18f))
            drawCircle(color = Color(0xFFC2A687), radius = s * 0.34f, center = Offset(cx - s * 0.30f, cy - s * 0.28f))
            drawCircle(color = outline, radius = s * 0.92f, center = Offset(cx, cy), style = Stroke(2.4f))
        }
        LandmarkKind.ROMAN_COLUMN -> {
            drawOval(color = Color.Black.copy(alpha = 0.24f), topLeft = Offset(cx - s * 0.52f, cy + s * 0.16f), size = Size(s * 1.35f, s * 0.62f))
            drawCircle(color = Color(0xFFC7A86D), radius = s * 0.68f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFFF3E2B9), radius = s * 0.52f, center = Offset(cx - s * 0.06f, cy - s * 0.06f))
            drawCircle(color = Color(0xFF6B522F), radius = s * 0.68f, center = Offset(cx, cy), style = Stroke(2.6f))
            // Fluted column ribs
            for (k in 0 until 6) {
                val a = k * (PI / 3.0).toFloat()
                drawLine(
                    color = Color(0xFFA5854D),
                    start = Offset(cx + cos(a) * s * 0.18f, cy + sin(a) * s * 0.18f),
                    end = Offset(cx + cos(a) * s * 0.48f, cy + sin(a) * s * 0.48f),
                    strokeWidth = 2f
                )
            }
        }
        LandmarkKind.PALM_TREE -> {
            drawOval(color = Color.Black.copy(alpha = 0.22f), topLeft = Offset(cx - s * 0.72f, cy + s * 0.22f), size = Size(s * 1.72f, s * 0.85f))
            // Starburst layered oasis palm fronds
            for (k in 0 until 6) {
                val a = k * (PI / 3.0).toFloat() + 0.25f
                val tip = Offset(cx + cos(a) * s * 1.05f, cy + sin(a) * s * 1.05f)
                drawLine(color = Color(0xFF1E7E49), start = Offset(cx, cy), end = tip, strokeWidth = s * 0.42f, cap = StrokeCap.Round)
                drawLine(color = Color(0xFF42C478), start = Offset(cx, cy), end = Offset(cx + cos(a) * s * 0.82f, cy + sin(a) * s * 0.82f), strokeWidth = s * 0.20f, cap = StrokeCap.Round)
            }
            drawCircle(color = Color(0xFF7B4F24), radius = s * 0.24f, center = Offset(cx, cy))
        }
        LandmarkKind.SAND_DUNE -> {
            drawOval(color = Color(0xFFD68D42), topLeft = Offset(cx - s * 1.25f, cy - s * 0.46f), size = Size(s * 2.5f, s * 1.10f))
            drawOval(color = Color(0xFFF6C97E), topLeft = Offset(cx - s * 1.05f, cy - s * 0.56f), size = Size(s * 1.95f, s * 0.74f))
        }
        LandmarkKind.PINE_TREE -> {
            drawOval(color = Color.Black.copy(alpha = 0.22f), topLeft = Offset(cx - s * 0.82f, cy + s * 0.22f), size = Size(s * 1.80f, s * 0.78f))
            drawCircle(color = Color(0xFF15573D), radius = s * 1.00f, center = Offset(cx, cy))
            drawCircle(color = Color(0xFF25815D), radius = s * 0.74f, center = Offset(cx - s * 0.08f, cy - s * 0.08f))
            // Snow-capped evergreen crown
            drawCircle(color = Color(0xFFF3FAFF), radius = s * 0.44f, center = Offset(cx - s * 0.06f, cy - s * 0.12f))
            drawCircle(color = outline.copy(alpha = 0.55f), radius = s * 1.00f, center = Offset(cx, cy), style = Stroke(2.2f))
        }
        LandmarkKind.KABYLE_HOUSE -> {
            drawRoundRect(
                color = Color.Black.copy(alpha = 0.20f),
                topLeft = Offset(cx - s * 0.90f, cy - s * 0.45f),
                size = Size(s * 2.02f, s * 1.32f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
            drawRoundRect(
                color = Color(0xFFF4EDE0),
                topLeft = Offset(cx - s, cy - s * 0.68f),
                size = Size(s * 2f, s * 1.38f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
            // Terracotta roof with sunlit ridge
            drawRoundRect(
                color = Color(0xFFB63C25),
                topLeft = Offset(cx - s * 1.08f, cy - s * 0.88f),
                size = Size(s * 2.16f, s * 0.78f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f)
            )
            drawRoundRect(
                color = Color(0xFFE06246),
                topLeft = Offset(cx - s * 0.98f, cy - s * 0.84f),
                size = Size(s * 1.96f, s * 0.34f),
                cornerRadius = CornerRadius(s * 0.14f, s * 0.14f)
            )
            drawRoundRect(
                color = outline,
                topLeft = Offset(cx - s, cy - s * 0.68f),
                size = Size(s * 2f, s * 1.38f),
                cornerRadius = CornerRadius(s * 0.2f, s * 0.2f),
                style = Stroke(2.5f)
            )
        }
    }
}
