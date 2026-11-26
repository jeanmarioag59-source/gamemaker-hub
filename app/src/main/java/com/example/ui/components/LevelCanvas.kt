package com.example.ui.components

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.unit.dp
import com.example.model.LevelTile
import com.example.model.TileType
import com.example.model.WorldConstants
import com.example.ui.theme.ArcadeBlue
import com.example.ui.theme.ArcadeCrimson
import com.example.ui.theme.ArcadeEmerald
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeOutlineDark
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.floor
import kotlin.math.sin

fun DrawScope.drawLevelTile(tile: LevelTile, cellPx: Float) {
    val scale = cellPx / WorldConstants.TILE_SIZE.toFloat()
    val x = tile.x * scale
    val y = tile.y * scale
    val pad = cellPx * 0.04f
    val innerSize = cellPx - pad * 2f

    when (tile.tileType()) {
        TileType.BLOQUE -> {
            drawRoundRect(
                color = ArcadeEmerald,
                topLeft = Offset(x + pad, y + pad),
                size = Size(innerSize, innerSize),
                cornerRadius = CornerRadius(cellPx * 0.14f, cellPx * 0.14f)
            )
            // Top highlight bevel
            drawRoundRect(
                color = Color.White.copy(alpha = 0.28f),
                topLeft = Offset(x + pad + cellPx * 0.08f, y + pad + cellPx * 0.08f),
                size = Size(innerSize - cellPx * 0.16f, cellPx * 0.16f),
                cornerRadius = CornerRadius(cellPx * 0.08f, cellPx * 0.08f)
            )
        }

        TileType.LAVA -> {
            drawRoundRect(
                color = ArcadeCrimson,
                topLeft = Offset(x + pad, y + pad),
                size = Size(innerSize, innerSize),
                cornerRadius = CornerRadius(cellPx * 0.14f, cellPx * 0.14f)
            )
            // Molten core glow
            drawRoundRect(
                color = Color(0xFFFF9100).copy(alpha = 0.65f),
                topLeft = Offset(x + cellPx * 0.18f, y + cellPx * 0.35f),
                size = Size(cellPx * 0.64f, cellPx * 0.32f),
                cornerRadius = CornerRadius(cellPx * 0.1f, cellPx * 0.1f)
            )
        }

        TileType.META -> {
            drawRoundRect(
                color = ArcadeGold.copy(alpha = 0.25f),
                topLeft = Offset(x + pad, y + pad),
                size = Size(innerSize, innerSize),
                cornerRadius = CornerRadius(cellPx * 0.18f, cellPx * 0.18f)
            )
            drawRoundRect(
                color = ArcadeGold,
                topLeft = Offset(x + pad, y + pad),
                size = Size(innerSize, innerSize),
                cornerRadius = CornerRadius(cellPx * 0.18f, cellPx * 0.18f),
                style = Stroke(width = (cellPx * 0.08f).coerceAtLeast(1.5f))
            )
            drawStar(
                center = Offset(x + cellPx / 2f, y + cellPx / 2f),
                outerRadius = cellPx * 0.34f,
                innerRadius = cellPx * 0.16f,
                color = ArcadeGold
            )
        }
    }
}

private fun DrawScope.drawStar(
    center: Offset,
    outerRadius: Float,
    innerRadius: Float,
    color: Color
) {
    val path = Path()
    val points = 5
    var angle = -PI / 2.0
    val step = PI / points
    for (i in 0 until points * 2) {
        val r = if (i % 2 == 0) outerRadius else innerRadius
        val px = center.x + (cos(angle) * r).toFloat()
        val py = center.y + (sin(angle) * r).toFloat()
        if (i == 0) path.moveTo(px, py) else path.lineTo(px, py)
        angle += step
    }
    path.close()
    drawPath(path = path, color = color)
}

fun DrawScope.drawPlayerHero(
    worldX: Float,
    worldY: Float,
    facingDir: Int,
    worldToCanvasScale: Float
) {
    val px = worldX * worldToCanvasScale
    val py = worldY * worldToCanvasScale
    val pSize = WorldConstants.PLAYER_SIZE * worldToCanvasScale

    drawRoundRect(
        color = ArcadeBlue,
        topLeft = Offset(px, py),
        size = Size(pSize, pSize),
        cornerRadius = CornerRadius(pSize * 0.22f, pSize * 0.22f)
    )
    drawRoundRect(
        color = Color.White.copy(alpha = 0.28f),
        topLeft = Offset(px + pSize * 0.12f, py + pSize * 0.1f),
        size = Size(pSize * 0.76f, pSize * 0.22f),
        cornerRadius = CornerRadius(pSize * 0.1f, pSize * 0.1f)
    )
    // Expressive eyes
    val eyeShift = if (facingDir < 0) -pSize * 0.08f else if (facingDir > 0) pSize * 0.08f else 0f
    val eyeRadius = pSize * 0.11f
    val eyeY = py + pSize * 0.45f
    drawCircle(
        color = Color.White,
        radius = eyeRadius,
        center = Offset(px + pSize * 0.34f + eyeShift, eyeY)
    )
    drawCircle(
        color = Color.White,
        radius = eyeRadius,
        center = Offset(px + pSize * 0.66f + eyeShift, eyeY)
    )
}

