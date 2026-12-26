package com.example

import android.content.Context
import com.example.data.local.AnchorMathDatabase
import com.example.data.local.UserPreferences
import com.example.data.repository.StudyRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: AnchorMathDatabase = AnchorMathDatabase.getInstance(appContext)
    val preferences: UserPreferences = UserPreferences(appContext)
    val repository: StudyRepository = StudyRepository(
        context = appContext,
        dao = database.anchorMathDao(),
        preferences = preferences
    )
}
