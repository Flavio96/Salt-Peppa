package com.example.data

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Air
import androidx.compose.material.icons.outlined.BakeryDining
import androidx.compose.material.icons.outlined.Cake
import androidx.compose.material.icons.outlined.DinnerDining
import androidx.compose.material.icons.outlined.Eco
import androidx.compose.material.icons.outlined.LocalBar
import androidx.compose.material.icons.outlined.LocalFireDepartment
import androidx.compose.material.icons.outlined.Microwave
import androidx.compose.material.icons.outlined.OutdoorGrill
import androidx.compose.material.icons.outlined.RamenDining
import androidx.compose.material.icons.outlined.Restaurant
import androidx.compose.material.icons.outlined.SoupKitchen
import androidx.compose.material.icons.outlined.Spa
import androidx.compose.material.icons.outlined.Tapas
import androidx.compose.material.icons.outlined.WaterDrop
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.ui.theme.CategoryAntipasto
import com.example.ui.theme.CategoryBevanda
import com.example.ui.theme.CategoryContorno
import com.example.ui.theme.CategoryDolce
import com.example.ui.theme.CategoryLievitato
import com.example.ui.theme.CategoryPrimo
import com.example.ui.theme.CategorySalsa
import com.example.ui.theme.CategorySecondo
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

enum class RecipeCategory(
    val label: String,
    val color: Color,
    val icon: ImageVector,
) {
    ANTIPASTO("Antipasto", CategoryAntipasto, Icons.Outlined.Tapas),
    PRIMO("Primo", CategoryPrimo, Icons.Outlined.RamenDining),
    SECONDO("Secondo", CategorySecondo, Icons.Outlined.DinnerDining),
    CONTORNO("Contorno", CategoryContorno, Icons.Outlined.Eco),
    DOLCE("Dolce", CategoryDolce, Icons.Outlined.Cake),
    LIEVITATO("Lievitato", CategoryLievitato, Icons.Outlined.BakeryDining),
    SALSA("Salsa", CategorySalsa, Icons.Outlined.SoupKitchen),
    BEVANDA("Bevanda", CategoryBevanda, Icons.Outlined.LocalBar);

    companion object {
        fun fromName(raw: String): RecipeCategory =
            entries.firstOrNull { it.name == raw } ?: PRIMO
    }
}

enum class CookingMethod(
    val label: String,
    val icon: ImageVector,
) {
    FORNO("Forno", Icons.Outlined.BakeryDining),
    FORNELLI("Fornelli", Icons.Outlined.LocalFireDepartment),
    PADELLA("Padella", Icons.Outlined.Restaurant),
    BOLLITURA("Bollitura", Icons.Outlined.WaterDrop),
    VAPORE("Vapore", Icons.Outlined.Air),
    GRIGLIA("Griglia", Icons.Outlined.OutdoorGrill),
    FRITTURA("Frittura", Icons.Outlined.LocalFireDepartment),
    FRIGGITRICE_ARIA("Air fryer", Icons.Outlined.Air),
    MICROONDE("Microonde", Icons.Outlined.Microwave),
    SENZA_COTTURA("Senza cottura", Icons.Outlined.Spa);

    companion object {
        fun fromName(raw: String): CookingMethod =
            entries.firstOrNull { it.name == raw } ?: FORNELLI
    }
}

enum class RecipeDifficulty(val label: String) {
    FACILE("Facile"),
    MEDIA("Media"),
    IMPEGNATIVA("Impegnativa");

    companion object {
        fun fromName(raw: String): RecipeDifficulty =
            entries.firstOrNull { it.name == raw } ?: FACILE
    }
}

val CommonUnits: List<String> = listOf(
    "g",
    "kg",
    "ml",
    "l",
    "pz",
    "cucchiai",
    "cucchiaini",
    "tazza",
    "bicchiere",
    "spicchi",
    "pizzico",
    "foglie",
    "q.b.",
)

data class RecipeIngredient(
    val id: Long = 0L,
    val name: String,
    val quantity: String = "",
    val unit: String = "",
)

data class RecipeStep(
    val id: Long = 0L,
    val instruction: String,
    val durationMinutes: Int = 0,
)

data class Recipe(
    val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: RecipeCategory = RecipeCategory.PRIMO,
    val difficulty: RecipeDifficulty = RecipeDifficulty.FACILE,
    val cookingMethod: CookingMethod = CookingMethod.FORNELLI,
    val temperature: String = "",
    val servings: Int = 4,
    val prepMinutes: Int = 0,
    val cookMinutes: Int = 0,
    val restMinutes: Int = 0,
    val notes: String = "",
    val imageUri: String = "",
    val favorite: Boolean = false,
    val ingredients: List<RecipeIngredient> = emptyList(),
    val steps: List<RecipeStep> = emptyList(),
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
) {
    val totalMinutes: Int
        get() = prepMinutes + cookMinutes + restMinutes

    val activeMinutes: Int
        get() = prepMinutes + cookMinutes
}

