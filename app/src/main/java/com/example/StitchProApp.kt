package com.example

import android.app.Application
import com.example.data.backup.BackupManager
import com.example.data.local.StitchProDatabase
import com.example.data.preferences.UserPreferencesRepository
import com.example.data.repository.StitchProRepository
import com.example.data.storage.LocalImageStorage
import com.example.notifications.DeliveryReminderManager

class StitchProApp : Application() {
    lateinit var database: StitchProDatabase
        private set
    lateinit var preferencesRepository: UserPreferencesRepository
        private set
    lateinit var imageStorage: LocalImageStorage
        private set
    lateinit var repository: StitchProRepository
        private set
    lateinit var backupManager: BackupManager
        private set

    override fun onCreate() {
        super.onCreate()
        database = StitchProDatabase.getInstance(this)
        preferencesRepository = UserPreferencesRepository(this)
        imageStorage = LocalImageStorage(this)
        repository = StitchProRepository(database)
        backupManager = BackupManager(this, database, preferencesRepository, imageStorage)
        DeliveryReminderManager.ensureChannel(this)
    }
}
