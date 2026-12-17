// module: app
// file: DataModule.kt
package com.nozomiterasawa.mybilling.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.preferencesDataStore
import dagger.Binds
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

private val Context.coinDataStore: DataStore<Preferences> by preferencesDataStore(name = "coin")

@Module
@InstallIn(SingletonComponent::class)
interface DataModule {
  @Binds
  fun bindCoinRepository(impl: CoinRepositoryImpl): CoinRepository

  companion object {
    @Provides
    @Singleton
    fun provideDataStore(@ApplicationContext context: Context): DataStore<Preferences> =
      context.coinDataStore
  }
}
