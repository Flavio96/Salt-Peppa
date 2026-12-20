package com.example.data

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Transaction
import androidx.room.Update
import kotlinx.coroutines.flow.Flow

@Dao
interface RecipeDao {
    @Transaction
    @Query("SELECT * FROM recipes ORDER BY favorite DESC, updatedAt DESC")
    fun observeAllRecipes(): Flow<List<RecipeWithDetails>>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    fun observeRecipeById(id: Long): Flow<RecipeWithDetails?>

    @Transaction
    @Query("SELECT * FROM recipes WHERE id = :id")
    suspend fun getRecipeById(id: Long): RecipeWithDetails?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertRecipe(recipe: RecipeEntity): Long

    @Update
    suspend fun updateRecipe(recipe: RecipeEntity)

    @Query("DELETE FROM ingredients WHERE recipeId = :recipeId")
    suspend fun deleteIngredientsForRecipe(recipeId: Long)

    @Query("DELETE FROM steps WHERE recipeId = :recipeId")
    suspend fun deleteStepsForRecipe(recipeId: Long)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertIngredients(ingredients: List<IngredientEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSteps(steps: List<StepEntity>)

    @Query("UPDATE recipes SET favorite = :favorite, updatedAt = :updatedAt WHERE id = :id")
    suspend fun setFavorite(id: Long, favorite: Boolean, updatedAt: Long)

    @Query("DELETE FROM recipes WHERE id = :id")
    suspend fun deleteRecipeById(id: Long)

    @Query("SELECT COUNT(*) FROM recipes")
    suspend fun countRecipes(): Int

    @Transaction
    suspend fun saveFullRecipe(
        recipe: RecipeEntity,
        ingredients: List<RecipeIngredient>,
        steps: List<RecipeStep>,
    ): Long {
        val recipeId = if (recipe.id == 0L) {
            insertRecipe(recipe)
        } else {
            updateRecipe(recipe)
            deleteIngredientsForRecipe(recipe.id)
            deleteStepsForRecipe(recipe.id)
            recipe.id
        }

        val ingredientEntities = ingredients
            .filter { it.name.isNotBlank() }
            .mapIndexed { index, item ->
                IngredientEntity(
                    recipeId = recipeId,
                    position = index,
                    name = item.name.trim(),
                    quantity = item.quantity.trim(),
                    unit = item.unit.trim(),
                )
            }
        if (ingredientEntities.isNotEmpty()) {
            insertIngredients(ingredientEntities)
        }

        val stepEntities = steps
            .filter { it.instruction.isNotBlank() }
            .mapIndexed { index, step ->
                val duration = if (step.durationMinutes > 0) {
                    step.durationMinutes
                } else {
                    detectMinutesInInstruction(step.instruction)
                }
                StepEntity(
                    recipeId = recipeId,
                    position = index,
                    instruction = step.instruction.trim(),
                    durationMinutes = duration,
                )
            }
        if (stepEntities.isNotEmpty()) {
            insertSteps(stepEntities)
        }

        return recipeId
    }
}
