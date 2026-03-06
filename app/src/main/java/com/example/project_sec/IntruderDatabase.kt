package com.example.project_sec

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [IntruderPhoto::class],
    version = 1,
    exportSchema = false
)
abstract class IntruderDatabase : RoomDatabase() {

    abstract fun intruderDao(): IntruderDao


    companion object {

        @Volatile
        private var INSTANCE: IntruderDatabase? = null


        fun getDatabase(context: Context): IntruderDatabase {

            return INSTANCE ?: synchronized(this) {

                val instance =
                    Room.databaseBuilder(
                        context.applicationContext,
                        IntruderDatabase::class.java,
                        "intruder_database"
                    )
                        .fallbackToDestructiveMigration()  // ✅ prevents crash on version bump
                        .build()

                INSTANCE = instance

                instance

            }

        }

    }

}