fun formatDuration(minutes: Int): String {
    if (minutes <= 0) return "—"
    val hours = minutes / 60
    val mins = minutes % 60
    return when {
        hours == 0 -> "$mins min"
        mins == 0 -> "${hours}h"
        else -> "${hours}h ${mins}m"
    }
}

/**
 * Scales a human-entered ingredient quantity string (supports commas, decimals, and simple
 * fractions like "1/2") by `targetServings / baseServings`.
 */
fun formatScaledQuantity(rawQuantity: String, baseServings: Int, targetServings: Int): String {
    val trimmed = rawQuantity.trim()
    if (trimmed.isEmpty() || baseServings <= 0 || targetServings == baseServings) return trimmed

    val factor = targetServings.toDouble() / baseServings.toDouble()
    val parsed = parseNumericQuantity(trimmed) ?: return trimmed
    val scaled = parsed * factor

    return formatCleanNumber(scaled)
}

private fun parseNumericQuantity(input: String): Double? {
    val normalized = input.replace(',', '.').trim()
    if (normalized.contains('/')) {
        val parts = normalized.split('/')
        if (parts.size == 2) {
            val num = parts[0].trim().toDoubleOrNull()
            val den = parts[1].trim().toDoubleOrNull()
            if (num != null && den != null && den != 0.0) {
                return num / den
            }
        }
        return null
    }
    return normalized.toDoubleOrNull()
}

private fun formatCleanNumber(value: Double): String {
    val roundedInt = value.roundToInt()
    if (abs(value - roundedInt) < 0.03) return roundedInt.toString()
    val roundedHalf = (value * 2).roundToInt() / 2.0
    if (abs(value - roundedHalf) < 0.04) {
        return String.format(Locale.ITALY, "%.1f", roundedHalf)
    }
    val oneDecimal = (value * 10).roundToInt() / 10.0
    return if (abs(oneDecimal - oneDecimal.roundToInt()) < 0.01) {
        oneDecimal.roundToInt().toString()
    } else {
        String.format(Locale.ITALY, "%.1f", oneDecimal)
    }
}

/**
 * Attempts to detect a cooking duration mentioned inside a step's Italian text
 * (e.g., "cuoci per 25 minuti", "lascia riposare 1 ora").
 */
fun detectMinutesInInstruction(instruction: String): Int {
    val lower = instruction.lowercase(Locale.ITALY)
    val hourRegex = Regex("""(\d+)\s*(?:ore|ora|h\b)""")
    val minRegex = Regex("""(\d+)\s*(?:minuti|minuto|min\.?\b)""")
    val hours = hourRegex.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val mins = minRegex.find(lower)?.groupValues?.getOrNull(1)?.toIntOrNull() ?: 0
    val total = hours * 60 + mins
    return if (total in 1..720) total else 0
}

fun buildShareText(recipe: Recipe, displayServings: Int = recipe.servings): String = buildString {
    appendLine(recipe.title)
    appendLine("${recipe.category.label} • ${recipe.difficulty.label} • ${recipe.cookingMethod.label}")
    if (recipe.temperature.isNotBlank()) appendLine("Temperatura: ${recipe.temperature}")
    val meta = mutableListOf<String>()
    if (recipe.prepMinutes > 0) meta += "Prep: ${formatDuration(recipe.prepMinutes)}"
    if (recipe.cookMinutes > 0) meta += "Cottura: ${formatDuration(recipe.cookMinutes)}"
    if (recipe.restMinutes > 0) meta += "Riposo: ${formatDuration(recipe.restMinutes)}"
    if (meta.isNotEmpty()) appendLine(meta.joinToString(" | "))
    appendLine("Porzioni: $displayServings")
    if (recipe.description.isNotBlank()) {
        appendLine()
        appendLine(recipe.description)
    }
    if (recipe.ingredients.isNotEmpty()) {
        appendLine()
        appendLine("Ingredienti:")
        recipe.ingredients.forEach { ing ->
            val qty = formatScaledQuantity(ing.quantity, recipe.servings, displayServings)
            val prefix = listOf(qty, ing.unit).filter { it.isNotBlank() }.joinToString(" ")
            val line = if (prefix.isNotBlank()) "• $prefix ${ing.name}" else "• ${ing.name}"
            appendLine(line)
        }
    }
    if (recipe.steps.isNotEmpty()) {
        appendLine()
        appendLine("Procedimento:")
        recipe.steps.forEachIndexed { index, step ->
            appendLine("${index + 1}. ${step.instruction}")
        }
    }
    if (recipe.notes.isNotBlank()) {
        appendLine()
        appendLine("Note:")
        appendLine(recipe.notes)
    }
}.trimEnd()
