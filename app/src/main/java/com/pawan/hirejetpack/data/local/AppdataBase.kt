package com.pawan.hirejetpack.data.local

import android.content.Context
import androidx.room.Database
import androidx.room.Room
import androidx.room.RoomDatabase

/**
 * The Room database that stores bookmarks and job applications on the device.
 *
 * When Room finds a schema version with no migration path, the configured
 * destructive fallback recreates the database, so previously stored rows are lost.
 *
 * Staff note: [INSTANCE] + double-checked-locking [getInstance] is the
 * classic manual singleton pattern for "build this expensive object
 * exactly once, hand out the same instance to everyone." This is EXACTLY
 * what Hilt's `@Provides @Singleton` annotation generates for you — if
 * this app added Hilt, this companion object would collapse into:
 *
 * ```
 * @Module
 * @InstallIn(SingletonComponent::class)
 * object DatabaseModule {
 *     @Provides
 *     @Singleton
 *     fun provideDatabase(@ApplicationContext context: Context): AppDatabase =
 *         Room.databaseBuilder(context, AppDatabase::class.java, "hirejetpack.db").build()
 * }
 * ```
 *
 * Being able to point at this class and say "this IS what @Provides
 * @Singleton does, written by hand" is a much stronger interview answer
 * than reciting the annotation's definition.
 */
@Database(
    entities = [BookmarkEntity::class, ApplicationEntity::class],
    version = 3,
    exportSchema = false
)
abstract class AppDatabase : RoomDatabase() {

    /**
     * Provides the DAO Room generates for reading and writing bookmarks.
     *
     * @return DAO for bookmark table operations.
     */
    abstract fun bookmarkDao(): BookmarkDao

    /**
     * Provides the DAO Room generates for reading and writing applications.
     *
     * @return DAO for application table operations.
     */
    abstract fun applicationDao(): ApplicationDao

    /** Shared-instance creation logic for this database type. */
    companion object {
        @Volatile
        private var INSTANCE: AppDatabase? = null

        /**
         * Returns the process-wide database, creating it on the first request.
         *
         * Synchronization ensures that two threads starting at once still
         * receive the same database instance.
         *
         * @param context Android context used to build the database. The
         * application context is retained so an Activity is not kept alive.
         * @return The shared Room database instance.
         */
        fun getInstance(context: Context): AppDatabase {
            return INSTANCE ?: synchronized(this) {
                INSTANCE ?: Room.databaseBuilder(
                    context.applicationContext,
                    AppDatabase::class.java,
                    "hirejetpack.db"
                )
                    .fallbackToDestructiveMigration()
                    .build()
                    .also { INSTANCE = it }
            }
        }
    }
}