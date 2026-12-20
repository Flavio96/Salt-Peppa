package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        RecipeEntity::class,
        IngredientEntity::class,
        StepEntity::class,
    ],
    version = 1,
    exportSchema = false,
)
abstract class RicettarioDatabase : RoomDatabase() {
    abstract fun recipeDao(): RecipeDao

    companion object {
        @Volatile
        private var instance: RicettarioDatabase? = null

        fun getInstance(context: Context): RicettarioDatabase =
            instance ?: synchronized(this) {
                instance ?: Room.databaseBuilder(
                    context.applicationContext,
                    RicettarioDatabase::class.java,
                    "ricettario.db",
                ).build().also { instance = it }
            }
    }
}
