// module: app
// file: AppModule.kt
package com.nozomiterasawa.mybilling.di

import android.util.Log
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import kotlinx.coroutines.CoroutineExceptionHandler
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import javax.inject.Qualifier
import javax.inject.Singleton

// ankara-Android の modules/core の AppGlobalScope と同じ。画面に紐づかない、アプリ全体で動かす処理に使う
@Qualifier
@Retention(AnnotationRetention.RUNTIME)
annotation class AppGlobalScope

@Module
@InstallIn(SingletonComponent::class)
object AppModule {

  @Singleton
  @Provides
  @AppGlobalScope
  fun provideAppGlobalScope(): CoroutineScope =
    CoroutineScope(
      SupervisorJob() + Dispatchers.Main + CoroutineExceptionHandler { _, e ->
        Log.e("AppGlobalScope", "GlobalScope Error", e)
      },
    )
}
