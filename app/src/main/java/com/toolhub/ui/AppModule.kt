package com.toolhub.ui

import com.toolhub.ai.AiBrainService
import com.toolhub.network.GitHubApiService
import com.toolhub.util.TermuxManager
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.scopes.ViewModelScoped
import dagger.hilt.components.SingletonComponent
import jakarta.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

    @Provides
    @Singleton
    fun provideTermuxManager(): TermuxManager = TermuxManager

    @Provides
    @ViewModelScoped
    fun provideAiBrainService(
        gitHubApiService: GitHubApiService
    ): AiBrainService = AiBrainService(gitHubApiService)
}