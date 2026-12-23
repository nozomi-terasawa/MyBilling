// module: app
// file: CoinRepository.kt
package com.nozomiterasawa.mybilling.data

import android.app.Activity
import kotlinx.coroutines.flow.Flow

interface CoinRepository {
  val coinBalance: Flow<Int>

  // 購入フローの結果。付与と消費まで済ませてから流す
  val purchaseResult: Flow<CoinPurchaseResult>

  // 接続できたら true
  suspend fun connect(): Boolean

  suspend fun getCoinProducts(): List<CoinProduct>

  suspend fun purchase(activity: Activity, productId: String)

  // 取りこぼした購入（アプリが落ちた・保留が完了した等）を拾って付与・消費する
  suspend fun processUnhandledPurchases()

  // 検証用。false の間は付与だけして消費しない（消費前の払い戻しなどを試すため）
  val isAutoConsumeEnabled: Flow<Boolean>

  suspend fun setAutoConsumeEnabled(enabled: Boolean)
}
