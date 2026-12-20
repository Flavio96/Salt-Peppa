package com.example.ui.screens

import android.content.Intent
import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Fullscreen
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.RestaurantMenu
import androidx.compose.material.icons.outlined.Schedule
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.Thermostat
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.AssistChipDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.Recipe
import com.example.data.buildShareText
import com.example.data.formatDuration
import com.example.data.formatScaledQuantity
import com.example.ui.components.KeepScreenOnEffect
import com.example.ui.components.KitchenTimerBanner
import com.example.ui.components.RecipeImage
import com.example.ui.components.ScreenAwakePill
import com.example.viewmodel.KitchenTimerState

@Composable
fun RecipeDetailScreen(
    recipe: Recipe,
    timerState: KitchenTimerState,
    onBack: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onToggleFavorite: () -> Unit,
    onStartTimer: (minutes: Int, label: String) -> Unit,
    onToggleTimerPause: () -> Unit,
    onAddTimerMinute: () -> Unit,
    onDismissTimer: () -> Unit,
) {
    val context = LocalContext.current

    // KEY REQUIREMENT: Keep the screen awake automatically for as long as the recipe stays open.
    var keepScreenOn by remember(recipe.id) { mutableStateOf(true) }
    KeepScreenOnEffect(enabled = keepScreenOn)

    var showFocusMode by remember(recipe.id) { mutableStateOf(false) }
    var displayServings by remember(recipe.id, recipe.servings) { mutableIntStateOf(recipe.servings) }
    val checkedIngredients = remember(recipe.id) { mutableStateListOf<Int>() }
    val completedSteps = remember(recipe.id) { mutableStateListOf<Int>() }
    var showDeleteConfirm by remember { mutableStateOf(false) }

    if (showFocusMode) {
        CookingFocusScreen(
            recipe = recipe,
            displayServings = displayServings,
            keepScreenOn = keepScreenOn,
            onToggleKeepScreenOn = { keepScreenOn = !keepScreenOn },
            completedSteps = completedSteps,
            onToggleStepComplete = { idx ->
                if (completedSteps.contains(idx)) completedSteps.remove(idx) else completedSteps.add(idx)
            },
            timerState = timerState,
            onStartTimer = onStartTimer,
            onToggleTimerPause = onToggleTimerPause,
            onAddTimerMinute = onAddTimerMinute,
            onDismissTimer = onDismissTimer,
            onExitFocus = { showFocusMode = false },
        )
        return
    }

    BackHandler(onBack = onBack)

    if (showDeleteConfirm) {
        AlertDialog(
            onDismissRequest = { showDeleteConfirm = false },
            title = { Text("Eliminare questa ricetta?") },
            text = { Text("“${recipe.title}” verrà rimossa definitivamente dal tuo ricettario.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showDeleteConfirm = false
                        onDelete()
                    }
                ) {
                    Text("Elimina", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteConfirm = false }) {
                    Text("Annulla")
                }
            },
        )
    }

    fun shareRecipe() {
        val shareIntent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, recipe.title)
            putExtra(Intent.EXTRA_TEXT, buildShareText(recipe, displayServings))
        }
        context.startActivity(Intent.createChooser(shareIntent, "Condividi ricetta"))
    }

    Scaffold(
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        containerColor = MaterialTheme.colorScheme.background,
    ) { _ ->
        Box(modifier = Modifier.fillMaxSize()) {
            LazyColumn(
                contentPadding = PaddingValues(
                    bottom = if (timerState.active) 140.dp else 44.dp,
                ),
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier
                    .fillMaxSize()
                    .navigationBarsPadding(),
            ) {
                // Hero Image with floating controls
                item {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 10.5f),
                    ) {
                        RecipeImage(
                            imageUri = recipe.imageUri,
                            category = recipe.category,
                            contentDescription = recipe.title,
                            modifier = Modifier.fillMaxSize(),
                            iconSize = 62.dp,
                        )
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .background(
                                    Brush.verticalGradient(
                                        colors = listOf(
                                            Color.Black.copy(alpha = 0.45f),
                                            Color.Transparent,
                                            Color.Black.copy(alpha = 0.42f),
                                        )
                                    )
                                ),
                        )

                        // Floating top bar
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .statusBarsPadding()
                                .padding(horizontal = 8.dp, vertical = 6.dp),
                        ) {
                            IconButton(
                                onClick = onBack,
                                modifier = Modifier.testTag("detail_back_button"),
                            ) {
                                OverlayIconCircle(
                                    icon = Icons.AutoMirrored.Outlined.ArrowBack,
                                    contentDescription = stringResource(R.string.close_recipe),
                                )
                            }
                            Spacer(Modifier.weight(1f))
                            IconButton(
                                onClick = onToggleFavorite,
                                modifier = Modifier.testTag("detail_favorite_button"),
                            ) {
                                OverlayIconCircle(
                                    icon = if (recipe.favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                                    contentDescription = if (recipe.favorite) "Rimuovi dai preferiti" else "Aggiungi ai preferiti",
                                    tint = if (recipe.favorite) Color(0xFFFFB4A2) else Color.White,
                                )
                            }
                            IconButton(
                                onClick = ::shareRecipe,
                                modifier = Modifier.testTag("detail_share_button"),
                            ) {
                                OverlayIconCircle(
                                    icon = Icons.Outlined.Share,
                                    contentDescription = "Condividi ricetta",
                                )
                            }
                            IconButton(
                                onClick = onEdit,
                                modifier = Modifier.testTag("detail_edit_button"),
                            ) {
                                OverlayIconCircle(
                                    icon = Icons.Outlined.Edit,
                                    contentDescription = "Modifica ricetta",
                                )
                            }
                            IconButton(
                                onClick = { showDeleteConfirm = true },
                                modifier = Modifier.testTag("detail_delete_button"),
                            ) {
                                OverlayIconCircle(
                                    icon = Icons.Outlined.DeleteOutline,
                                    contentDescription = "Elimina ricetta",
                                )
                            }
                        }

                        // Bottom-left live Screen Awake status pill
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier
                                .align(Alignment.BottomStart)
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                        ) {
                            ScreenAwakePill(
                                enabled = keepScreenOn,
                                onToggle = { keepScreenOn = !keepScreenOn },
                            )
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = MaterialTheme.colorScheme.surface.copy(alpha = 0.92f),
                                contentColor = MaterialTheme.colorScheme.onSurface,
                            ) {
                                Text(
                                    text = recipe.category.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                )
                            }
                        }
                    }
                }

                // Title, description & Keep-Screen-On reassurance
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 700.dp)
                            .padding(horizontal = 20.dp, vertical = 18.dp),
                    ) {
                        Text(
                            text = recipe.title,
                            style = MaterialTheme.typography.displaySmall,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (recipe.description.isNotBlank()) {
                            Text(
                                text = recipe.description,
                                style = MaterialTheme.typography.bodyLarge,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        // Reassuring micro-banner explaining screen lock prevention
                        AnimatedVisibility(visible = keepScreenOn) {
                            Surface(
                                shape = RoundedCornerShape(14.dp),
                                color = MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.55f),
                                contentColor = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                                ) {
                                    Icon(
                                        imageVector = Icons.Outlined.WbSunny,
                                        contentDescription = null,
                                        modifier = Modifier.size(18.dp),
                                    )
                                    Text(
                                        text = "Lo schermo resta acceso e il telefono non si blocca finché non chiudi questa ricetta.",
                                        style = MaterialTheme.typography.bodySmall,
                                    )
                                }
                            }
                        }
                    }
                }

                // Quick-scan Metadata Grid
                item {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 700.dp)
                            .padding(horizontal = 16.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    DetailStatCell(
                                        icon = Icons.Outlined.Schedule,
                                        label = "Preparazione",
                                        value = formatDuration(recipe.prepMinutes),
                                        modifier = Modifier.weight(1f),
                                    )
                                    DetailStatCell(
                                        icon = Icons.Outlined.Timer,
                                        label = "Cottura",
                                        value = formatDuration(recipe.cookMinutes),
                                        modifier = Modifier.weight(1f),
                                    )
                                    DetailStatCell(
                                        icon = Icons.Outlined.RestaurantMenu,
                                        label = if (recipe.restMinutes > 0) "Riposo" else "Totale",
                                        value = if (recipe.restMinutes > 0) {
                                            formatDuration(recipe.restMinutes)
                                        } else {
                                            formatDuration(recipe.totalMinutes)
                                        },
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                                HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    DetailStatCell(
                                        icon = recipe.cookingMethod.icon,
                                        label = "Metodo",
                                        value = recipe.cookingMethod.label,
                                        modifier = Modifier.weight(1f),
                                    )
                                    DetailStatCell(
                                        icon = Icons.Outlined.Thermostat,
                                        label = "Temperatura",
                                        value = recipe.temperature.ifBlank { "—" },
                                        modifier = Modifier.weight(1f),
                                    )
                                    DetailStatCell(
                                        icon = Icons.Outlined.WbSunny,
                                        label = "Difficoltà",
                                        value = recipe.difficulty.label,
                                        modifier = Modifier.weight(1f),
                                    )
                                }
                            }
                        }

                        // Action row: Cooking focus mode + quick timers
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            if (recipe.steps.isNotEmpty()) {
                                Button(
                                    onClick = { showFocusMode = true },
                                    shape = RoundedCornerShape(14.dp),
                                    colors = ButtonDefaults.buttonColors(
                                        containerColor = MaterialTheme.colorScheme.primary,
                                        contentColor = MaterialTheme.colorScheme.onPrimary,
                                    ),
                                    contentPadding = PaddingValues(horizontal = 18.dp, vertical = 12.dp),
                                    modifier = Modifier.testTag("open_cooking_mode_button"),
                                ) {
                                    Icon(Icons.Outlined.Fullscreen, contentDescription = null, modifier = Modifier.size(19.dp))
                                    Spacer(Modifier.width(6.dp))
                                    Text(
                                        text = stringResource(R.string.cooking_mode),
                                        style = MaterialTheme.typography.labelLarge,
                                    )
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                        ) {
                            Icon(
                                imageVector = Icons.Outlined.Timer,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp),
                            )
                            Text(
                                text = "Timer rapidi:",
                                style = MaterialTheme.typography.labelMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                            )
                            listOf(5, 10, 15, 30, 45).forEach { min ->
                                AssistChip(
                                    onClick = { onStartTimer(min, "${min} min • ${recipe.title}") },
                                    label = { Text("${min}m") },
                                    shape = RoundedCornerShape(50),
                                    colors = AssistChipDefaults.assistChipColors(
                                        containerColor = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.65f),
                                        labelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ),
                                    border = null,
                                )
                            }
                        }
                    }
                }

                // Ingredients section with live serving scaler & checkable rows
                item {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 700.dp)
                            .padding(horizontal = 16.dp)
                            .padding(top = 20.dp),
                    ) {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(10.dp),
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Row(
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Text(
                                        text = stringResource(R.string.ingredients_title),
                                        style = MaterialTheme.typography.headlineMedium,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(2.dp),
                                    ) {
                                        IconButton(
                                            onClick = { if (displayServings > 1) displayServings-- },
                                            modifier = Modifier.testTag("detail_servings_minus"),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.surfaceVariant),
                                            ) {
                                                Icon(Icons.Outlined.Remove, contentDescription = "Meno porzioni", modifier = Modifier.size(16.dp))
                                            }
                                        }
                                        Text(
                                            text = "$displayServings porz.",
                                            style = MaterialTheme.typography.labelLarge,
                                        )
                                        IconButton(
                                            onClick = { if (displayServings < 50) displayServings++ },
                                            modifier = Modifier.testTag("detail_servings_plus"),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(30.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primaryContainer),
                                            ) {
                                                Icon(
                                                    Icons.Outlined.Add,
                                                    contentDescription = "Più porzioni",
                                                    tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                                    modifier = Modifier.size(16.dp),
                                                )
                                            }
                                        }
                                    }
                                }

                                if (recipe.ingredients.isEmpty()) {
                                    Text(
                                        text = "Nessun ingrediente inserito. Tocca Modifica per aggiungerli.",
                                        style = MaterialTheme.typography.bodyMedium,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                } else {
                                    recipe.ingredients.forEachIndexed { index, ing ->
                                        val isChecked = checkedIngredients.contains(index)
                                        val scaledQty = formatScaledQuantity(
                                            rawQuantity = ing.quantity,
                                            baseServings = recipe.servings,
                                            targetServings = displayServings,
                                        )
                                        val amountText = listOf(scaledQty, ing.unit)
                                            .filter { it.isNotBlank() }
                                            .joinToString(" ")

                                        Surface(
                                            shape = RoundedCornerShape(12.dp),
                                            color = if (isChecked) {
                                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.45f)
                                            } else {
                                                Color.Transparent
                                            },
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clip(RoundedCornerShape(12.dp))
                                                .clickable {
                                                    if (isChecked) checkedIngredients.remove(index)
                                                    else checkedIngredients.add(index)
                                                },
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                modifier = Modifier
                                                    .fillMaxWidth()
                                                    .padding(horizontal = 8.dp, vertical = 10.dp),
                                            ) {
                                                Box(
                                                    contentAlignment = Alignment.Center,
                                                    modifier = Modifier
                                                        .size(24.dp)
                                                        .clip(CircleShape)
                                                        .background(
                                                            if (isChecked) MaterialTheme.colorScheme.secondary
                                                            else MaterialTheme.colorScheme.surfaceVariant
                                                        ),
                                                ) {
                                                    if (isChecked) {
                                                        Icon(
                                                            imageVector = Icons.Outlined.Check,
                                                            contentDescription = null,
                                                            tint = MaterialTheme.colorScheme.onSecondary,
                                                            modifier = Modifier.size(15.dp),
                                                        )
                                                    }
                                                }
                                                Spacer(Modifier.width(12.dp))
                                                Text(
                                                    text = ing.name,
                                                    style = MaterialTheme.typography.bodyLarge.copy(
                                                        textDecoration = if (isChecked) TextDecoration.LineThrough else TextDecoration.None,
                                                    ),
                                                    color = if (isChecked) {
                                                        MaterialTheme.colorScheme.onSurfaceVariant
                                                    } else {
                                                        MaterialTheme.colorScheme.onSurface
                                                    },
                                                    modifier = Modifier.weight(1f),
                                                )
                                                if (amountText.isNotBlank()) {
                                                    Spacer(Modifier.width(8.dp))
                                                    Text(
                                                        text = amountText,
                                                        style = MaterialTheme.typography.labelLarge,
                                                        color = if (isChecked) {
                                                            MaterialTheme.colorScheme.onSurfaceVariant
                                                        } else {
                                                            MaterialTheme.colorScheme.primary
                                                        },
                                                    )
                                                }
                                            }
                                        }
                                    }
                                    if (checkedIngredients.isNotEmpty()) {
                                        TextButton(
                                            onClick = { checkedIngredients.clear() },
                                            modifier = Modifier.align(Alignment.End),
                                        ) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Deseleziona tutti")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Procedure Header
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 700.dp)
                            .padding(horizontal = 20.dp)
                            .padding(top = 24.dp, bottom = 10.dp),
                    ) {
                        Text(
                            text = stringResource(R.string.procedure_title),
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground,
                        )
                        if (completedSteps.isNotEmpty()) {
                            Text(
                                text = "${completedSteps.size}/${recipe.steps.size} fatti",
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.secondary,
                            )
                        }
                    }
                }

                if (recipe.steps.isEmpty()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(18.dp),
                            color = MaterialTheme.colorScheme.surface,
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                                .padding(horizontal = 16.dp),
                        ) {
                            Text(
                                text = "Nessun passaggio ancora inserito. Tocca l'icona di modifica per aggiungere il procedimento.",
                                style = MaterialTheme.typography.bodyMedium,
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(16.dp),
                            )
                        }
                    }
                } else {
                    itemsIndexed(recipe.steps) { index, step ->
                        val isDone = completedSteps.contains(index)
                        val bg by animateColorAsState(
                            targetValue = if (isDone) {
                                MaterialTheme.colorScheme.secondaryContainer.copy(alpha = 0.5f)
                            } else {
                                MaterialTheme.colorScheme.surface
                            },
                            label = "step_bg",
                        )
                        Surface(
                            shape = RoundedCornerShape(20.dp),
                            color = bg,
                            border = BorderStroke(
                                1.dp,
                                if (isDone) MaterialTheme.colorScheme.secondary.copy(alpha = 0.4f)
                                else MaterialTheme.colorScheme.outlineVariant,
                            ),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                                .padding(horizontal = 16.dp, vertical = 5.dp)
                                .clip(RoundedCornerShape(20.dp))
                                .clickable {
                                    if (isDone) completedSteps.remove(index)
                                    else completedSteps.add(index)
                                }
                                .testTag("detail_step_card_$index"),
                        ) {
                            Row(
                                verticalAlignment = Alignment.Top,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                            ) {
                                Box(
                                    contentAlignment = Alignment.Center,
                                    modifier = Modifier
                                        .size(32.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (isDone) MaterialTheme.colorScheme.secondary
                                            else MaterialTheme.colorScheme.primary
                                        ),
                                ) {
                                    if (isDone) {
                                        Icon(
                                            Icons.Outlined.Check,
                                            contentDescription = "Fatto",
                                            tint = MaterialTheme.colorScheme.onSecondary,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    } else {
                                        Text(
                                            text = "${index + 1}",
                                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                                            color = MaterialTheme.colorScheme.onPrimary,
                                        )
                                    }
                                }
                                Spacer(Modifier.width(14.dp))
                                Column(
                                    verticalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Text(
                                        text = step.instruction,
                                        style = MaterialTheme.typography.bodyLarge.copy(
                                            textDecoration = if (isDone) TextDecoration.LineThrough else TextDecoration.None,
                                        ),
                                        color = if (isDone) {
                                            MaterialTheme.colorScheme.onSurfaceVariant
                                        } else {
                                            MaterialTheme.colorScheme.onSurface
                                        },
                                    )
                                    if (step.durationMinutes > 0 && !isDone) {
                                        Surface(
                                            onClick = {
                                                onStartTimer(step.durationMinutes, "Passaggio ${index + 1}")
                                            },
                                            shape = RoundedCornerShape(50),
                                            color = MaterialTheme.colorScheme.tertiaryContainer,
                                            contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                                            ) {
                                                Icon(
                                                    imageVector = Icons.Outlined.Timer,
                                                    contentDescription = null,
                                                    modifier = Modifier.size(15.dp),
                                                )
                                                Text(
                                                    text = "Avvia timer ${formatDuration(step.durationMinutes)}",
                                                    style = MaterialTheme.typography.labelMedium,
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Notes
                if (recipe.notes.isNotBlank()) {
                    item {
                        Surface(
                            shape = RoundedCornerShape(22.dp),
                            color = MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.42f),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.3f)),
                            modifier = Modifier
                                .fillMaxWidth()
                                .widthIn(max = 700.dp)
                                .padding(horizontal = 16.dp)
                                .padding(top = 18.dp),
                        ) {
                            Column(
                                verticalArrangement = Arrangement.spacedBy(6.dp),
                                modifier = Modifier.padding(16.dp),
                            ) {
                                Text(
                                    text = stringResource(R.string.notes_title),
                                    style = MaterialTheme.typography.headlineSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = recipe.notes,
                                    style = MaterialTheme.typography.bodyMedium,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                            }
                        }
                    }
                }
            }

            // Floating active kitchen timer bar
            KitchenTimerBanner(
                timer = timerState,
                onTogglePause = onToggleTimerPause,
                onAddMinute = onAddTimerMinute,
                onDismiss = onDismissTimer,
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .widthIn(max = 640.dp)
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            )
        }
    }
}

@Composable
private fun OverlayIconCircle(
    icon: ImageVector,
    contentDescription: String,
    tint: Color = Color.White,
) {
    Box(
        contentAlignment = Alignment.Center,
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(Color.Black.copy(alpha = 0.42f)),
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDescription,
            tint = tint,
            modifier = Modifier.size(20.dp),
        )
    }
}

@Composable
private fun DetailStatCell(
    icon: ImageVector,
    label: String,
    value: String,
    modifier: Modifier = Modifier,
) {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(3.dp),
        modifier = modifier,
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp),
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
        )
        Text(
            text = value,
            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
            color = MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
        )
    }
}
