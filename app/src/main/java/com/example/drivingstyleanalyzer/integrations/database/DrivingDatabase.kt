package com.example.drivingstyleanalyzer.integrations.database

import androidx.room.AutoMigration
import androidx.room.Database
import androidx.room.RenameColumn
import androidx.room.RoomDatabase
import androidx.room.migration.AutoMigrationSpec

@Database(
    entities = [SensorRecord::class, ActuatorRecord::class],
    version = 2,
    autoMigrations = [AutoMigration(from = 1, to = 2, spec = DrivingDatabase.Migration1To2::class)]
)
abstract class DrivingDatabase : RoomDatabase() {
    abstract fun sensorDao(): SensorDao

    @RenameColumn(tableName = "sensor_records", fromColumnName = "sensorValue", toColumnName = "y")
    class Migration1To2 : AutoMigrationSpec

    companion object {
        const val NAME = "driving_history.db"
    }
}