@Composable
fun LevelThumbnailCanvas(
    tiles: List<LevelTile>,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .aspectRatio(1f)
            .clip(RoundedCornerShape(12.dp))
            .background(Color(0xFF101521))
            .border(1.dp, ArcadeOutlineDark, RoundedCornerShape(12.dp))
    ) {
        val cellPx = size.width / WorldConstants.GRID_COUNT.toFloat()
        tiles.forEach { tile ->
            drawLevelTile(tile, cellPx)
        }
        // Subtle spawn marker
        val scale = size.width / WorldConstants.WORLD_SIZE
        drawRoundRect(
            color = ArcadeBlue.copy(alpha = 0.7f),
            topLeft = Offset(WorldConstants.SPAWN_X * scale, WorldConstants.SPAWN_Y * scale),
            size = Size(WorldConstants.PLAYER_SIZE * scale, WorldConstants.PLAYER_SIZE * scale),
            cornerRadius = CornerRadius(2f, 2f)
        )
    }
}

@Composable
fun LevelEditorCanvas(
    tiles: List<LevelTile>,
    onCellInteract: (gridX: Int, gridY: Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Canvas(
        modifier = modifier
            .fillMaxWidth()
            .aspectRatio(1f)
            .clip(RoundedCornerShape(16.dp))
            .background(Color(0xFF101521))
            .border(2.dp, ArcadeOutlineDark, RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures { offset ->
                    val cellPx = size.width / WorldConstants.GRID_COUNT.toFloat()
                    val gx = floor(offset.x / cellPx).toInt().coerceIn(0, WorldConstants.GRID_COUNT - 1)
                    val gy = floor(offset.y / cellPx).toInt().coerceIn(0, WorldConstants.GRID_COUNT - 1)
                    onCellInteract(gx, gy)
                }
            }
            .pointerInput(Unit) {
                detectDragGestures { change, _ ->
                    change.consume()
                    val cellPx = size.width / WorldConstants.GRID_COUNT.toFloat()
                    val gx = floor(change.position.x / cellPx).toInt().coerceIn(0, WorldConstants.GRID_COUNT - 1)
                    val gy = floor(change.position.y / cellPx).toInt().coerceIn(0, WorldConstants.GRID_COUNT - 1)
                    onCellInteract(gx, gy)
                }
            }
    ) {
        val cellPx = size.width / WorldConstants.GRID_COUNT.toFloat()
        val scale = size.width / WorldConstants.WORLD_SIZE

        // 8x8 Grid lines
        for (i in 1 until WorldConstants.GRID_COUNT) {
            val pos = i * cellPx
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(pos, 0f),
                end = Offset(pos, size.height),
                strokeWidth = 1.5f
            )
            drawLine(
                color = Color.White.copy(alpha = 0.08f),
                start = Offset(0f, pos),
                end = Offset(size.width, pos),
                strokeWidth = 1.5f
            )
        }

        // Tiles
        tiles.forEach { tile ->
            drawLevelTile(tile, cellPx)
        }

        // Player Spawn Ghost Indicator
        val spawnLeft = WorldConstants.SPAWN_X * scale
        val spawnTop = WorldConstants.SPAWN_Y * scale
        val pSize = WorldConstants.PLAYER_SIZE * scale
        drawRoundRect(
            color = ArcadeBlue.copy(alpha = 0.22f),
            topLeft = Offset(spawnLeft, spawnTop),
            size = Size(pSize, pSize),
            cornerRadius = CornerRadius(pSize * 0.2f, pSize * 0.2f)
        )
        drawRoundRect(
            color = ArcadeBlue.copy(alpha = 0.85f),
            topLeft = Offset(spawnLeft, spawnTop),
            size = Size(pSize, pSize),
            cornerRadius = CornerRadius(pSize * 0.2f, pSize * 0.2f),
            style = Stroke(
                width = 2.5f,
                pathEffect = PathEffect.dashPathEffect(floatArrayOf(8f, 6f), 0f)
            )
        )
    }
}
