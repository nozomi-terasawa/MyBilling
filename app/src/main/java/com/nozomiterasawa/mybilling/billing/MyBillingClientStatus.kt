// module: app
// file: MyBillingClientStatus.kt
package com.nozomiterasawa.mybilling.billing

import com.android.billingclient.api.Purchase

// BillingClientStateListener の結果
sealed interface MyBillingClientStatus {
  data object SetupSuccess : MyBillingClientStatus
  data class FailedToSetup(val responseCode: Int) : MyBillingClientStatus
  data object ServiceDisconnected : MyBillingClientStatus
}

// PurchasesUpdatedListener の結果
sealed interface PurchaseStatus {
  // PENDING（コンビニ払いなどで支払い待ち）の購入もここに入る。purchaseState で見分ける
  data class Updated(val purchases: List<Purchase>) : PurchaseStatus
  data object UserCanceled : PurchaseStatus
  data object ItemAlreadyOwned : PurchaseStatus
  data class Failed(val responseCode: Int) : PurchaseStatus
}
