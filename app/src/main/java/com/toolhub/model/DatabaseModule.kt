package com.toolhub.model

import android.content.Context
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
    fun provideDatabase(@ApplicationContext context: Context): ToolHubDatabase {
        return ToolHubDatabase.getDatabase(context)
    }

    @Provides
    @Singleton
    fun provideToolDao(database: ToolHubDatabase): ToolDao {
        return database.toolDao()
    }

    @Provides
    @Singleton
    fun provideChatMessageDao(database: ToolHubDatabase): ChatMessageDao {
        return database.chatMessageDao()
    }
}