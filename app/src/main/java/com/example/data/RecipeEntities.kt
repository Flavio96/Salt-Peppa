package com.example.data

import androidx.room.Embedded
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey
import androidx.room.Relation

@Entity(tableName = "recipes")
data class RecipeEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val title: String,
    val description: String = "",
    val category: String = RecipeCategory.PRIMO.name,
    val difficulty: String = RecipeDifficulty.FACILE.name,
    val cookingMethod: String = CookingMethod.FORNELLI.name,
    val temperature: String = "",
    val servings: Int = 4,
    val prepMinutes: Int = 0,
    val cookMinutes: Int = 0,
    val restMinutes: Int = 0,
    val notes: String = "",
    val imageUri: String = "",
    val favorite: Boolean = false,
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis(),
)

@Entity(
    tableName = "ingredients",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId")],
)
data class IngredientEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recipeId: Long,
    val position: Int,
    val name: String,
    val quantity: String,
    val unit: String,
)

@Entity(
    tableName = "steps",
    foreignKeys = [
        ForeignKey(
            entity = RecipeEntity::class,
            parentColumns = ["id"],
            childColumns = ["recipeId"],
            onDelete = ForeignKey.CASCADE,
        ),
    ],
    indices = [Index("recipeId")],
)
data class StepEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val recipeId: Long,
    val position: Int,
    val instruction: String,
    val durationMinutes: Int,
)

data class RecipeWithDetails(
    @Embedded val recipe: RecipeEntity,
    @Relation(
        parentColumn = "id",
        entityColumn = "recipeId",
    )
    val ingredients: List<IngredientEntity>,
    @Relation(
        parentColumn = "id",
        entityColumn = "recipeId",
    )
    val steps: List<StepEntity>,
)

fun RecipeWithDetails.toDomain(): Recipe = Recipe(
    id = recipe.id,
    title = recipe.title,
    description = recipe.description,
    category = RecipeCategory.fromName(recipe.category),
    difficulty = RecipeDifficulty.fromName(recipe.difficulty),
    cookingMethod = CookingMethod.fromName(recipe.cookingMethod),
    temperature = recipe.temperature,
    servings = recipe.servings,
    prepMinutes = recipe.prepMinutes,
    cookMinutes = recipe.cookMinutes,
    restMinutes = recipe.restMinutes,
    notes = recipe.notes,
    imageUri = recipe.imageUri,
    favorite = recipe.favorite,
    ingredients = ingredients
        .sortedBy { it.position }
        .map { RecipeIngredient(id = it.id, name = it.name, quantity = it.quantity, unit = it.unit) },
    steps = steps
        .sortedBy { it.position }
        .map {
            RecipeStep(
                id = it.id,
                instruction = it.instruction,
                durationMinutes = it.durationMinutes,
            )
        },
    createdAt = recipe.createdAt,
    updatedAt = recipe.updatedAt,
)

fun Recipe.toEntity(now: Long = System.currentTimeMillis()): RecipeEntity = RecipeEntity(
    id = id,
    title = title.trim(),
    description = description.trim(),
    category = category.name,
    difficulty = difficulty.name,
    cookingMethod = cookingMethod.name,
    temperature = temperature.trim(),
    servings = servings.coerceIn(1, 50),
    prepMinutes = prepMinutes.coerceAtLeast(0),
    cookMinutes = cookMinutes.coerceAtLeast(0),
    restMinutes = restMinutes.coerceAtLeast(0),
    notes = notes.trim(),
    imageUri = imageUri.trim(),
    favorite = favorite,
    createdAt = if (id == 0L) now else createdAt,
    updatedAt = now,
)
