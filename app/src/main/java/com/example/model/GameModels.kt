package com.example.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class TileType(val wireName: String, val label: String) {
    BLOQUE("bloque", "Bloque"),
    LAVA("lava", "Lava"),
    META("meta", "Meta");

    companion object {
        fun fromWireName(raw: String?): TileType {
            return entries.firstOrNull { it.wireName == raw } ?: BLOQUE
        }
    }
}

enum class EditorTool {
    BLOQUE,
    LAVA,
    META,
    ERASE
}

@Keep
@IgnoreExtraProperties
data class LevelTile(
    val x: Int = 0,
    val y: Int = 0,
    val type: String = TileType.BLOQUE.wireName
) {
    fun tileType(): TileType = TileType.fromWireName(type)
}

@Keep
@IgnoreExtraProperties
data class GameLevel(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val authorName: String = "",
    val tiles: List<LevelTile> = emptyList(),
    val playsCount: Long = 0L,
    val winsCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val totalWins: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

object WorldConstants {
    const val WORLD_SIZE = 320f
    const val TILE_SIZE = 40
    const val GRID_COUNT = 8
    const val PLAYER_SIZE = 25f
    const val SPAWN_X = 10f
    const val SPAWN_Y = 50f
    const val MAX_TILES = 64
    const val MAX_LEVEL_NAME_LENGTH = 50
}

object StarterLevels {
    val levels: List<GameLevel> = listOf(
        GameLevel(
            id = "starter_demo",
            userId = "system_creator",
            name = "Nivel Demo (Por el Creador)",
            authorName = "Admin",
            tiles = listOf(
                LevelTile(0, 280, "bloque"),
                LevelTile(40, 280, "bloque"),
                LevelTile(80, 280, "bloque"),
                LevelTile(120, 280, "lava"),
                LevelTile(160, 240, "bloque"),
                LevelTile(240, 200, "meta")
            )
        ),
        GameLevel(
            id = "starter_volcan",
            userId = "system_creator",
            name = "Salto Volcánico",
            authorName = "Admin",
            tiles = listOf(
                LevelTile(0, 280, "bloque"),
                LevelTile(40, 280, "lava"),
                LevelTile(80, 240, "bloque"),
                LevelTile(120, 280, "lava"),
                LevelTile(160, 200, "bloque"),
                LevelTile(200, 280, "lava"),
                LevelTile(240, 160, "bloque"),
                LevelTile(280, 120, "meta")
            )
        ),
        GameLevel(
            id = "starter_torre",
            userId = "system_creator",
            name = "Torre Neón",
            authorName = "Admin",
            tiles = listOf(
                LevelTile(0, 280, "bloque"),
                LevelTile(40, 280, "bloque"),
                LevelTile(80, 240, "bloque"),
                LevelTile(160, 200, "bloque"),
                LevelTile(240, 160, "bloque"),
                LevelTile(160, 120, "bloque"),
                LevelTile(80, 80, "bloque"),
                LevelTile(0, 40, "meta"),
                LevelTile(120, 280, "lava"),
                LevelTile(200, 280, "lava"),
                LevelTile(280, 280, "lava")
            )
        )
    )

    fun findById(id: String): GameLevel? = levels.firstOrNull { it.id == id }
}
