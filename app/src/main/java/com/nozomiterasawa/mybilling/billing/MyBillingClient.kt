// module: app
// file: MyBillingClient.kt
package com.nozomiterasawa.mybilling.billing

import android.app.Activity
import com.android.billingclient.api.BillingClient
import com.android.billingclient.api.ProductDetails
import com.android.billingclient.api.Purchase
import kotlinx.coroutines.flow.SharedFlow

/**
 * Play Billing Library（PBL）のラッパー。PBL とのやり取りだけを持ち、コイン残高などアプリの都合は持たない。
 * ankara-Android の AmebaBillingClient と同じ形にしている。
 */
interface MyBillingClient {
  val billingClientStatus: SharedFlow<MyBillingClientStatus>
  val purchaseStatus: SharedFlow<PurchaseStatus>

  fun startConnection()
  fun endConnection()
  val isReady: Boolean

  suspend fun queryProductDetails(
    productIdList: List<String>,
    @BillingClient.ProductType productType: String,
  ): List<ProductDetails>

  suspend fun queryPurchases(@BillingClient.ProductType productType: String): List<Purchase>

  suspend fun launchBillingFlow(activity: Activity, productDetails: ProductDetails)

  suspend fun consumePurchase(purchase: Purchase)
}
