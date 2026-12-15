// module: app
// file: MyBillingApplication.kt
package com.nozomiterasawa.mybilling

import android.app.Application
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.ProcessLifecycleOwner
import com.nozomiterasawa.mybilling.di.AppGlobalScope
import com.nozomiterasawa.mybilling.domain.ApplyUnprocessedCoinPurchasesUseCase
import dagger.hilt.android.HiltAndroidApp
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltAndroidApp
class MyBillingApplication : Application(), LifecycleEventObserver {

  @Inject
  @AppGlobalScope
  lateinit var appGlobalScope: CoroutineScope

  @Inject
  lateinit var applyUnprocessedCoinPurchases: ApplyUnprocessedCoinPurchasesUseCase

  override fun onCreate() {
    super.onCreate()
    ProcessLifecycleOwner.get().lifecycle.addObserver(this)
  }

  /**
   * ProcessLifecycleOwner での状態変化（アプリ全体としての状態変化）を受け取る。ankara-Android の AmebaApplication と同じ。
   * 画面を移動しただけ・購入画面から戻っただけでは ON_RESUME は来ない。アプリが裏から前に戻ったときに来る
   */
  override fun onStateChanged(source: LifecycleOwner, event: Lifecycle.Event) {
    if (event == Lifecycle.Event.ON_RESUME) {
      appGlobalScope.launch { applyUnprocessedCoinPurchases() }
    }
  }
}
