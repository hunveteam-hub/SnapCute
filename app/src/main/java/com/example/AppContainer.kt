package com.example

import android.content.Context
import com.example.data.ai.PhotoboothAiRepository
import com.example.data.local.AppDatabase
import com.example.data.local.StripLocalRepository
import com.example.data.media.MediaRenderRepository
import com.example.data.preferences.UserSettingsRepository
import com.example.data.remote.PartyRoomRepository

class AppContainer(context: Context) {
    private val appContext = context.applicationContext
    private val database: AppDatabase by lazy { AppDatabase.getInstance(appContext) }

    val userSettingsRepository: UserSettingsRepository by lazy {
        UserSettingsRepository(appContext)
    }

    val stripLocalRepository: StripLocalRepository by lazy {
        StripLocalRepository(appContext, database.savedStripDao())
    }

    val aiRepository: PhotoboothAiRepository by lazy {
        PhotoboothAiRepository()
    }

    val mediaRenderRepository: MediaRenderRepository by lazy {
        MediaRenderRepository(appContext)
    }

    val partyRoomRepository: PartyRoomRepository by lazy {
        PartyRoomRepository(appContext)
    }
}
