// module: app
// file: CoinRepositoryImpl.kt
package com.nozomiterasawa.mybilling.data

import android.app.Activity
import android.util.Log
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.nozomiterasawa.mybilling.billing.MyBillingClient
import com.nozomiterasawa.mybilling.billing.MyBillingClientStatus
import com.nozomiterasawa.mybilling.billing.PurchaseStatus
import kotlinx.coroutines.CoroutineStart
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.filterNot
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.mapNotNull
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CoinRepositoryImpl @Inject constructor(
  private val billingClient: MyBillingClient,
  private val dataStore: DataStore<Preferences>,
) : CoinRepository {

  // 購入直後は、購入結果を受けた処理とアプリ復帰時の処理が同じ購入で同時に走る。
  // 付与と消費を 1 件ずつ順に行い、同じ購入を二重に消費しないようにする
  private val purchaseMutex = Mutex()

  // このプロセスで消費が済んだ購入。消費済みの購入をもう一度消費するとエラーになるため
  private val consumedPurchaseTokens = mutableSetOf<String>()

  // launchBillingFlow には ProductDetails そのものが要るので、取得したものを持っておく
  private val productDetailsCache = mutableMapOf<String, ProductDetails>()

  override val coinBalance: Flow<Int> = dataStore.data.map { it[KEY_BALANCE] ?: 0 }

  override val isAutoConsumeEnabled: Flow<Boolean> =
    dataStore.data.map { it[KEY_AUTO_CONSUME] ?: true }

  override suspend fun setAutoConsumeEnabled(enabled: Boolean) {
    dataStore.edit { it[KEY_AUTO_CONSUME] = enabled }
  }

  override val purchaseResult: Flow<CoinPurchaseResult> =
    billingClient.purchaseStatus.mapNotNull { status ->
      when (status) {
        is PurchaseStatus.Updated -> handlePurchases(status.purchases)
        PurchaseStatus.UserCanceled -> CoinPurchaseResult.Canceled
        // 消費し忘れの購入が残っている。拾い直して消費すれば次から買える
        PurchaseStatus.ItemAlreadyOwned -> {
          processUnhandledPurchases()
          CoinPurchaseResult.Failed
        }
        is PurchaseStatus.Failed -> CoinPurchaseResult.Failed
      }
    }

  // 画面の初期表示とアプリ復帰時の処理から同時に呼ばれるので、接続処理を重ねない
  private val connectMutex = Mutex()

  override suspend fun connect(): Boolean = connectMutex.withLock {
    Log.d(TAG, "connect: isReady=${billingClient.isReady}")
    if (billingClient.isReady) return@withLock true
    coroutineScope {
      // startConnection の結果を取りこぼさないよう、先に購読を始めておく
      val status = async(start = CoroutineStart.UNDISPATCHED) {
        billingClient.billingClientStatus
          .filterNot { it is MyBillingClientStatus.ServiceDisconnected }
          .first()
      }
      billingClient.startConnection()
      val result = status.await()
      Log.d(TAG, "connect: result=$result")
      result is MyBillingClientStatus.SetupSuccess
    }
  }

  override suspend fun getCoinProducts(): List<CoinProduct> {
    val detailsList = billingClient.queryProductDetails(
      productIdList = CoinProductDefinition.entries.map { it.productId },
      productType = BillingClient.ProductType.INAPP,
    )
    detailsList.forEach { productDetailsCache[it.productId] = it }
    return detailsList.mapNotNull { details ->
      val definition = CoinProductDefinition.findByProductId(details.productId)
        ?: return@mapNotNull null
      CoinProduct(
        productId = details.productId,
        name = details.name,
        coinAmount = definition.coinAmount,
        formattedPrice = details.oneTimePurchaseOfferDetails?.formattedPrice.orEmpty(),
      )
    }.sortedBy { it.coinAmount }
  }

  override suspend fun purchase(activity: Activity, productId: String) {
    val details = productDetailsCache[productId]
      ?: error("ProductDetails not loaded: $productId")
    billingClient.launchBillingFlow(activity, details)
  }

  override suspend fun processUnhandledPurchases() {
    // 照会も順番待ちの中で行う。購入直後の処理が先に消費を終えていれば、ここでは空で返ってくる
    purchaseMutex.withLock {
      // 消費型は消費するまで queryPurchases に残る
      val purchases = billingClient.queryPurchases(BillingClient.ProductType.INAPP)
      handlePurchasesLocked(purchases)
    }
  }

  /**
   * 購入を「付与 → 消費」の順で処理する。
   * 本番ではこの間にサーバーでの購入検証が入る（このアプリには BE が無いので省略）
   */
  private suspend fun handlePurchases(purchases: List<Purchase>): CoinPurchaseResult? =
    purchaseMutex.withLock { handlePurchasesLocked(purchases) }

  // purchaseMutex を持った状態で呼ぶ
  private suspend fun handlePurchasesLocked(purchases: List<Purchase>): CoinPurchaseResult? {
    var result: CoinPurchaseResult? = null
    val autoConsume = isAutoConsumeEnabled.first()
    purchases.forEach { purchase ->
      when (purchase.purchaseState) {
        Purchase.PurchaseState.PURCHASED -> {
          val coins = grantOnce(purchase)
          // アプリ復帰時の処理が先に同じ購入を消費していたら、もう一度は消費しない
          if (!autoConsume) {
            Log.d(TAG, "auto consume disabled: skip consume ${purchase.products}")
          } else if (purchase.purchaseToken !in consumedPurchaseTokens) {
            // 消費に失敗しても、次の processUnhandledPurchases で再度消費される。
            // 付与済みの記録があるので二重には付与されない
            runCatching { billingClient.consumePurchase(purchase) }
              .onSuccess { consumedPurchaseTokens += purchase.purchaseToken }
              .onFailure { Log.e(TAG, "consume failed", it) }
          }
          result = CoinPurchaseResult.Granted(coins)
        }
        // 支払い待ち。付与も消費もしない。支払いが済むと PURCHASED になって届く
        Purchase.PurchaseState.PENDING -> result = CoinPurchaseResult.Pending
        else -> Unit
      }
    }
    return result
  }

  /**
   * 同じ購入（purchaseToken）に二重にコインを付与しないよう、付与済みのトークンを残高と同じ edit で記録する。
   * 消費が終わる前にアプリが落ちると、同じ購入が queryPurchases で再び返ってくるため
   */
  private suspend fun grantOnce(purchase: Purchase): Int {
    val coins = purchase.products.sumOf { productId ->
      CoinProductDefinition.findByProductId(productId)?.coinAmount ?: 0
    } * purchase.quantity
    dataStore.edit { prefs ->
      val granted = prefs[KEY_GRANTED_TOKENS].orEmpty()
      if (purchase.purchaseToken in granted) return@edit
      prefs[KEY_BALANCE] = (prefs[KEY_BALANCE] ?: 0) + coins
      prefs[KEY_GRANTED_TOKENS] = granted + purchase.purchaseToken
    }
    return coins
  }

  private companion object {
    const val TAG = "CoinRepository"
    val KEY_BALANCE = intPreferencesKey("coin_balance")
    val KEY_GRANTED_TOKENS = stringSetPreferencesKey("granted_purchase_tokens")
    val KEY_AUTO_CONSUME = booleanPreferencesKey("auto_consume")
  }
}
