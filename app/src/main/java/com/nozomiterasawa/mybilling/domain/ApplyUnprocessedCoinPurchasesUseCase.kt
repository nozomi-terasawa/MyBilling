// module: app
// file: ApplyUnprocessedCoinPurchasesUseCase.kt
package com.nozomiterasawa.mybilling.domain

import android.util.Log
import com.nozomiterasawa.mybilling.billing.BillingException
import com.nozomiterasawa.mybilling.data.CoinRepository
import javax.inject.Inject

/**
 * Google Play に残っている未処理の購入（支払い済みで、まだ消費していないもの）を拾って、コインの付与と消費を行う。
 * アプリ復帰時に呼ぶ。購入直後にアプリが終了した購入や、保留中の支払いがアプリの外で完了した購入を拾うため。
 * ankara-Android の ApplyUnprocessedPaidPlanSubscriptionPurchasesUseCase（Draft の PR 11958）と同じ形にしている。
 */
class ApplyUnprocessedCoinPurchasesUseCase @Inject constructor(
  private val coinRepository: CoinRepository,
) {

  suspend operator fun invoke() {
    if (!coinRepository.connect()) {
      // Google Play が使えない端末では復帰のたびに失敗するので、エラーではなく警告にとどめる
      Log.w(TAG, "billing setup failed")
      return
    }
    try {
      coinRepository.processUnhandledPurchases()
    } catch (e: BillingException) {
      Log.w(TAG, "failed to process unhandled purchases", e)
    }
  }

  private companion object {
    const val TAG = "ApplyUnprocessedCoin"
  }
}
