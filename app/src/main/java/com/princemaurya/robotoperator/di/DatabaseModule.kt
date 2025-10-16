package com.princemaurya.robotoperator.di

import android.content.Context
import androidx.room.Room
import com.princemaurya.robotoperator.data.AnnotationDao
import com.princemaurya.robotoperator.data.AppDatabase
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object DatabaseModule {

    @Provides
    @Singleton
    fun provideAppDatabase(@ApplicationContext context: Context): AppDatabase {
        return Room.databaseBuilder(
            context,
            AppDatabase::class.java,
            "robot_operator_database"
        )
            // This handles database schema changes automatically during development.
            .fallbackToDestructiveMigration()
            .build()
    }

    @Provides
    fun provideAnnotationDao(appDatabase: AppDatabase): AnnotationDao {
        return appDatabase.annotationDao()
    }
}