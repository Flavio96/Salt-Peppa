package com.example.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Base64
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class BackupImportSummary(
    val importedCount: Int,
    val skippedDuplicates: Int,
)

object RecipeBackupManager {
    private const val BACKUP_FORMAT = "ricettario_backup"
    private const val BACKUP_VERSION = 1
    private const val PREFS_NAME = "ricettario_prefs"
    private const val KEY_LAST_BACKUP_MS = "last_backup_ms"
    private const val MAX_PHOTO_DIMENSION = 1024
    private const val PHOTO_JPEG_QUALITY = 75

    fun suggestedFileName(): String {
        val stamp = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        return "ricettario_backup_$stamp.json"
    }

    fun getLastBackupTimestamp(context: Context): Long {
        return context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .getLong(KEY_LAST_BACKUP_MS, 0L)
    }

    private fun recordLastBackupTimestamp(context: Context, timestamp: Long = System.currentTimeMillis()) {
        context.applicationContext
            .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
            .edit()
            .putLong(KEY_LAST_BACKUP_MS, timestamp)
            .apply()
    }

    suspend fun exportToUri(
        context: Context,
        recipes: List<Recipe>,
        targetUri: Uri,
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            val json = buildBackupJson(recipes)
            val bytes = json.toByteArray(Charsets.UTF_8)
            context.contentResolver.openOutputStream(targetUri)?.use { output ->
                output.write(bytes)
                output.flush()
            } ?: return@withContext Result.failure(IllegalStateException("Impossibile aprire il file di destinazione."))
            recordLastBackupTimestamp(context)
            Result.success(recipes.size)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun exportToShareFile(
        context: Context,
        recipes: List<Recipe>,
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val backupsDir = File(context.cacheDir, "backups").apply {
                mkdirs()
                listFiles()?.forEach { old -> if (old.isFile) old.delete() }
            }
            val outFile = File(backupsDir, suggestedFileName())
            val json = buildBackupJson(recipes)
            FileOutputStream(outFile).use { output ->
                output.write(json.toByteArray(Charsets.UTF_8))
                output.flush()
            }
            recordLastBackupTimestamp(context)
            Result.success(outFile)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun importFromUri(
        context: Context,
        sourceUri: Uri,
        existingRecipes: List<Recipe>,
        skipDuplicates: Boolean,
        repository: RecipeRepository,
    ): Result<BackupImportSummary> = withContext(Dispatchers.IO) {
        try {
            val rawJson = context.contentResolver.openInputStream(sourceUri)?.bufferedReader(Charsets.UTF_8)?.use {
                it.readText()
            } ?: return@withContext Result.failure(IllegalStateException("Impossibile leggere il file selezionato."))

            val root = JSONObject(rawJson)
            val recipesArray = root.optJSONArray("recipes")
                ?: return@withContext Result.failure(IllegalArgumentException("Il file non contiene un backup valido di Ricettario."))

            val existingKeys = existingRecipes.mapTo(mutableSetOf()) { duplicateKey(it) }
            var imported = 0
            var skipped = 0

            for (i in 0 until recipesArray.length()) {
                val obj = recipesArray.optJSONObject(i) ?: continue
                val parsed = parseRecipeJson(context, obj, i) ?: continue
                val key = duplicateKey(parsed)
                if (skipDuplicates && existingKeys.contains(key)) {
                    skipped++
                    continue
                }
                repository.saveRecipe(parsed)
                existingKeys.add(key)
                imported++
            }

            Result.success(BackupImportSummary(importedCount = imported, skippedDuplicates = skipped))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun duplicateKey(recipe: Recipe): String {
        val normTitle = recipe.title.trim().lowercase(Locale.ITALY)
        return "$normTitle|${recipe.ingredients.size}|${recipe.steps.size}"
    }

    private fun buildBackupJson(recipes: List<Recipe>): String {
        val root = JSONObject()
        root.put("format", BACKUP_FORMAT)
        root.put("version", BACKUP_VERSION)
        root.put("exportedAt", System.currentTimeMillis())

        val array = JSONArray()
        recipes.forEach { recipe ->
            val obj = JSONObject().apply {
                put("title", recipe.title)
                put("description", recipe.description)
                put("category", recipe.category.name)
                put("difficulty", recipe.difficulty.name)
                put("cookingMethod", recipe.cookingMethod.name)
                put("temperature", recipe.temperature)
                put("servings", recipe.servings)
                put("prepMinutes", recipe.prepMinutes)
                put("cookMinutes", recipe.cookMinutes)
                put("restMinutes", recipe.restMinutes)
                put("notes", recipe.notes)
                put("favorite", recipe.favorite)
                put("createdAt", recipe.createdAt)
                put("updatedAt", recipe.updatedAt)

                when {
                    recipe.imageUri.startsWith("res://") -> {
                        put("imageRef", recipe.imageUri)
                    }
                    recipe.imageUri.isNotBlank() -> {
                        val encoded = encodePhotoAsBase64(recipe.imageUri)
                        if (encoded != null) {
                            put("imageBase64", encoded)
                        }
                    }
                }

                val ingArray = JSONArray()
                recipe.ingredients.forEach { ing ->
                    ingArray.put(
                        JSONObject().apply {
                            put("name", ing.name)
                            put("quantity", ing.quantity)
                            put("unit", ing.unit)
                        }
                    )
                }
                put("ingredients", ingArray)

                val stepsArray = JSONArray()
                recipe.steps.forEach { step ->
                    stepsArray.put(
                        JSONObject().apply {
                            put("instruction", step.instruction)
                            put("durationMinutes", step.durationMinutes)
                        }
                    )
                }
                put("steps", stepsArray)
            }
            array.put(obj)
        }
        root.put("recipes", array)
        return root.toString(2)
    }

    private fun parseRecipeJson(context: Context, obj: JSONObject, index: Int): Recipe? {
        val title = obj.optString("title", "").trim()
        if (title.isEmpty()) return null

        val imageUri = when {
            obj.has("imageRef") && obj.optString("imageRef").startsWith("res://") -> {
                obj.optString("imageRef")
            }
            obj.has("imageBase64") && obj.optString("imageBase64").isNotBlank() -> {
                decodeBase64PhotoToStorage(context, obj.optString("imageBase64"), index) ?: ""
            }
            else -> ""
        }

        val ingredients = mutableListOf<RecipeIngredient>()
        val ingArray = obj.optJSONArray("ingredients")
        if (ingArray != null) {
            for (j in 0 until ingArray.length()) {
                val ingObj = ingArray.optJSONObject(j) ?: continue
                val name = ingObj.optString("name", "").trim()
                if (name.isEmpty()) continue
                ingredients.add(
                    RecipeIngredient(
                        name = name,
                        quantity = ingObj.optString("quantity", "").trim(),
                        unit = ingObj.optString("unit", "").trim(),
                    )
                )
            }
        }

        val steps = mutableListOf<RecipeStep>()
        val stepsArray = obj.optJSONArray("steps")
        if (stepsArray != null) {
            for (j in 0 until stepsArray.length()) {
                val stepObj = stepsArray.optJSONObject(j) ?: continue
                val instruction = stepObj.optString("instruction", "").trim()
                if (instruction.isEmpty()) continue
                val duration = stepObj.optInt("durationMinutes", 0).coerceAtLeast(0)
                steps.add(RecipeStep(instruction = instruction, durationMinutes = duration))
            }
        }

        val now = System.currentTimeMillis()
        return Recipe(
            id = 0L,
            title = title,
            description = obj.optString("description", "").trim(),
            category = RecipeCategory.fromName(obj.optString("category", RecipeCategory.PRIMO.name)),
            difficulty = RecipeDifficulty.fromName(obj.optString("difficulty", RecipeDifficulty.FACILE.name)),
            cookingMethod = CookingMethod.fromName(obj.optString("cookingMethod", CookingMethod.FORNELLI.name)),
            temperature = obj.optString("temperature", "").trim(),
            servings = obj.optInt("servings", 4).coerceIn(1, 50),
            prepMinutes = obj.optInt("prepMinutes", 0).coerceAtLeast(0),
            cookMinutes = obj.optInt("cookMinutes", 0).coerceAtLeast(0),
            restMinutes = obj.optInt("restMinutes", 0).coerceAtLeast(0),
            notes = obj.optString("notes", "").trim(),
            imageUri = imageUri,
            favorite = obj.optBoolean("favorite", false),
            ingredients = ingredients,
            steps = steps,
            createdAt = obj.optLong("createdAt", now),
            updatedAt = now,
        )
    }

    private fun encodePhotoAsBase64(path: String): String? {
        return try {
            val file = File(path)
            if (!file.exists()) return null
            val original = BitmapFactory.decodeFile(file.absolutePath) ?: return null
            val maxSide = maxOf(original.width, original.height)
            val scaled = if (maxSide > MAX_PHOTO_DIMENSION) {
                val ratio = MAX_PHOTO_DIMENSION.toFloat() / maxSide.toFloat()
                Bitmap.createScaledBitmap(
                    original,
                    (original.width * ratio).toInt().coerceAtLeast(1),
                    (original.height * ratio).toInt().coerceAtLeast(1),
                    true,
                )
            } else {
                original
            }
            val output = ByteArrayOutputStream()
            scaled.compress(Bitmap.CompressFormat.JPEG, PHOTO_JPEG_QUALITY, output)
            if (scaled !== original) scaled.recycle()
            original.recycle()
            Base64.encodeToString(output.toByteArray(), Base64.NO_WRAP)
        } catch (_: Exception) {
            null
        }
    }

    private fun decodeBase64PhotoToStorage(context: Context, base64: String, index: Int): String? {
        return try {
            val bytes = Base64.decode(base64, Base64.DEFAULT)
            val photosDir = File(context.filesDir, "recipe_photos").apply { mkdirs() }
            val destFile = File(photosDir, "ricetta_imp_${System.currentTimeMillis()}_$index.jpg")
            FileOutputStream(destFile).use { it.write(bytes) }
            destFile.absolutePath
        } catch (_: Exception) {
            null
        }
    }
}
