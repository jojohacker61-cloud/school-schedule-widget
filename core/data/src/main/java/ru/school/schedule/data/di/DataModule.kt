package ru.school.schedule.data.di

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.PreferenceDataStoreFactory
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStoreFile
import androidx.room.Room
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import ru.school.schedule.data.datastore.SettingsStore
import ru.school.schedule.data.datastore.WidgetProfileStore
import ru.school.schedule.data.db.BellDao
import ru.school.schedule.data.db.LessonDao
import ru.school.schedule.data.db.SchoolDatabase
import ru.school.schedule.data.db.SubjectDao
import ru.school.schedule.data.repository.BackupRepositoryImpl
import ru.school.schedule.data.repository.CatalogRepositoryImpl
import ru.school.schedule.data.repository.ScheduleRepositoryImpl
import ru.school.schedule.data.repository.SettingsRepositoryImpl
import ru.school.schedule.data.repository.WidgetProfileRepositoryImpl
import ru.school.schedule.domain.repository.BackupRepository
import ru.school.schedule.domain.repository.CatalogRepository
import ru.school.schedule.domain.repository.ScheduleRepository
import ru.school.schedule.domain.repository.SettingsRepository
import ru.school.schedule.domain.repository.WidgetProfileRepository
import javax.inject.Qualifier
import javax.inject.Singleton

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class SettingsDataStore

@Qualifier
@Retention(AnnotationRetention.BINARY)
annotation class WidgetDataStore

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideDatabase(@ApplicationContext context: Context): SchoolDatabase =
        Room.databaseBuilder(context, SchoolDatabase::class.java, SchoolDatabase.NAME)
            .build()

    @Provides
    fun provideSubjectDao(database: SchoolDatabase): SubjectDao = database.subjectDao()

    @Provides
    fun provideLessonDao(database: SchoolDatabase): LessonDao = database.lessonDao()

    @Provides
    fun provideBellDao(database: SchoolDatabase): BellDao = database.bellDao()
}

@Module
@InstallIn(SingletonComponent::class)
object DataStoreModule {

    @Provides
    @Singleton
    fun provideIoScope(): CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    @Provides
    @Singleton
    @SettingsDataStore
    fun provideSettingsDataStore(
        @ApplicationContext context: Context,
        scope: CoroutineScope,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) {
        context.preferencesDataStoreFile("school_settings")
    }

    @Provides
    @Singleton
    @WidgetDataStore
    fun provideWidgetDataStore(
        @ApplicationContext context: Context,
        scope: CoroutineScope,
    ): DataStore<Preferences> = PreferenceDataStoreFactory.create(scope = scope) {
        context.preferencesDataStoreFile("school_widget_profiles")
    }

    @Provides
    @Singleton
    fun provideSettingsStore(@SettingsDataStore store: DataStore<Preferences>): SettingsStore =
        SettingsStore(store)

    @Provides
    @Singleton
    fun provideWidgetProfileStore(@WidgetDataStore store: DataStore<Preferences>): WidgetProfileStore =
        WidgetProfileStore(store)
}

@Module
@InstallIn(SingletonComponent::class)
abstract class RepositoryModule {

    @Binds
    @Singleton
    abstract fun bindScheduleRepository(impl: ScheduleRepositoryImpl): ScheduleRepository

    @Binds
    @Singleton
    abstract fun bindCatalogRepository(impl: CatalogRepositoryImpl): CatalogRepository

    @Binds
    @Singleton
    abstract fun bindSettingsRepository(impl: SettingsRepositoryImpl): SettingsRepository

    @Binds
    @Singleton
    abstract fun bindWidgetProfileRepository(impl: WidgetProfileRepositoryImpl): WidgetProfileRepository

    @Binds
    @Singleton
    abstract fun bindBackupRepository(impl: BackupRepositoryImpl): BackupRepository
}
