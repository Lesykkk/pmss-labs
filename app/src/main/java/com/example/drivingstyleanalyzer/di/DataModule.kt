package com.example.drivingstyleanalyzer.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.core.handlers.ReplaceFileCorruptionHandler
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.emptyPreferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import com.example.drivingstyleanalyzer.integrations.database.DrivingDatabase
import com.example.drivingstyleanalyzer.integrations.database.SensorDao
import com.example.drivingstyleanalyzer.integrations.database.TelemetryDao
import com.google.firebase.database.FirebaseDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DataModule {
    @Provides
    @Singleton
    fun database(@ApplicationContext context: Context): DrivingDatabase =
        Room.databaseBuilder(context, DrivingDatabase::class.java, DrivingDatabase.NAME).build()

    @Provides
    fun sensorDao(database: DrivingDatabase): SensorDao = database.sensorDao()

    @Provides
    fun telemetryDao(database: DrivingDatabase): TelemetryDao = database.telemetryDao()

    @Provides
    @Singleton
    fun settingsStore(@ApplicationContext context: Context): DataStore<Preferences> =
        PreferenceDataStoreFactory.create(
            corruptionHandler = ReplaceFileCorruptionHandler { emptyPreferences() },
            produceFile = { context.preferencesDataStoreFile("driving_settings") }
        )

    @Provides
    @Singleton
    fun firebaseDatabase(): FirebaseDatabase = FirebaseDatabase.getInstance()
}
