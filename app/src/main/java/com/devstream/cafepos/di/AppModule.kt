package com.devstream.cafepos.di

import com.devsstream.terminal.LegacyCardTerminal
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object AppModule {
    @Provides
    @Singleton
    fun cardTerminal() = LegacyCardTerminal()
}
