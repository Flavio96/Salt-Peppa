package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.ArrowForward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.ListAlt
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.Recipe
import com.example.data.formatDuration
import com.example.data.formatScaledQuantity
import com.example.ui.components.KeepScreenOnEffect
import com.example.ui.components.KitchenTimerBanner
import com.example.ui.components.ScreenAwakePill
import com.example.viewmodel.KitchenTimerState

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun CookingFocusScreen(
    recipe: Recipe,
    displayServings: Int,
    keepScreenOn: Boolean,
    onToggleKeepScreenOn: () -> Unit,
    completedSteps: List<Int>,
    onToggleStepComplete: (Int) -> Unit,
    timerState: KitchenTimerState,
    onStartTimer: (minutes: Int, label: String) -> Unit,
    onToggleTimerPause: () -> Unit,
    onAddTimerMinute: () -> Unit,
    onDismissTimer: () -> Unit,
    onExitFocus: () -> Unit,
) {
    // Keep display awake while in fullscreen cooking mode too.
    KeepScreenOnEffect(enabled = keepScreenOn)
    BackHandler(onBack = onExitFocus)

    var currentIndex by remember(recipe.id) {
        val firstPending = recipe.steps.indices.firstOrNull { !completedSteps.contains(it) } ?: 0
        mutableIntStateOf(firstPending)
    }
    var showIngredientsSheet by remember { mutableStateOf(false) }

    val safeIndex = currentIndex.coerceIn(0, (recipe.steps.size - 1).coerceAtLeast(0))
    val step = recipe.steps.getOrNull(safeIndex)
    val isDone = completedSteps.contains(safeIndex)
    val progress = if (recipe.steps.isNotEmpty()) {
        (safeIndex + 1).toFloat() / recipe.steps.size.toFloat()
    } else 0f

    if (showIngredientsSheet) {
        ModalBottomSheet(
            onDismissRequest = { showIngredientsSheet = false },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = MaterialTheme.colorScheme.surface,
        ) {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 20.dp)
                    .padding(bottom = 24.dp),
            ) {
                Text(
                    text = "Ingredienti ($displayServings porzioni)",
                    style = MaterialTheme.typography.headlineSmall,
                )
                recipe.ingredients.forEach { ing ->
                    val qty = formatScaledQuantity(ing.quantity, recipe.servings, displayServings)
                    val prefix = listOf(qty, ing.unit).filter { it.isNotBlank() }.joinToString(" ")
                    Row(
                        horizontalArrangement = Arrangement.SpaceBetween,
                        modifier = Modifier.fillMaxWidth(),
                    ) {
                        Text(ing.name, style = MaterialTheme.typography.bodyLarge, modifier = Modifier.weight(1f))
                        if (prefix.isNotBlank()) {
                            Text(
                                text = prefix,
                                style = MaterialTheme.typography.labelLarge,
                                color = MaterialTheme.colorScheme.primary,
                            )
                        }
                    }
                }
            }
        }
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    ScreenAwakePill(
                        enabled = keepScreenOn,
                        onToggle = onToggleKeepScreenOn,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = onExitFocus,
                        modifier = Modifier.testTag("focus_close_button"),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Esci da modalità cucina")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { showIngredientsSheet = true },
                        modifier = Modifier.testTag("focus_ingredients_button"),
                    ) {
                        Icon(Icons.Outlined.ListAlt, contentDescription = "Mostra ingredienti")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Column(
                verticalArrangement = Arrangement.spacedBy(10.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding()
                    .padding(horizontal = 16.dp, vertical = 14.dp),
            ) {
                KitchenTimerBanner(
                    timer = timerState,
                    onTogglePause = onToggleTimerPause,
                    onAddMinute = onAddTimerMinute,
                    onDismiss = onDismissTimer,
                )
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp),
                    modifier = Modifier.fillMaxWidth(),
                ) {
                    OutlinedButton(
                        onClick = { if (safeIndex > 0) currentIndex = safeIndex - 1 },
                        enabled = safeIndex > 0,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier
                            .weight(1f)
                            .testTag("focus_prev_button"),
                    ) {
                        Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Indietro", style = MaterialTheme.typography.titleSmall)
                    }
                    Button(
                        onClick = {
                            if (!isDone) onToggleStepComplete(safeIndex)
                            if (safeIndex < recipe.steps.lastIndex) {
                                currentIndex = safeIndex + 1
                            } else {
                                onExitFocus()
                            }
                        },
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 16.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .weight(1.35f)
                            .testTag("focus_next_button"),
                    ) {
                        val isLast = safeIndex >= recipe.steps.lastIndex
                        Text(
                            text = if (isLast) "Finito!" else "Avanti",
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            if (isLast) Icons.Outlined.Check else Icons.AutoMirrored.Outlined.ArrowForward,
                            contentDescription = null,
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp),
        ) {
            Text(
                text = recipe.title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center,
            )
            Spacer(Modifier.height(10.dp))
            LinearProgressIndicator(
                progress = { progress },
                color = MaterialTheme.colorScheme.primary,
                trackColor = MaterialTheme.colorScheme.surfaceVariant,
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 560.dp)
                    .height(8.dp)
                    .clip(RoundedCornerShape(50)),
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Passaggio ${safeIndex + 1} di ${recipe.steps.size}",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary,
            )

            Box(
                contentAlignment = Alignment.Center,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .widthIn(max = 620.dp),
            ) {
                AnimatedContent(
                    targetState = step,
                    transitionSpec = { fadeIn() togetherWith fadeOut() },
                    label = "focus_step",
                ) { currentStep ->
                    if (currentStep != null) {
                        Column(
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .verticalScroll(rememberScrollState()),
                        ) {
                            Text(
                                text = currentStep.instruction,
                                style = MaterialTheme.typography.headlineMedium.copy(
                                    fontSize = 26.sp,
                                    lineHeight = 36.sp,
                                ),
                                color = MaterialTheme.colorScheme.onBackground,
                                textAlign = TextAlign.Center,
                            )
                            if (currentStep.durationMinutes > 0) {
                                Spacer(Modifier.height(24.dp))
                                Surface(
                                    onClick = {
                                        onStartTimer(currentStep.durationMinutes, "Passaggio ${safeIndex + 1}")
                                    },
                                    shape = RoundedCornerShape(50),
                                    color = MaterialTheme.colorScheme.tertiaryContainer,
                                    contentColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                ) {
                                    Row(
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(horizontal = 20.dp, vertical = 12.dp),
                                    ) {
                                        Icon(Icons.Outlined.Timer, contentDescription = null, modifier = Modifier.size(20.dp))
                                        Text(
                                            text = "Avvia timer ${formatDuration(currentStep.durationMinutes)}",
                                            style = MaterialTheme.typography.titleSmall,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}
