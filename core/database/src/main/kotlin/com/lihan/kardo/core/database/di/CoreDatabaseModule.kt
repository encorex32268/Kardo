package com.lihan.kardo.core.database.di

import androidx.room.Room
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase
import com.lihan.kardo.core.database.KardoDatabase
import org.koin.android.ext.koin.androidContext
import org.koin.dsl.module

val MIGRATION_1_2 = object : Migration(1, 2) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE barcodes ADD COLUMN formatKey TEXT DEFAULT NULL")
    }
}

val coreDatabaseModule = module {
    single {
        Room.databaseBuilder(
            androidContext(),
            KardoDatabase::class.java,
            "kardo.db"
        )
            .addMigrations(MIGRATION_1_2)
            .build()
    }
    single { get<KardoDatabase>().barcodeDao() }
}
