package com.example.data

import android.content.Context
import android.net.Uri
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileOutputStream

class RecipeRepository(private val recipeDao: RecipeDao) {
    val allRecipes: Flow<List<Recipe>> =
        recipeDao.observeAllRecipes().map { list -> list.map { it.toDomain() } }

    fun observeRecipe(id: Long): Flow<Recipe?> =
        recipeDao.observeRecipeById(id).map { it?.toDomain() }

    suspend fun getRecipe(id: Long): Recipe? =
        recipeDao.getRecipeById(id)?.toDomain()

    suspend fun saveRecipe(recipe: Recipe): Long =
        recipeDao.saveFullRecipe(
            recipe = recipe.toEntity(),
            ingredients = recipe.ingredients,
            steps = recipe.steps,
        )

    suspend fun toggleFavorite(id: Long, favorite: Boolean) {
        recipeDao.setFavorite(id, favorite, System.currentTimeMillis())
    }

    suspend fun deleteRecipe(id: Long) {
        recipeDao.deleteRecipeById(id)
    }

    /**
     * Inserts two authentic Italian starter recipes ONLY when explicitly requested by the user
     * from the empty state button. Uses bundled drawable identifiers (`res://img_sample_*`).
     */
    suspend fun insertSampleRecipes() {
        val now = System.currentTimeMillis()
        val tagliatelle = Recipe(
            title = "Tagliatelle al ragù della domenica",
            description = "Un classico ragù lento, profumato di sedano, carota, vino rosso e alloro, ideale per le tagliatelle all'uovo.",
            category = RecipeCategory.PRIMO,
            difficulty = RecipeDifficulty.MEDIA,
            cookingMethod = CookingMethod.FORNELLI,
            temperature = "Fiamma dolce",
            servings = 4,
            prepMinutes = 25,
            cookMinutes = 120,
            restMinutes = 10,
            notes = "Il giorno dopo è ancora più buono. Si conserva in frigo fino a 3 giorni in un contenitore ermetico.",
            imageUri = "res://img_sample_pasta",
            favorite = true,
            ingredients = listOf(
                RecipeIngredient(name = "Tagliatelle all'uovo", quantity = "360", unit = "g"),
                RecipeIngredient(name = "Macinato misto (manzo e maiale)", quantity = "400", unit = "g"),
                RecipeIngredient(name = "Passata di pomodoro", quantity = "500", unit = "ml"),
                RecipeIngredient(name = "Carota, sedano e cipolla (soffritto)", quantity = "150", unit = "g"),
                RecipeIngredient(name = "Vino rosso corposo", quantity = "100", unit = "ml"),
                RecipeIngredient(name = "Olio extravergine d'oliva", quantity = "3", unit = "cucchiai"),
                RecipeIngredient(name = "Parmigiano Reggiano grattugiato", quantity = "60", unit = "g"),
                RecipeIngredient(name = "Sale fino e pepe nero", quantity = "", unit = "q.b."),
            ),
            steps = listOf(
                RecipeStep(
                    instruction = "Trita finemente carota, sedano e cipolla e falli appassire dolcemente in casseruola con l'olio extravergine per 8 minuti.",
                    durationMinutes = 8,
                ),
                RecipeStep(
                    instruction = "Alza la fiamma, aggiungi la carne macinata sgranandola bene con un cucchiaio di legno e lasciala rosolare per 6 minuti.",
                    durationMinutes = 6,
                ),
                RecipeStep(
                    instruction = "Sfuma con il vino rosso e fai evaporare completamente la parte alcolica mescolando.",
                    durationMinutes = 3,
                ),
                RecipeStep(
                    instruction = "Versa la passata di pomodoro, regola di sale e pepe, copri parzialmente e cuoci a fiamma bassissima per 2 ore mescolando ogni tanto.",
                    durationMinutes = 120,
                ),
                RecipeStep(
                    instruction = "Cuoci le tagliatelle in abbondante acqua salata, scolale al dente e mantecale con il ragù e il Parmigiano.",
                    durationMinutes = 5,
                ),
            ),
            createdAt = now,
            updatedAt = now,
        )

        val focaccia = Recipe(
            title = "Focaccia croccante al rosmarino",
            description = "Soffice all'interno e dorata in superficie con salamoia all'olio extravergine, aghi di rosmarino e sale grosso in fiocchi.",
            category = RecipeCategory.LIEVITATO,
            difficulty = RecipeDifficulty.FACILE,
            cookingMethod = CookingMethod.FORNO,
            temperature = "220°C statico",
            servings = 6,
            prepMinutes = 20,
            cookMinutes = 25,
            restMinutes = 120,
            notes = "Per una crosta ancora più croccante, pennella l'emulsione appena prima di infornare e lascia intiepidire su una gratella.",
            imageUri = "res://img_sample_focaccia",
            favorite = false,
            ingredients = listOf(
                RecipeIngredient(name = "Farina tipo 0", quantity = "500", unit = "g"),
                RecipeIngredient(name = "Acqua tiepida", quantity = "350", unit = "ml"),
                RecipeIngredient(name = "Lievito di birra fresco", quantity = "7", unit = "g"),
                RecipeIngredient(name = "Olio extravergine d'oliva", quantity = "50", unit = "ml"),
                RecipeIngredient(name = "Sale fino", quantity = "10", unit = "g"),
                RecipeIngredient(name = "Rosmarino fresco", quantity = "2", unit = "rametti"),
                RecipeIngredient(name = "Sale grosso in fiocchi", quantity = "", unit = "q.b."),
            ),
            steps = listOf(
                RecipeStep(
                    instruction = "Sciogli il lievito nell'acqua tiepida, poi unisci farina, 20 ml di olio e sale lavorando l'impasto finché risulta omogeneo.",
                ),
                RecipeStep(
                    instruction = "Copri la ciotola con pellicola o un panno umido e lascia lievitare al caldo per 90 minuti finché raddoppia di volume.",
                    durationMinutes = 90,
                ),
                RecipeStep(
                    instruction = "Stendi delicatamente l'impasto in una teglia ben oliata, copri e lascia riposare altri 30 minuti.",
                    durationMinutes = 30,
                ),
                RecipeStep(
                    instruction = "Crea le tipiche fossette con le dita, versa una salamoia di acqua e olio, aggiungi rosmarino e sale in fiocchi.",
                ),
                RecipeStep(
                    instruction = "Cuoci in forno statico già caldo a 220°C per 25 minuti fino a ottenere una bella doratura uniforme.",
                    durationMinutes = 25,
                ),
            ),
            createdAt = now - 1000L,
            updatedAt = now - 1000L,
        )

        saveRecipe(tagliatelle)
        saveRecipe(focaccia)
    }

    /**
     * Copies a photo picked from Android Photo Picker into private app storage so the recipe
     * keeps displaying it reliably across restarts without requiring storage permissions.
     */
    suspend fun copyPhotoToInternalStorage(context: Context, sourceUri: Uri): String? =
        withContext(Dispatchers.IO) {
            try {
                val photosDir = File(context.filesDir, "recipe_photos").apply { mkdirs() }
                val destFile = File(photosDir, "ricetta_${System.currentTimeMillis()}.jpg")
                context.contentResolver.openInputStream(sourceUri)?.use { input ->
                    FileOutputStream(destFile).use { output ->
                        input.copyTo(output)
                    }
                } ?: return@withContext null
                destFile.absolutePath
            } catch (_: Exception) {
                null
            }
        }
}
