package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

@Database(
    entities = [
        EmailEntity::class,
        ModelTokenEntity::class,
        ModelMetaEntity::class,
        ModelSnapshotEntity::class,
        FeedbackEventEntity::class
    ],
    version = 1,
    exportSchema = false
)
abstract class MailGuardDatabase : RoomDatabase() {
    abstract fun dao(): MailGuardDao

    companion object {
        @Volatile
        private var INSTANCE: MailGuardDatabase? = null

        fun getInstance(context: Context): MailGuardDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    MailGuardDatabase::class.java,
                    "mailguard_ml.db"
                ).fallbackToDestructiveMigration(true)
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}
