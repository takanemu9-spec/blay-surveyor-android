package com.blay.surveyor.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [ProjectEntity::class],
    version = 1,
    exportSchema = false
)
abstract class SurveyDatabase : RoomDatabase() {
    abstract fun projectDao(): ProjectDao

    companion object {
        @Volatile private var INSTANCE: SurveyDatabase? = null

        fun getInstance(context: Context): SurveyDatabase =
            INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    SurveyDatabase::class.java,
                    "blay_surveyor.db"
                ).build().also { INSTANCE = it }
            }
    }
}
