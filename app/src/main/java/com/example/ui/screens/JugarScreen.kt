package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.ArrowForward
import androidx.compose.material.icons.automirrored.filled.ExitToApp
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.EmojiEvents
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.GameLevel
import com.example.model.TileType
import com.example.model.WorldConstants
import com.example.ui.components.drawLevelTile
import com.example.ui.components.drawPlayerHero
import com.example.ui.theme.ArcadeBlue
import com.example.ui.theme.ArcadeCrimson
import com.example.ui.theme.ArcadeGold
import com.example.ui.theme.ArcadeOutlineDark
import java.util.Locale
import kotlinx.coroutines.delay

@Composable
fun JugarScreen(
    level: GameLevel,
    onExit: () -> Unit,
    onLevelWon: () -> Unit,
    modifier: Modifier = Modifier
) {
    BackHandler { onExit() }

    var sessionKey by remember(level.id) { mutableIntStateOf(0) }
    var playerX by remember(level.id, sessionKey) { mutableFloatStateOf(WorldConstants.SPAWN_X) }
    var playerY by remember(level.id, sessionKey) { mutableFloatStateOf(WorldConstants.SPAWN_Y) }
    var velocityY by remember(level.id, sessionKey) { mutableFloatStateOf(0f) }
    var onGround by remember(level.id, sessionKey) { mutableStateOf(false) }
    var facingDir by remember(level.id, sessionKey) { mutableIntStateOf(1) }

    var movingLeft by remember(level.id, sessionKey) { mutableStateOf(false) }
    var movingRight by remember(level.id, sessionKey) { mutableStateOf(false) }
    var jumpQueued by remember(level.id, sessionKey) { mutableStateOf(false) }

    var attempts by remember(level.id, sessionKey) { mutableIntStateOf(1) }
    var hazardFlashTicks by remember(level.id, sessionKey) { mutableIntStateOf(0) }
    var hasWon by remember(level.id, sessionKey) { mutableStateOf(false) }
    var elapsedMs by remember(level.id, sessionKey) { mutableLongStateOf(0L) }

    LaunchedEffect(level.id, sessionKey, hasWon) {
        if (hasWon) return@LaunchedEffect
        val startMs = System.currentTimeMillis()
        while (!hasWon) {
            delay(30L)
            elapsedMs = System.currentTimeMillis() - startMs
            if (hazardFlashTicks > 0) hazardFlashTicks--

            // Horizontal movement
            var dx = 0f
            if (movingLeft) {
                dx -= 7f
                facingDir = -1
            }
            if (movingRight) {
                dx += 7f
                facingDir = 1
            }
            playerX = (playerX + dx).coerceIn(0f, WorldConstants.WORLD_SIZE - WorldConstants.PLAYER_SIZE)

            // Jump input
            if (jumpQueued && onGround) {
                velocityY = -12f
                onGround = false
                jumpQueued = false
            } else {
                jumpQueued = false
            }

            // Gravity
            velocityY = (velocityY + 1f).coerceAtMost(18f)
            playerY += velocityY
            onGround = false

            var died = false
            var wonNow = false
            val pSize = WorldConstants.PLAYER_SIZE
            val tileSize = WorldConstants.TILE_SIZE.toFloat()

            for (tile in level.tiles) {
                val tx = tile.x.toFloat()
                val ty = tile.y.toFloat()
                val overlaps = playerX < tx + tileSize &&
                    playerX + pSize > tx &&
                    playerY < ty + tileSize &&
                    playerY + pSize > ty

                if (overlaps) {
                    when (tile.tileType()) {
                        TileType.BLOQUE -> {
                            if (velocityY > 0f) {
                                playerY = ty - pSize
                                velocityY = 0f
                                onGround = true
                            }
                        }

                        TileType.LAVA -> {
                            died = true
                            break
                        }

                        TileType.META -> {
                            wonNow = true
                            break
                        }
                    }
                }
            }

            if (wonNow) {
                hasWon = true
                onLevelWon()
                break
            }

            if (died || playerY > WorldConstants.WORLD_SIZE) {
                playerX = WorldConstants.SPAWN_X
                playerY = WorldConstants.SPAWN_Y
                velocityY = 0f
                onGround = false
                attempts += 1
                hazardFlashTicks = 6
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .safeDrawingPadding()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        contentAlignment = Alignment.TopCenter
    ) {
        Column(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            // Top bar
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = level.name,
                        style = MaterialTheme.typography.headlineSmall,
                        color = MaterialTheme.colorScheme.onBackground,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = stringResource(R.string.play_attempts_label, attempts),
                        style = MaterialTheme.typography.labelMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }

                IconButton(
                    onClick = { sessionKey++ },
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("restart_game_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.Refresh,
                        contentDescription = stringResource(R.string.play_restart),
                        tint = MaterialTheme.colorScheme.onBackground
                    )
                }
            }

            // Game World Canvas
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(1f)
                    .clip(RoundedCornerShape(18.dp))
                    .background(Color(0xFF0E131F))
                    .border(
                        width = 2.dp,
                        color = if (hazardFlashTicks > 0) ArcadeCrimson else ArcadeOutlineDark,
                        shape = RoundedCornerShape(18.dp)
                    )
            ) {
                Canvas(
                    modifier = Modifier
                        .fillMaxSize()
                        .testTag("game_play_canvas")
                ) {
                    val cellPx = size.width / WorldConstants.GRID_COUNT.toFloat()
                    val scale = size.width / WorldConstants.WORLD_SIZE

                    // Faint background grid
                    for (i in 1 until WorldConstants.GRID_COUNT) {
                        val pos = i * cellPx
                        drawLine(
                            color = Color.White.copy(alpha = 0.04f),
                            start = androidx.compose.ui.geometry.Offset(pos, 0f),
                            end = androidx.compose.ui.geometry.Offset(pos, size.height),
                            strokeWidth = 1f
                        )
                        drawLine(
                            color = Color.White.copy(alpha = 0.04f),
                            start = androidx.compose.ui.geometry.Offset(0f, pos),
                            end = androidx.compose.ui.geometry.Offset(size.width, pos),
                            strokeWidth = 1f
                        )
                    }

                    level.tiles.forEach { tile ->
                        drawLevelTile(tile, cellPx)
                    }

                    drawPlayerHero(
                        worldX = playerX,
                        worldY = playerY,
                        facingDir = facingDir,
                        worldToCanvasScale = scale
                    )

                    if (hazardFlashTicks > 0) {
                        drawRect(color = ArcadeCrimson.copy(alpha = 0.22f))
                    }
                }

                if (hasWon) {
                    WinOverlay(
                        elapsedSeconds = String.format(Locale.US, "%.1f", elapsedMs / 1000.0),
                        attempts = attempts,
                        onReplay = { sessionKey++ },
                        onExit = onExit
                    )
                }
            }

            // Arcade Controls
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 4.dp),
                horizontalArrangement = Arrangement.spacedBy(12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HoldControlButton(
                    label = stringResource(R.string.play_control_left),
                    icon = Icons.AutoMirrored.Filled.ArrowBack,
                    containerColor = ArcadeBlue,
                    contentColor = Color.White,
                    onPressChanged = { pressed ->
                        movingLeft = pressed
                        if (pressed) {
                            playerX = (playerX - 10f).coerceIn(0f, WorldConstants.WORLD_SIZE - WorldConstants.PLAYER_SIZE)
                            facingDir = -1
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("control_left_button")
                )

                Button(
                    onClick = { jumpQueued = true },
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    ),
                    modifier = Modifier
                        .weight(1.1f)
                        .height(64.dp)
                        .testTag("control_jump_button")
                ) {
                    Icon(
                        imageVector = Icons.Filled.ArrowUpward,
                        contentDescription = null,
                        modifier = Modifier.size(22.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.play_control_jump),
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                HoldControlButton(
                    label = stringResource(R.string.play_control_right),
                    icon = Icons.AutoMirrored.Filled.ArrowForward,
                    containerColor = ArcadeBlue,
                    contentColor = Color.White,
                    onPressChanged = { pressed ->
                        movingRight = pressed
                        if (pressed) {
                            playerX = (playerX + 10f).coerceIn(0f, WorldConstants.WORLD_SIZE - WorldConstants.PLAYER_SIZE)
                            facingDir = 1
                        }
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("control_right_button")
                )
            }

            OutlinedButton(
                onClick = onExit,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("exit_game_button")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ExitToApp,
                    contentDescription = null,
                    modifier = Modifier.size(18.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(stringResource(R.string.play_exit))
            }
        }
    }
}

@Composable
private fun HoldControlButton(
    label: String,
    icon: ImageVector,
    containerColor: Color,
    contentColor: Color,
    onPressChanged: (Boolean) -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = containerColor,
        contentColor = contentColor,
        modifier = modifier
            .height(64.dp)
            .clip(RoundedCornerShape(16.dp))
            .pointerInput(Unit) {
                detectTapGestures(
                    onPress = {
                        onPressChanged(true)
                        try {
                            awaitRelease()
                        } finally {
                            onPressChanged(false)
                        }
                    }
                )
            }
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.titleMedium
            )
        }
    }
}

@Composable
private fun WinOverlay(
    elapsedSeconds: String,
    attempts: Int,
    onReplay: () -> Unit,
    onExit: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(Color(0xD90D1017))
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            colors = CardDefaults.cardColors(
                containerColor = MaterialTheme.colorScheme.surface
            ),
            shape = RoundedCornerShape(20.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(
                modifier = Modifier.padding(20.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.EmojiEvents,
                    contentDescription = null,
                    tint = ArcadeGold,
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    text = stringResource(R.string.play_win_title),
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = stringResource(R.string.play_win_subtitle, elapsedSeconds, attempts),
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = onExit,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("win_exit_button")
                    ) {
                        Text(stringResource(R.string.play_exit))
                    }
                    Button(
                        onClick = onReplay,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("win_replay_button")
                    ) {
                        Text(stringResource(R.string.play_replay))
                    }
                }
            }
        }
    }
}
