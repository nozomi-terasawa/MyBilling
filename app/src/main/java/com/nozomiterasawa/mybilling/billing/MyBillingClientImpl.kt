// module: app
// file: MyBillingClientImpl.kt
package com.nozomiterasawa.mybilling.billing

import android.app.Activity
import android.app.Application
import android.util.Log
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.BillingClient.BillingResponseCode
import com.android.billingclient.api.BillingClientStateListener
import com.android.billingclient.api.BillingFlowParams
import com.android.billingclient.api.BillingResult
import com.android.billingclient.api.ConsumeParams
import com.android.billingclient.api.PendingPurchasesParams
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import com.android.billingclient.api.PurchasesUpdatedListener
import com.android.billingclient.api.QueryProductDetailsParams
import com.android.billingclient.api.QueryPurchasesParams
import com.android.billingclient.api.consumePurchase
import com.android.billingclient.api.queryPurchasesAsync
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlin.coroutines.resume
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class MyBillingClientImpl @Inject constructor(
  application: Application,
) : MyBillingClient {

  // PBL のリスナーは suspend 関数ではなく、中で emit（受け取られるまで待つ）を呼べない。
  // ankara-Android の AmebaBillingClientImpl と同じく、このスコープで launch してから emit する
  private val job = Job()
  private val scope = CoroutineScope(Dispatchers.Main + job)

  // replay = 0: 前回の接続失敗が再接続のときに流れてこないようにする
  private val _billingClientStatus = MutableSharedFlow<MyBillingClientStatus>()
  override val billingClientStatus: SharedFlow<MyBillingClientStatus> = _billingClientStatus

  // replay = 0: 画面を開き直したときに前回の購入結果がもう一度流れないようにする。
  // 取りこぼした購入は queryPurchases で拾い直すので、ここで再送する必要はない
  private val _purchaseStatus = MutableSharedFlow<PurchaseStatus>()
  override val purchaseStatus: SharedFlow<PurchaseStatus> = _purchaseStatus

  // 購入フローの結果（完了・キャンセルなど）
  // https://developer.android.com/reference/com/android/billingclient/api/PurchasesUpdatedListener
  private val purchasesUpdatedListener =
    PurchasesUpdatedListener { result: BillingResult, purchases: List<Purchase>? ->
      Log.d(
        TAG,
        "onPurchasesUpdated: code=${result.responseCode}, " +
          "purchases=${purchases?.map { "${it.products} state=${it.purchaseState}" }}",
      )
      val status = when (result.responseCode) {
        BillingResponseCode.OK -> PurchaseStatus.Updated(purchases.orEmpty())
        BillingResponseCode.USER_CANCELED -> PurchaseStatus.UserCanceled
        // 消費していない同じ商品がある。消費型では「消費し忘れ」のサイン
        BillingResponseCode.ITEM_ALREADY_OWNED -> PurchaseStatus.ItemAlreadyOwned
        else -> {
          Log.e(TAG, "purchase failed: ${result.responseCode} ${result.debugMessage}")
          PurchaseStatus.Failed(result.responseCode)
        }
      }
      scope.launch { _purchaseStatus.emit(status) }
    }

  // BillingClient の接続状態
  private val billingClientStateListener = object : BillingClientStateListener {
    override fun onBillingSetupFinished(result: BillingResult) {
      Log.d(TAG, "onBillingSetupFinished: code=${result.responseCode}")
      if (result.responseCode == BillingResponseCode.OK) {
        scope.launch { _billingClientStatus.emit(MyBillingClientStatus.SetupSuccess) }
      } else {
        Log.e(TAG, "setup failed: ${result.responseCode} ${result.debugMessage}")
        scope.launch {
          _billingClientStatus.emit(MyBillingClientStatus.FailedToSetup(result.responseCode))
        }
      }
    }

    override fun onBillingServiceDisconnected() {
      Log.d(TAG, "onBillingServiceDisconnected")
      // enableAutoServiceReconnection() により、次に API を呼んだときに PBL が自動で再接続する
      scope.launch { _billingClientStatus.emit(MyBillingClientStatus.ServiceDisconnected) }
    }
  }

  private val billingClient: BillingClient = BillingClient.newBuilder(application)
    .setListener(purchasesUpdatedListener)
    // PBL 7 以降は必須。消費型（一回限りの商品）の保留中の購入を受け付ける
    .enablePendingPurchases(
      PendingPurchasesParams.newBuilder()
        .enableOneTimeProducts()
        .build(),
    )
    // PBL 8 で追加。切断中に API を呼ぶと自動で再接続するので SERVICE_DISCONNECTED を自前で扱わなくてよい
    .enableAutoServiceReconnection()
    .build()

  override fun startConnection() {
    Log.d(TAG, "startConnection: isReady=${billingClient.isReady}")
    if (!billingClient.isReady) {
      billingClient.startConnection(billingClientStateListener)
    }
  }

  override fun endConnection() {
    billingClient.endConnection()
    job.cancel()
  }

  override val isReady: Boolean
    get() = billingClient.isReady

  override suspend fun queryProductDetails(
    productIdList: List<String>,
    productType: String,
  ): List<ProductDetails> {
    val params = QueryProductDetailsParams.newBuilder()
      .setProductList(
        productIdList.map { productId ->
          QueryProductDetailsParams.Product.newBuilder()
            .setProductId(productId)
            .setProductType(productType)
            .build()
        },
      )
      .build()
    Log.d(TAG, "queryProductDetails: start $productIdList isReady=${billingClient.isReady}")
    // PBL 8 以降、取れなかった商品とその理由は unfetchedProductList に入る。
    // ktx の queryProductDetails はこれを返さないので、コールバック版を suspend にして使う
    val (result, queryResult) = suspendCancellableCoroutine { cont ->
      billingClient.queryProductDetailsAsync(params) { result, queryResult ->
        cont.resume(result to queryResult)
      }
    }
    Log.d(
      TAG,
      "queryProductDetails: code=${result.responseCode} ${result.debugMessage}, " +
        "fetched=${queryResult.productDetailsList.map { it.productId }}, " +
        "unfetched=${queryResult.unfetchedProductList.map { "${it.productId}(status=${it.statusCode})" }}",
    )
    if (result.responseCode != BillingResponseCode.OK) {
      throw BillingException.QueryProductDetails(result.responseCode)
    }
    // Play Console に無い ID・未公開の商品は unfetchedProductList に入る（エラーにはならない）
    return queryResult.productDetailsList
  }

  override suspend fun queryPurchases(productType: String): List<Purchase> {
    val result = billingClient.queryPurchasesAsync(
      QueryPurchasesParams.newBuilder().setProductType(productType).build(),
    )
    // 失敗時も空リストが返るので、そのまま返すと「購入なし」と区別できない
    Log.d(
      TAG,
      "queryPurchases: code=${result.billingResult.responseCode}, " +
        "purchases=${result.purchasesList.map { "${it.products} state=${it.purchaseState}" }}",
    )
    if (result.billingResult.responseCode != BillingResponseCode.OK) {
      throw BillingException.QueryPurchases(result.billingResult.responseCode)
    }
    return result.purchasesList
  }

  override suspend fun launchBillingFlow(activity: Activity, productDetails: ProductDetails) {
    val params = BillingFlowParams.newBuilder()
      .setProductDetailsParamsList(
        listOf(
          BillingFlowParams.ProductDetailsParams.newBuilder()
            .setProductDetails(productDetails)
            .build(),
        ),
      )
      .build()
    // 結果は purchasesUpdatedListener に届く。ここで分かるのは「購入画面を出せたか」だけ
    val result = billingClient.launchBillingFlow(activity, params)
    if (result.responseCode != BillingResponseCode.OK) {
      throw BillingException.LaunchBillingFlow(result.responseCode)
    }
  }

  override suspend fun consumePurchase(purchase: Purchase) {
    val params = ConsumeParams.newBuilder()
      .setPurchaseToken(purchase.purchaseToken)
      .build()
    val result = billingClient.consumePurchase(params).billingResult
    Log.d(TAG, "consumePurchase: ${purchase.products} code=${result.responseCode}")
    if (result.responseCode != BillingResponseCode.OK) {
      throw BillingException.ConsumePurchase(result.responseCode)
    }
  }

  private companion object {
    const val TAG = "MyBillingClient"
  }
}
