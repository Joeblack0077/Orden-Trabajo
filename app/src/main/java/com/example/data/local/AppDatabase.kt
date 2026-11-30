package com.example.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase
import androidx.sqlite.db.SupportSQLiteDatabase
import com.example.data.model.User
import com.example.data.model.UserSequenceCounter
import com.example.data.model.WorkOrder
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

@Database(
    entities = [
        User::class,
        UserSequenceCounter::class,
        WorkOrder::class
    ],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {
    abstract fun userDao(): UserDao
    abstract fun userSequenceDao(): UserSequenceDao
    abstract fun workOrderDao(): WorkOrderDao

    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        private val MIGRATION_2_3 = object : androidx.room.migration.Migration(2, 3) {
            override fun migrate(db: SupportSQLiteDatabase) {
                db.execSQL("ALTER TABLE work_orders ADD COLUMN province TEXT NOT NULL DEFAULT ''")
            }
        }

        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                val instance = Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "sta_work_orders.db"
                )
                    .addMigrations(MIGRATION_2_3)
                    .fallbackToDestructiveMigration()
                    .addCallback(object : Callback() {
                        override fun onCreate(db: SupportSQLiteDatabase) {
                            super.onCreate(db)
                            // Prepopulate default accounts in background
                            CoroutineScope(Dispatchers.IO).launch {
                                val database = getInstance(context)
                                prepopulate(database)
                            }
                        }
                    })
                    .build()
                INSTANCE = instance
                instance
            }
        }

        suspend fun prepopulate(db: AppDatabase) {
            val userDao = db.userDao()
            if (userDao.getUserCount() == 0) {
                // Technician account
                val techId = userDao.insertUser(
                    User(
                        email = "mecanico@sta.pe",
                        passwordHash = "sta123",
                        fullName = "Carlos Mendoza Ramos",
                        dni = "45892134",
                        role = "MECANICO",
                        seriesPrefix = "020",
                        staName = "SERVICIO TÉCNICO AUTORIZADO (STA)"
                    )
                )
                // Supervisor account
                userDao.insertUser(
                    User(
                        email = "supervisor@sta.pe",
                        passwordHash = "admin123",
                        fullName = "Ing. Roberto Alarcón",
                        dni = "10984321",
                        role = "SUPERVISOR",
                        seriesPrefix = "020",
                        staName = "SUPERVISIÓN STA PERÚ"
                    )
                )
                // Initialize technician sequence counter starting at 0 so first order is 000001
                db.userSequenceDao().saveCounter(
                    UserSequenceCounter(
                        userId = techId,
                        seriesPrefix = "001",
                        lastAssignedNumber = 0 // Next will be 1 -> 000001
                    )
                )
            }
        }
    }
}
