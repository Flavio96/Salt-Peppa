package com.example.viewmodel

import android.content.Context
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import com.example.data.CookingMethod
import com.example.data.Recipe
import com.example.data.RecipeBackupManager
import com.example.data.RecipeCategory
import com.example.data.RecipeDifficulty
import com.example.data.RecipeIngredient
import com.example.data.RecipeRepository
import com.example.data.RecipeStep
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.io.File

data class KitchenTimerState(
    val label: String = "",
    val totalSeconds: Int = 0,
    val remainingSeconds: Int = 0,
    val running: Boolean = false,
    val finished: Boolean = false,
) {
    val active: Boolean
        get() = totalSeconds > 0
}

data class HomeFilterState(
    val query: String = "",
    val selectedCategory: RecipeCategory? = null,
    val favoritesOnly: Boolean = false,
)

class RicettarioViewModel(
    private val repository: RecipeRepository,
) : ViewModel() {

    private val _filter = MutableStateFlow(HomeFilterState())
    val filter: StateFlow<HomeFilterState> = _filter.asStateFlow()

    val allRecipes: StateFlow<List<Recipe>> = repository.allRecipes
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = emptyList(),
        )

    private val _isLoaded = MutableStateFlow(false)
    val isLoaded: StateFlow<Boolean> = _isLoaded.asStateFlow()

    private val _isBackupBusy = MutableStateFlow(false)
    val isBackupBusy: StateFlow<Boolean> = _isBackupBusy.asStateFlow()

    private val _backupFeedback = MutableStateFlow<String?>(null)
    val backupFeedback: StateFlow<String?> = _backupFeedback.asStateFlow()

    private val _lastBackupMs = MutableStateFlow(0L)
    val lastBackupMs: StateFlow<Long> = _lastBackupMs.asStateFlow()

    val filteredRecipes: StateFlow<List<Recipe>> = combine(
        repository.allRecipes,
        _filter,
    ) { recipes, filterState ->
        if (!_isLoaded.value) _isLoaded.value = true
        val query = filterState.query.trim().lowercase()
        recipes.filter { recipe ->
            val matchesFav = !filterState.favoritesOnly || recipe.favorite
            val matchesCategory = filterState.selectedCategory == null || recipe.category == filterState.selectedCategory
            val matchesQuery = query.isEmpty() ||
                recipe.title.lowercase().contains(query) ||
                recipe.description.lowercase().contains(query) ||
                recipe.cookingMethod.label.lowercase().contains(query) ||
                recipe.ingredients.any { it.name.lowercase().contains(query) }
            matchesFav && matchesCategory && matchesQuery
        }
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000L),
        initialValue = emptyList(),
    )

    private val _timerState = MutableStateFlow(KitchenTimerState())
    val timerState: StateFlow<KitchenTimerState> = _timerState.asStateFlow()
    private var timerJob: Job? = null

    fun refreshLastBackupTimestamp(context: Context) {
        _lastBackupMs.value = RecipeBackupManager.getLastBackupTimestamp(context)
    }

    fun clearBackupFeedback() {
        _backupFeedback.value = null
    }

    fun exportBackupToUri(context: Context, uri: Uri) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = RecipeBackupManager.exportToUri(context, allRecipes.value, uri)
            _isBackupBusy.value = false
            result.onSuccess { count ->
                _lastBackupMs.value = RecipeBackupManager.getLastBackupTimestamp(context)
                _backupFeedback.value = if (count == 1) {
                    "Backup salvato (1 ricetta)."
                } else {
                    "Backup salvato ($count ricette)."
                }
            }.onFailure {
                _backupFeedback.value = "Impossibile salvare il backup. Riprova."
            }
        }
    }

    fun prepareShareBackup(context: Context, onReady: (File) -> Unit) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = RecipeBackupManager.exportToShareFile(context, allRecipes.value)
            _isBackupBusy.value = false
            result.onSuccess { file ->
                _lastBackupMs.value = RecipeBackupManager.getLastBackupTimestamp(context)
                onReady(file)
            }.onFailure {
                _backupFeedback.value = "Impossibile preparare il file di backup."
            }
        }
    }

    fun importBackupFromUri(context: Context, uri: Uri, skipDuplicates: Boolean) {
        if (_isBackupBusy.value) return
        viewModelScope.launch {
            _isBackupBusy.value = true
            val result = RecipeBackupManager.importFromUri(
                context = context,
                sourceUri = uri,
                existingRecipes = allRecipes.value,
                skipDuplicates = skipDuplicates,
                repository = repository,
            )
            _isBackupBusy.value = false
            result.onSuccess { summary ->
                _backupFeedback.value = when {
                    summary.importedCount == 0 && summary.skippedDuplicates > 0 ->
                        "Tutte le ricette (${summary.skippedDuplicates}) erano già presenti."
                    summary.importedCount == 0 ->
                        "Nessuna ricetta trovata nel file selezionato."
                    summary.skippedDuplicates > 0 ->
                        "Importate ${summary.importedCount} ricette (${summary.skippedDuplicates} già presenti saltate)."
                    summary.importedCount == 1 ->
                        "Importata 1 ricetta!"
                    else ->
                        "Importate ${summary.importedCount} ricette!"
                }
            }.onFailure {
                _backupFeedback.value = "File di backup non valido o danneggiato."
            }
        }
    }

    fun updateSearchQuery(query: String) {
        _filter.update { it.copy(query = query) }
    }

    fun selectCategory(category: RecipeCategory?) {
        _filter.update {
            it.copy(
                selectedCategory = if (it.selectedCategory == category) null else category,
                favoritesOnly = false,
            )
        }
    }

    fun toggleFavoritesFilter() {
        _filter.update {
            it.copy(
                favoritesOnly = !it.favoritesOnly,
                selectedCategory = if (!it.favoritesOnly) null else it.selectedCategory,
            )
        }
    }

    fun clearFilters() {
        _filter.value = HomeFilterState()
    }

    fun toggleFavorite(recipe: Recipe) {
        viewModelScope.launch {
            repository.toggleFavorite(recipe.id, !recipe.favorite)
        }
    }

    fun deleteRecipe(recipeId: Long, onDeleted: () -> Unit = {}) {
        viewModelScope.launch {
            repository.deleteRecipe(recipeId)
            onDeleted()
        }
    }

    fun saveRecipe(
        existingId: Long,
        existingCreatedAt: Long,
        title: String,
        description: String,
        category: RecipeCategory,
        difficulty: RecipeDifficulty,
        cookingMethod: CookingMethod,
        temperature: String,
        servings: Int,
        prepMinutes: Int,
        cookMinutes: Int,
        restMinutes: Int,
        notes: String,
        imageUri: String,
        favorite: Boolean,
        ingredients: List<RecipeIngredient>,
        steps: List<RecipeStep>,
        onSaved: (Long) -> Unit,
    ) {
        viewModelScope.launch {
            val savedId = repository.saveRecipe(
                Recipe(
                    id = existingId,
                    title = title,
                    description = description,
                    category = category,
                    difficulty = difficulty,
                    cookingMethod = cookingMethod,
                    temperature = temperature,
                    servings = servings,
                    prepMinutes = prepMinutes,
                    cookMinutes = cookMinutes,
                    restMinutes = restMinutes,
                    notes = notes,
                    imageUri = imageUri,
                    favorite = favorite,
                    ingredients = ingredients,
                    steps = steps,
                    createdAt = existingCreatedAt,
                )
            )
            onSaved(savedId)
        }
    }

    fun importPhoto(context: Context, uri: Uri, onResult: (String?) -> Unit) {
        viewModelScope.launch {
            val path = repository.copyPhotoToInternalStorage(context, uri)
            onResult(path)
        }
    }

    fun addSampleRecipes() {
        viewModelScope.launch {
            repository.insertSampleRecipes()
        }
    }

    fun startTimer(minutes: Int, label: String = "Timer cucina") {
        val totalSeconds = (minutes * 60).coerceAtLeast(1)
        timerJob?.cancel()
        _timerState.value = KitchenTimerState(
            label = label,
            totalSeconds = totalSeconds,
            remainingSeconds = totalSeconds,
            running = true,
            finished = false,
        )
        runCountdown()
    }

    fun toggleTimerPause() {
        val current = _timerState.value
        if (!current.active || current.finished) return
        if (current.running) {
            timerJob?.cancel()
            _timerState.update { it.copy(running = false) }
        } else {
            _timerState.update { it.copy(running = true) }
            runCountdown()
        }
    }

    fun addTimerMinute() {
        val current = _timerState.value
        if (!current.active) {
            startTimer(1, "Timer cucina")
            return
        }
        val wasFinished = current.finished
        _timerState.update {
            it.copy(
                totalSeconds = it.totalSeconds + 60,
                remainingSeconds = it.remainingSeconds + 60,
                running = if (wasFinished) true else it.running,
                finished = false,
            )
        }
        if (wasFinished) runCountdown()
    }

    fun dismissTimer() {
        timerJob?.cancel()
        _timerState.value = KitchenTimerState()
    }

    private fun runCountdown() {
        timerJob?.cancel()
        timerJob = viewModelScope.launch {
            while (_timerState.value.remainingSeconds > 0 && _timerState.value.running) {
                delay(1000L)
                val current = _timerState.value
                if (!current.running) break
                val next = (current.remainingSeconds - 1).coerceAtLeast(0)
                _timerState.update {
                    it.copy(
                        remainingSeconds = next,
                        running = next > 0,
                        finished = next == 0,
                    )
                }
            }
        }
    }

    override fun onCleared() {
        super.onCleared()
        timerJob?.cancel()
    }

    companion object {
        fun factory(repository: RecipeRepository): ViewModelProvider.Factory =
            object : ViewModelProvider.Factory {
                @Suppress("UNCHECKED_CAST")
                override fun <T : ViewModel> create(modelClass: Class<T>): T {
                    return RicettarioViewModel(repository) as T
                }
            }
    }
}
