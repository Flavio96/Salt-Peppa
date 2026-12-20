package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.compose.material3.SnackbarHostState
import com.example.data.RecipeRepository
import com.example.data.RicettarioDatabase
import com.example.ui.components.BackupBottomSheet
import com.example.ui.components.triggerTimerAlert
import com.example.ui.screens.RecipeDetailScreen
import com.example.ui.screens.RecipeEditorScreen
import com.example.ui.screens.RecipeListScreen
import com.example.ui.theme.RicettarioTheme
import com.example.viewmodel.RicettarioViewModel

sealed interface AppScreen {
    data object Home : AppScreen
    data class Detail(val recipeId: Long) : AppScreen
    data class Editor(val recipeId: Long? = null, val returnToDetail: Boolean = false) : AppScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        val database = RicettarioDatabase.getInstance(applicationContext)
        val repository = RecipeRepository(database.recipeDao())

        setContent {
            RicettarioTheme {
                val vm: RicettarioViewModel = viewModel(
                    factory = RicettarioViewModel.factory(repository),
                )
                RicettarioApp(viewModel = vm)
            }
        }
    }
}

@Composable
private fun RicettarioApp(viewModel: RicettarioViewModel) {
    val context = LocalContext.current
    val allRecipes by viewModel.allRecipes.collectAsStateWithLifecycle()
    val filteredRecipes by viewModel.filteredRecipes.collectAsStateWithLifecycle()
    val isLoaded by viewModel.isLoaded.collectAsStateWithLifecycle()
    val filter by viewModel.filter.collectAsStateWithLifecycle()
    val timerState by viewModel.timerState.collectAsStateWithLifecycle()
    val isBackupBusy by viewModel.isBackupBusy.collectAsStateWithLifecycle()
    val backupFeedback by viewModel.backupFeedback.collectAsStateWithLifecycle()
    val lastBackupMs by viewModel.lastBackupMs.collectAsStateWithLifecycle()

    var currentScreen by remember { mutableStateOf<AppScreen>(AppScreen.Home) }
    var lastAlertedTimer by remember { mutableStateOf(false) }
    var showBackupSheet by remember { mutableStateOf(false) }
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(backupFeedback) {
        val msg = backupFeedback
        if (msg != null) {
            showBackupSheet = false
            snackbarHostState.showSnackbar(msg)
            viewModel.clearBackupFeedback()
        }
    }

    LaunchedEffect(timerState.finished) {
        if (timerState.finished && !lastAlertedTimer) {
            lastAlertedTimer = true
            triggerTimerAlert(context)
        } else if (!timerState.finished) {
            lastAlertedTimer = false
        }
    }

    if (showBackupSheet) {
        BackupBottomSheet(
            recipesCount = allRecipes.size,
            lastBackupMs = lastBackupMs,
            isBusy = isBackupBusy,
            onRefreshTimestamp = { viewModel.refreshLastBackupTimestamp(context) },
            onExportToUri = { uri -> viewModel.exportBackupToUri(context, uri) },
            onShareBackup = { onReady -> viewModel.prepareShareBackup(context, onReady) },
            onImportFromUri = { uri, skipDuplicates ->
                viewModel.importBackupFromUri(context, uri, skipDuplicates)
            },
            onDismiss = { showBackupSheet = false },
        )
    }

    AnimatedContent(
        targetState = currentScreen,
        transitionSpec = { fadeIn() togetherWith fadeOut() },
        label = "screen_transition",
    ) { screen ->
        when (screen) {
            is AppScreen.Home -> {
                RecipeListScreen(
                    allRecipesCount = allRecipes.size,
                    recipes = filteredRecipes,
                    isLoaded = isLoaded,
                    filter = filter,
                    onSearchChange = viewModel::updateSearchQuery,
                    onSelectCategory = viewModel::selectCategory,
                    onToggleFavorites = viewModel::toggleFavoritesFilter,
                    onClearFilters = viewModel::clearFilters,
                    onOpenRecipe = { id -> currentScreen = AppScreen.Detail(id) },
                    onCreateRecipe = { currentScreen = AppScreen.Editor(recipeId = null, returnToDetail = false) },
                    onToggleFavorite = viewModel::toggleFavorite,
                    onAddSamples = viewModel::addSampleRecipes,
                    onOpenBackup = { showBackupSheet = true },
                    snackbarHostState = snackbarHostState,
                )
            }

            is AppScreen.Detail -> {
                val recipe = allRecipes.firstOrNull { it.id == screen.recipeId }
                if (recipe == null) {
                    LaunchedEffect(screen.recipeId, isLoaded) {
                        if (isLoaded) {
                            kotlinx.coroutines.delay(600L)
                            currentScreen = AppScreen.Home
                        }
                    }
                } else {
                    RecipeDetailScreen(
                        recipe = recipe,
                        timerState = timerState,
                        onBack = { currentScreen = AppScreen.Home },
                        onEdit = {
                            currentScreen = AppScreen.Editor(recipeId = recipe.id, returnToDetail = true)
                        },
                        onDelete = {
                            viewModel.deleteRecipe(recipe.id) {
                                currentScreen = AppScreen.Home
                            }
                        },
                        onToggleFavorite = { viewModel.toggleFavorite(recipe) },
                        onStartTimer = viewModel::startTimer,
                        onToggleTimerPause = viewModel::toggleTimerPause,
                        onAddTimerMinute = viewModel::addTimerMinute,
                        onDismissTimer = viewModel::dismissTimer,
                    )
                }
            }

            is AppScreen.Editor -> {
                val existing = screen.recipeId?.let { id -> allRecipes.firstOrNull { it.id == id } }
                RecipeEditorScreen(
                    initialRecipe = existing,
                    onImportPhoto = viewModel::importPhoto,
                    onSave = { title, description, category, difficulty, cookingMethod, temperature,
                               servings, prepMinutes, cookMinutes, restMinutes, notes, imageUri,
                               favorite, ingredients, steps ->
                        viewModel.saveRecipe(
                            existingId = existing?.id ?: 0L,
                            existingCreatedAt = existing?.createdAt ?: System.currentTimeMillis(),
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
                            onSaved = { savedId ->
                                currentScreen = AppScreen.Detail(savedId)
                            },
                        )
                    },
                    onClose = {
                        currentScreen = if (screen.returnToDetail && screen.recipeId != null) {
                            AppScreen.Detail(screen.recipeId)
                        } else {
                            AppScreen.Home
                        }
                    },
                )
            }
        }
    }
}
