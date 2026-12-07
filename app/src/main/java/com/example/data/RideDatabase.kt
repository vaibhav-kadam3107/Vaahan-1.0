package com.example.data

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.room.migration.Migration
import androidx.sqlite.db.SupportSQLiteDatabase

@Database(
    entities = [RideEntity::class, RidePointEntity::class, ParkingSpot::class, ServiceItem::class, FuelEntry::class],
    version = 2,
    exportSchema = false
)
abstract class RideDatabase : RoomDatabase() {
    abstract fun rideDao(): RideDao

    companion object {
        @Volatile
        private var INSTANCE: RideDatabase? = null

        val MIGRATION_1_2 = object : Migration(1, 2) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("CREATE TABLE IF NOT EXISTS parking_spots (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, lat REAL NOT NULL, lon REAL NOT NULL, timestamp INTEGER NOT NULL, accuracy REAL NOT NULL, address TEXT, note TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS service_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL, intervalKm REAL, intervalMonths INTEGER, lastDoneKm REAL NOT NULL, lastDoneDate INTEGER NOT NULL, notes TEXT)")
                db.execSQL("CREATE TABLE IF NOT EXISTS fuel_entries (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, dateTime INTEGER NOT NULL, odometerKm REAL NOT NULL, litres REAL NOT NULL, pricePerLitre REAL NOT NULL, totalCost REAL NOT NULL, fullTank INTEGER NOT NULL, notes TEXT)")
            }
        }

        fun getDatabase(context: Context): RideDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    RideDatabase::class.java,
                    "ride_database"
                )
                    .addMigrations(MIGRATION_1_2)
                    .build()
                INSTANCE = instance
                instance
            }
        }
    }
}
