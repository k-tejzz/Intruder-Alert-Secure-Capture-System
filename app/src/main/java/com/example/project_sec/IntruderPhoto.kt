package com.example.project_sec

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "intruder_photos")
data class IntruderPhoto(

    @PrimaryKey(autoGenerate = true)
    val id: Int = 0,

    val filePath: String,

    val timestamp: Long

)