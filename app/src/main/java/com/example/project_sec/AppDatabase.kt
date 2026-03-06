package com.example.project_sec

import androidx.room.Database
import androidx.room.RoomDatabase

@Database(

    entities = [IntruderPhoto::class],

    version = 1

)
abstract class AppDatabase : RoomDatabase() {

    abstract fun intruderDao(): IntruderDao

}