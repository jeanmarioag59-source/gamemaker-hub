package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.model.EditorTool
import com.example.model.GameLevel
import com.example.model.LevelTile
import com.example.model.StarterLevels
import com.example.model.TileType
import com.example.model.UserProfile
import com.example.model.WorldConstants
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

data class EditorState(
    val levelName: String = "",
    val selectedTool: EditorTool = EditorTool.BLOQUE,
    val tiles: List<LevelTile> = emptyList(),
    val editingLevelId: String? = null,
    val isSaving: Boolean = false
)

class GameHubViewModel(
    private val repository: GameRepository,
    private val currentUserId: String,
    private val currentUserDisplayName: String
) : ViewModel() {

    val userLevelsState: StateFlow<UiState<List<GameLevel>>> = repository.observeUserLevels(currentUserId)
        .map<List<GameLevel>, UiState<List<GameLevel>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing user levels", rootError)
            emit(UiState.Error(rootError.message ?: "No se pudieron cargar tus niveles"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = UiState.Loading
        )

    val userProfileState: StateFlow<UserProfile?> = repository.observeUserProfile(currentUserId)
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            Log.w(TAG, "Error observing user profile", firestoreError ?: error)
            emit(null)
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MILLIS),
            initialValue = null
        )

    private val _editorState = MutableStateFlow(EditorState())
    val editorState: StateFlow<EditorState> = _editorState.asStateFlow()

    private val _snackbarMessage = MutableStateFlow<String?>(null)
    val snackbarMessage: StateFlow<String?> = _snackbarMessage.asStateFlow()

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(currentUserDisplayName)
        }
    }

    fun selectTool(tool: EditorTool) {
        _editorState.update { it.copy(selectedTool = tool) }
    }

    fun updateLevelName(name: String) {
        _editorState.update {
            it.copy(levelName = name.take(WorldConstants.MAX_LEVEL_NAME_LENGTH))
        }
    }

    fun applyToolAtCell(gridX: Int, gridY: Int) {
        if (gridX !in 0 until WorldConstants.GRID_COUNT || gridY !in 0 until WorldConstants.GRID_COUNT) {
            return
        }
        val px = gridX * WorldConstants.TILE_SIZE
        val py = gridY * WorldConstants.TILE_SIZE
        _editorState.update { state ->
            val filtered = state.tiles.filterNot { it.x == px && it.y == py }
            val updatedTiles = when (state.selectedTool) {
                EditorTool.ERASE -> filtered
                EditorTool.BLOQUE -> filtered + LevelTile(px, py, TileType.BLOQUE.wireName)
                EditorTool.LAVA -> filtered + LevelTile(px, py, TileType.LAVA.wireName)
                EditorTool.META -> filtered + LevelTile(px, py, TileType.META.wireName)
            }
            state.copy(tiles = updatedTiles.take(WorldConstants.MAX_TILES))
        }
    }

    fun clearEditor() {
        _editorState.update {
            EditorState(selectedTool = it.selectedTool)
        }
    }

    fun loadLevelForEditing(level: GameLevel) {
        val isStarter = level.id.startsWith("starter_")
        _editorState.update {
            EditorState(
                levelName = if (isStarter) "${level.name} (Copia)" else level.name,
                selectedTool = EditorTool.BLOQUE,
                tiles = level.tiles,
                editingLevelId = if (isStarter) null else level.id,
                isSaving = false
            )
        }
    }

    fun publishOrSaveLevel(onSuccess: () -> Unit) {
        val snapshot = _editorState.value
        if (snapshot.tiles.isEmpty()) {
            _snackbarMessage.value = "Pon al menos un bloque o meta en el mapa."
            return
        }
        if (snapshot.isSaving) return

        viewModelScope.launch {
            _editorState.update { it.copy(isSaving = true) }
            val editingId = snapshot.editingLevelId
            val result = if (editingId == null) {
                repository.publishLevel(
                    name = snapshot.levelName,
                    authorName = currentUserDisplayName,
                    tiles = snapshot.tiles
                ).map { Unit }
            } else {
                repository.updateLevel(
                    levelId = editingId,
                    name = snapshot.levelName,
                    tiles = snapshot.tiles
                )
            }
            _editorState.update { it.copy(isSaving = false) }
            result.fold(
                onSuccess = {
                    clearEditor()
                    _snackbarMessage.value = "¡Juego guardado y listo para jugar!"
                    onSuccess()
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "Error al guardar el nivel"
                }
            )
        }
    }

    fun deleteLevel(levelId: String) {
        viewModelScope.launch {
            val result = repository.deleteLevel(levelId)
            result.fold(
                onSuccess = {
                    _snackbarMessage.value = "Nivel eliminado"
                },
                onFailure = { error ->
                    _snackbarMessage.value = error.localizedMessage ?: "No se pudo eliminar el nivel"
                }
            )
        }
    }

    fun recordPlayResult(levelId: String, won: Boolean) {
        viewModelScope.launch {
            repository.recordLevelPlay(levelId, won)
        }
    }

    fun findLevelById(levelId: String): GameLevel? {
        StarterLevels.findById(levelId)?.let { return it }
        val state = userLevelsState.value
        if (state is UiState.Success) {
            return state.data.firstOrNull { it.id == levelId }
        }
        return null
    }

    fun showMessage(message: String) {
        _snackbarMessage.value = message
    }

    fun clearMessage() {
        _snackbarMessage.value = null
    }

    private companion object {
        const val TAG = "GameHubVM"
        const val STOP_TIMEOUT_MILLIS = 5000L
    }
}
