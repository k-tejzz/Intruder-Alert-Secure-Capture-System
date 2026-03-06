package com.example.project_sec

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.Query

@Dao
interface IntruderDao {

    @Insert
    suspend fun insert(photo: IntruderPhoto)

    @Query("SELECT * FROM intruder_photos ORDER BY id DESC")
    suspend fun getAllPhotos(): List<IntruderPhoto>

}