package com.example.project_sec

import android.content.Context

class IntruderRepository(context: Context) {

    private val dao = IntruderDatabase.getDatabase(context).intruderDao()

    suspend fun getAllPhotos(): List<IntruderPhoto> {

        return dao.getAllPhotos()

    }

}