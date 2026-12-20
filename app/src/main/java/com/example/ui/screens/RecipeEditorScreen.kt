package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AddAPhoto
import androidx.compose.material.icons.outlined.ArrowDownward
import androidx.compose.material.icons.outlined.ArrowUpward
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Remove
import androidx.compose.material.icons.outlined.Timer
import androidx.compose.material.icons.rounded.Favorite
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.CommonUnits
import com.example.data.CookingMethod
import com.example.data.Recipe
import com.example.data.RecipeCategory
import com.example.data.RecipeDifficulty
import com.example.data.RecipeIngredient
import com.example.data.RecipeStep
import com.example.data.detectMinutesInInstruction
import com.example.ui.components.RecipeImage

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
fun RecipeEditorScreen(
    initialRecipe: Recipe?,
    onImportPhoto: (android.content.Context, android.net.Uri, (String?) -> Unit) -> Unit,
    onSave: (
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
    ) -> Unit,
    onClose: () -> Unit,
) {
    val context = LocalContext.current
    val isEditing = initialRecipe != null

    var title by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.title ?: "") }
    var description by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.description ?: "") }
    var category by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.category ?: RecipeCategory.PRIMO) }
    var difficulty by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.difficulty ?: RecipeDifficulty.FACILE) }
    var cookingMethod by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.cookingMethod ?: CookingMethod.FORNELLI) }
    var temperature by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.temperature ?: "") }
    var servings by remember(initialRecipe?.id) { mutableIntStateOf(initialRecipe?.servings ?: 4) }
    var prepText by remember(initialRecipe?.id) {
        mutableStateOf(initialRecipe?.prepMinutes?.takeIf { it > 0 }?.toString() ?: "")
    }
    var cookText by remember(initialRecipe?.id) {
        mutableStateOf(initialRecipe?.cookMinutes?.takeIf { it > 0 }?.toString() ?: "")
    }
    var restText by remember(initialRecipe?.id) {
        mutableStateOf(initialRecipe?.restMinutes?.takeIf { it > 0 }?.toString() ?: "")
    }
    var notes by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.notes ?: "") }
    var imageUri by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.imageUri ?: "") }
    var favorite by remember(initialRecipe?.id) { mutableStateOf(initialRecipe?.favorite ?: false) }

    val ingredients = remember(initialRecipe?.id) {
        mutableStateListOf<RecipeIngredient>().apply {
            if (initialRecipe != null) addAll(initialRecipe.ingredients)
        }
    }
    val steps = remember(initialRecipe?.id) {
        mutableStateListOf<RecipeStep>().apply {
            if (initialRecipe != null) {
                addAll(initialRecipe.steps)
            } else {
                add(RecipeStep(instruction = ""))
            }
        }
    }

    // Inline quick-add ingredient fields
    var newIngQty by remember { mutableStateOf("") }
    var newIngUnit by remember { mutableStateOf("g") }
    var newIngName by remember { mutableStateOf("") }
    var showUnitMenu by remember { mutableStateOf(false) }

    var titleError by remember { mutableStateOf(false) }
    var showDiscardDialog by remember { mutableStateOf(false) }

    val hasContent = title.isNotBlank() || description.isNotBlank() || ingredients.isNotEmpty() ||
        steps.any { it.instruction.isNotBlank() }

    val photoPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia(),
    ) { uri ->
        if (uri != null) {
            onImportPhoto(context, uri) { savedPath ->
                if (savedPath != null) imageUri = savedPath
            }
        }
    }

    val attemptClose = {
        if (hasContent && (initialRecipe == null || title != initialRecipe.title || description != initialRecipe.description)) {
            showDiscardDialog = true
        } else {
            onClose()
        }
    }

    BackHandler(onBack = attemptClose)

    fun addPendingIngredient() {
        val cleanName = newIngName.trim()
        if (cleanName.isNotEmpty()) {
            ingredients.add(
                RecipeIngredient(
                    name = cleanName,
                    quantity = newIngQty.trim(),
                    unit = if (newIngQty.isBlank() && newIngUnit != "q.b.") "" else newIngUnit,
                )
            )
            newIngQty = ""
            newIngName = ""
        }
    }

    fun submitSave() {
        if (title.trim().isEmpty()) {
            titleError = true
            return
        }
        // Flush any typed ingredient not yet tapped with +
        addPendingIngredient()
        onSave(
            title.trim(),
            description.trim(),
            category,
            difficulty,
            cookingMethod,
            temperature.trim(),
            servings.coerceIn(1, 50),
            prepText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            cookText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            restText.toIntOrNull()?.coerceAtLeast(0) ?: 0,
            notes.trim(),
            imageUri,
            favorite,
            ingredients.filter { it.name.isNotBlank() },
            steps.filter { it.instruction.isNotBlank() }.map {
                val detected = if (it.durationMinutes > 0) it.durationMinutes else detectMinutesInInstruction(it.instruction)
                it.copy(durationMinutes = detected)
            },
        )
    }

    if (showDiscardDialog) {
        AlertDialog(
            onDismissRequest = { showDiscardDialog = false },
            title = { Text("Uscire senza salvare?") },
            text = { Text("Le modifiche fatte a questa ricetta andranno perse.") },
            confirmButton = {
                TextButton(onClick = {
                    showDiscardDialog = false
                    onClose()
                }) {
                    Text("Esci", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDiscardDialog = false }) {
                    Text("Continua a scrivere")
                }
            },
        )
    }

    Scaffold(
        contentWindowInsets = WindowInsets.safeDrawing,
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                title = {
                    Text(
                        text = if (isEditing) "Modifica ricetta" else "Nuova ricetta",
                        style = MaterialTheme.typography.headlineSmall,
                    )
                },
                navigationIcon = {
                    IconButton(
                        onClick = attemptClose,
                        modifier = Modifier.testTag("editor_close_button"),
                    ) {
                        Icon(Icons.Outlined.Close, contentDescription = "Chiudi")
                    }
                },
                actions = {
                    IconButton(
                        onClick = { favorite = !favorite },
                        modifier = Modifier.testTag("editor_favorite_button"),
                    ) {
                        Icon(
                            imageVector = if (favorite) Icons.Rounded.Favorite else Icons.Outlined.FavoriteBorder,
                            contentDescription = if (favorite) "Preferita" else "Segna come preferita",
                            tint = if (favorite) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                ),
            )
        },
        bottomBar = {
            Surface(
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 3.dp,
                shadowElevation = 6.dp,
                modifier = Modifier
                    .fillMaxWidth()
                    .navigationBarsPadding(),
            ) {
                Box(
                    contentAlignment = Alignment.Center,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                ) {
                    Button(
                        onClick = ::submitSave,
                        shape = RoundedCornerShape(16.dp),
                        contentPadding = PaddingValues(vertical = 14.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MaterialTheme.colorScheme.primary,
                            contentColor = MaterialTheme.colorScheme.onPrimary,
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 600.dp)
                            .testTag("editor_save_button"),
                    ) {
                        Icon(Icons.Outlined.Check, contentDescription = null)
                        Spacer(Modifier.width(8.dp))
                        Text(
                            text = if (isEditing) stringResource(R.string.update_recipe) else stringResource(R.string.save_recipe),
                            style = MaterialTheme.typography.titleSmall.copy(fontWeight = FontWeight.Bold),
                        )
                    }
                }
            }
        },
    ) { innerPadding ->
        Box(
            contentAlignment = Alignment.TopCenter,
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .imePadding(),
        ) {
            LazyColumn(
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 680.dp),
            ) {
                // 1. Photo Picker Header
                item {
                    Surface(
                        shape = RoundedCornerShape(22.dp),
                        color = MaterialTheme.colorScheme.surfaceVariant,
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(172.dp)
                            .clip(RoundedCornerShape(22.dp))
                            .clickable {
                                photoPickerLauncher.launch(
                                    PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                )
                            }
                            .testTag("editor_photo_picker"),
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            if (imageUri.isNotBlank()) {
                                RecipeImage(
                                    imageUri = imageUri,
                                    category = category,
                                    contentDescription = "Foto ricetta selezionata",
                                    modifier = Modifier.fillMaxSize(),
                                )
                                Row(
                                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(10.dp),
                                ) {
                                    Surface(
                                        shape = RoundedCornerShape(50),
                                        color = Color.Black.copy(alpha = 0.62f),
                                        contentColor = Color.White,
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 7.dp),
                                        ) {
                                            Icon(Icons.Outlined.AddAPhoto, null, modifier = Modifier.size(16.dp))
                                            Text("Cambia", style = MaterialTheme.typography.labelMedium)
                                        }
                                    }
                                    IconButton(
                                        onClick = { imageUri = "" },
                                        modifier = Modifier
                                            .clip(CircleShape)
                                            .background(Color.Black.copy(alpha = 0.62f)),
                                    ) {
                                        Icon(
                                            Icons.Outlined.DeleteOutline,
                                            contentDescription = "Rimuovi foto",
                                            tint = Color.White,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            } else {
                                Column(
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.Center,
                                    modifier = Modifier.fillMaxSize(),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(54.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                    ) {
                                        Icon(
                                            imageVector = Icons.Outlined.AddAPhoto,
                                            contentDescription = null,
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(26.dp),
                                        )
                                    }
                                    Spacer(Modifier.height(10.dp))
                                    Text(
                                        text = "Aggiungi una foto (opzionale)",
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.onSurface,
                                    )
                                    Text(
                                        text = "Tocca per scegliere dalla galleria",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                                    )
                                }
                            }
                        }
                    }
                }

                // 2. Basic info
                item {
                    EditorSectionCard(title = "Informazioni principali") {
                        OutlinedTextField(
                            value = title,
                            onValueChange = {
                                title = it
                                if (it.isNotBlank()) titleError = false
                            },
                            label = { Text("Nome della ricetta *") },
                            placeholder = { Text("Es. Lasagne della nonna") },
                            isError = titleError,
                            supportingText = if (titleError) {
                                { Text("Inserisci almeno il titolo della ricetta") }
                            } else null,
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = editorFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_title_input"),
                        )

                        OutlinedTextField(
                            value = description,
                            onValueChange = { description = it },
                            label = { Text("Breve descrizione (opzionale)") },
                            placeholder = { Text("Un ricordo, un profumo, quando prepararla…") },
                            minLines = 2,
                            maxLines = 4,
                            shape = RoundedCornerShape(14.dp),
                            colors = editorFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_description_input"),
                        )

                        Text(
                            text = "Categoria",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                        ) {
                            RecipeCategory.entries.forEach { cat ->
                                FilterChip(
                                    selected = category == cat,
                                    onClick = { category = cat },
                                    label = { Text(cat.label) },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                    ),
                                )
                            }
                        }

                        Text(
                            text = "Difficoltà",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            RecipeDifficulty.entries.forEach { diff ->
                                val selected = difficulty == diff
                                Surface(
                                    onClick = { difficulty = diff },
                                    shape = RoundedCornerShape(12.dp),
                                    color = if (selected) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = if (selected) MaterialTheme.colorScheme.onPrimaryContainer else MaterialTheme.colorScheme.onSurfaceVariant,
                                    border = if (selected) BorderStroke(1.dp, MaterialTheme.colorScheme.primary) else null,
                                    modifier = Modifier.weight(1f),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier.padding(vertical = 12.dp, horizontal = 6.dp),
                                    ) {
                                        Text(
                                            text = diff.label,
                                            style = MaterialTheme.typography.labelMedium,
                                            maxLines = 1,
                                        )
                                    }
                                }
                            }
                        }
                    }
                }

                // 3. Times, Cooking Method & Servings
                item {
                    EditorSectionCard(title = "Tempi, cottura e porzioni") {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Column {
                                Text(
                                    text = "Porzioni",
                                    style = MaterialTheme.typography.titleSmall,
                                    color = MaterialTheme.colorScheme.onSurface,
                                )
                                Text(
                                    text = "Si possono ricalcolare anche aprendo la ricetta",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                            ) {
                                IconButton(
                                    onClick = { if (servings > 1) servings-- },
                                    modifier = Modifier.testTag("editor_servings_minus"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.surfaceVariant),
                                    ) {
                                        Icon(Icons.Outlined.Remove, contentDescription = "Diminuisci porzioni", modifier = Modifier.size(18.dp))
                                    }
                                }
                                Text(
                                    text = "$servings",
                                    style = MaterialTheme.typography.titleLarge,
                                    modifier = Modifier.padding(horizontal = 8.dp),
                                )
                                IconButton(
                                    onClick = { if (servings < 50) servings++ },
                                    modifier = Modifier.testTag("editor_servings_plus"),
                                ) {
                                    Box(
                                        contentAlignment = Alignment.Center,
                                        modifier = Modifier
                                            .size(34.dp)
                                            .clip(CircleShape)
                                            .background(MaterialTheme.colorScheme.primaryContainer),
                                    ) {
                                        Icon(
                                            Icons.Outlined.Add,
                                            contentDescription = "Aumenta porzioni",
                                            tint = MaterialTheme.colorScheme.onPrimaryContainer,
                                            modifier = Modifier.size(18.dp),
                                        )
                                    }
                                }
                            }
                        }

                        Row(
                            horizontalArrangement = Arrangement.spacedBy(10.dp),
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            OutlinedTextField(
                                value = prepText,
                                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) prepText = it },
                                label = { Text("Prep (min)") },
                                placeholder = { Text("15") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                colors = editorFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_prep_input"),
                            )
                            OutlinedTextField(
                                value = cookText,
                                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) cookText = it },
                                label = { Text("Cottura (min)") },
                                placeholder = { Text("30") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                colors = editorFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_cook_input"),
                            )
                            OutlinedTextField(
                                value = restText,
                                onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) restText = it },
                                label = { Text("Riposo (min)") },
                                placeholder = { Text("0") },
                                singleLine = true,
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                shape = RoundedCornerShape(14.dp),
                                colors = editorFieldColors(),
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("editor_rest_input"),
                            )
                        }

                        Text(
                            text = "Tipo di cottura",
                            style = MaterialTheme.typography.labelLarge,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                        )
                        FlowRow(
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            CookingMethod.entries.forEach { method ->
                                val selected = cookingMethod == method
                                FilterChip(
                                    selected = selected,
                                    onClick = { cookingMethod = method },
                                    label = { Text(method.label) },
                                    leadingIcon = {
                                        Icon(
                                            imageVector = method.icon,
                                            contentDescription = null,
                                            modifier = Modifier.size(16.dp),
                                        )
                                    },
                                    shape = RoundedCornerShape(50),
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = MaterialTheme.colorScheme.tertiaryContainer,
                                        selectedLabelColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                        selectedLeadingIconColor = MaterialTheme.colorScheme.onTertiaryContainer,
                                    ),
                                )
                            }
                        }

                        OutlinedTextField(
                            value = temperature,
                            onValueChange = { temperature = it },
                            label = { Text("Temperatura / Fiamma (opzionale)") },
                            placeholder = { Text("Es. 180°C ventilato, Fuoco dolce") },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = editorFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_temperature_input"),
                        )
                    }
                }

                // 4. Ingredients Builder
                item {
                    EditorSectionCard(title = "Ingredienti (${ingredients.size})") {
                        if (ingredients.isNotEmpty()) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                ingredients.forEachIndexed { index, ing ->
                                    Surface(
                                        shape = RoundedCornerShape(14.dp),
                                        color = MaterialTheme.colorScheme.surfaceVariant,
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.padding(start = 14.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                                        ) {
                                            val amount = listOf(ing.quantity, ing.unit)
                                                .filter { it.isNotBlank() }
                                                .joinToString(" ")
                                            if (amount.isNotBlank()) {
                                                Surface(
                                                    shape = RoundedCornerShape(8.dp),
                                                    color = MaterialTheme.colorScheme.primaryContainer,
                                                    contentColor = MaterialTheme.colorScheme.onPrimaryContainer,
                                                ) {
                                                    Text(
                                                        text = amount,
                                                        style = MaterialTheme.typography.labelMedium,
                                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                                    )
                                                }
                                                Spacer(Modifier.width(10.dp))
                                            }
                                            Text(
                                                text = ing.name,
                                                style = MaterialTheme.typography.bodyMedium,
                                                modifier = Modifier.weight(1f),
                                            )
                                            IconButton(onClick = { ingredients.removeAt(index) }) {
                                                Icon(
                                                    imageVector = Icons.Outlined.DeleteOutline,
                                                    contentDescription = "Rimuovi ingrediente",
                                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                                    modifier = Modifier.size(19.dp),
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick-add row
                        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedTextField(
                                    value = newIngQty,
                                    onValueChange = { newIngQty = it },
                                    label = { Text("Q.tà") },
                                    placeholder = { Text("200") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(
                                        keyboardType = KeyboardType.Text,
                                        imeAction = ImeAction.Next,
                                    ),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = editorFieldColors(),
                                    modifier = Modifier
                                        .weight(0.95f)
                                        .testTag("editor_ing_qty_input"),
                                )
                                Box(modifier = Modifier.weight(1.05f)) {
                                    OutlinedButton(
                                        onClick = { showUnitMenu = true },
                                        shape = RoundedCornerShape(14.dp),
                                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 16.dp),
                                        modifier = Modifier.fillMaxWidth(),
                                    ) {
                                        Text(
                                            text = newIngUnit.ifBlank { "Unità" },
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = MaterialTheme.colorScheme.onSurface,
                                            maxLines = 1,
                                        )
                                    }
                                    DropdownMenu(
                                        expanded = showUnitMenu,
                                        onDismissRequest = { showUnitMenu = false },
                                    ) {
                                        CommonUnits.forEach { unit ->
                                            DropdownMenuItem(
                                                text = { Text(unit) },
                                                onClick = {
                                                    newIngUnit = unit
                                                    showUnitMenu = false
                                                },
                                            )
                                        }
                                        DropdownMenuItem(
                                            text = { Text("Nessuna unità") },
                                            onClick = {
                                                newIngUnit = ""
                                                showUnitMenu = false
                                            },
                                        )
                                    }
                                }
                            }
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.fillMaxWidth(),
                            ) {
                                OutlinedTextField(
                                    value = newIngName,
                                    onValueChange = { newIngName = it },
                                    label = { Text("Ingrediente") },
                                    placeholder = { Text("Es. Farina 00, Zucchero…") },
                                    singleLine = true,
                                    keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
                                    keyboardActions = KeyboardActions(onDone = { addPendingIngredient() }),
                                    shape = RoundedCornerShape(14.dp),
                                    colors = editorFieldColors(),
                                    modifier = Modifier
                                        .weight(1f)
                                        .testTag("editor_ing_name_input"),
                                )
                                Button(
                                    onClick = ::addPendingIngredient,
                                    enabled = newIngName.isNotBlank(),
                                    shape = RoundedCornerShape(14.dp),
                                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 16.dp),
                                    modifier = Modifier.testTag("editor_ing_add_button"),
                                ) {
                                    Icon(Icons.Outlined.Add, contentDescription = "Aggiungi ingrediente")
                                }
                            }
                        }
                    }
                }

                // 5. Procedure Steps Builder
                item {
                    EditorSectionCard(title = "Procedimento (${steps.count { it.instruction.isNotBlank() }})") {
                        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                            steps.forEachIndexed { index, step ->
                                Surface(
                                    shape = RoundedCornerShape(16.dp),
                                    color = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.6f),
                                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Column(
                                        verticalArrangement = Arrangement.spacedBy(8.dp),
                                        modifier = Modifier.padding(12.dp),
                                    ) {
                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            modifier = Modifier.fillMaxWidth(),
                                        ) {
                                            Box(
                                                contentAlignment = Alignment.Center,
                                                modifier = Modifier
                                                    .size(28.dp)
                                                    .clip(CircleShape)
                                                    .background(MaterialTheme.colorScheme.primary),
                                            ) {
                                                Text(
                                                    text = "${index + 1}",
                                                    style = MaterialTheme.typography.labelLarge,
                                                    color = MaterialTheme.colorScheme.onPrimary,
                                                )
                                            }
                                            Spacer(Modifier.width(8.dp))
                                            Text(
                                                text = "Passaggio ${index + 1}",
                                                style = MaterialTheme.typography.titleSmall,
                                                modifier = Modifier.weight(1f),
                                            )
                                            if (index > 0) {
                                                IconButton(onClick = {
                                                    val item = steps.removeAt(index)
                                                    steps.add(index - 1, item)
                                                }) {
                                                    Icon(Icons.Outlined.ArrowUpward, contentDescription = "Sposta su", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            if (index < steps.lastIndex) {
                                                IconButton(onClick = {
                                                    val item = steps.removeAt(index)
                                                    steps.add(index + 1, item)
                                                }) {
                                                    Icon(Icons.Outlined.ArrowDownward, contentDescription = "Sposta giù", modifier = Modifier.size(18.dp))
                                                }
                                            }
                                            if (steps.size > 1) {
                                                IconButton(onClick = { steps.removeAt(index) }) {
                                                    Icon(
                                                        Icons.Outlined.DeleteOutline,
                                                        contentDescription = "Rimuovi passaggio",
                                                        tint = MaterialTheme.colorScheme.error,
                                                        modifier = Modifier.size(18.dp),
                                                    )
                                                }
                                            }
                                        }

                                        OutlinedTextField(
                                            value = step.instruction,
                                            onValueChange = { newText ->
                                                steps[index] = step.copy(instruction = newText)
                                            },
                                            placeholder = { Text("Descrivi cosa fare in questo passaggio…") },
                                            minLines = 2,
                                            maxLines = 6,
                                            shape = RoundedCornerShape(12.dp),
                                            colors = editorFieldColors(),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .testTag("editor_step_input_$index"),
                                        )

                                        Row(
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                                        ) {
                                            Icon(
                                                imageVector = Icons.Outlined.Timer,
                                                contentDescription = null,
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(16.dp),
                                            )
                                            Text(
                                                text = "Timer (min, opzionale)",
                                                style = MaterialTheme.typography.labelMedium,
                                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                                modifier = Modifier.weight(1f),
                                            )
                                            OutlinedTextField(
                                                value = if (step.durationMinutes > 0) step.durationMinutes.toString() else "",
                                                onValueChange = { v ->
                                                    val parsed = v.filter(Char::isDigit).take(4).toIntOrNull() ?: 0
                                                    steps[index] = step.copy(durationMinutes = parsed)
                                                },
                                                placeholder = { Text("0") },
                                                singleLine = true,
                                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                                shape = RoundedCornerShape(10.dp),
                                                colors = editorFieldColors(),
                                                modifier = Modifier.width(84.dp),
                                            )
                                        }
                                    }
                                }
                            }

                            OutlinedButton(
                                onClick = { steps.add(RecipeStep(instruction = "")) },
                                shape = RoundedCornerShape(14.dp),
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("editor_add_step_button"),
                            ) {
                                Icon(Icons.Outlined.Add, contentDescription = null)
                                Spacer(Modifier.width(6.dp))
                                Text("Aggiungi passaggio")
                            }
                        }
                    }
                }

                // 6. Notes
                item {
                    EditorSectionCard(title = stringResource(R.string.notes_title)) {
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            placeholder = { Text("Consigli per la conservazione, varianti, abbinamenti…") },
                            minLines = 3,
                            maxLines = 6,
                            shape = RoundedCornerShape(14.dp),
                            colors = editorFieldColors(),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("editor_notes_input"),
                        )
                    }
                }

                item { Spacer(Modifier.height(16.dp)) }
            }
        }
    }
}

@Composable
private fun EditorSectionCard(
    title: String,
    content: @Composable () -> Unit,
) {
    Surface(
        shape = RoundedCornerShape(22.dp),
        color = MaterialTheme.colorScheme.surface,
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            verticalArrangement = Arrangement.spacedBy(12.dp),
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
        ) {
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface,
            )
            content()
        }
    }
}

@Composable
private fun editorFieldColors() = OutlinedTextFieldDefaults.colors(
    focusedContainerColor = MaterialTheme.colorScheme.background,
    unfocusedContainerColor = MaterialTheme.colorScheme.background,
    focusedBorderColor = MaterialTheme.colorScheme.primary,
    unfocusedBorderColor = MaterialTheme.colorScheme.outlineVariant,
)
