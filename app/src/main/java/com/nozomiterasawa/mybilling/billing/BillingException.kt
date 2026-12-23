// module: app
// file: BillingException.kt
package com.nozomiterasawa.mybilling.billing

sealed class BillingException(val responseCode: Int, message: String) : Exception(message) {
  class QueryProductDetails(responseCode: Int) :
    BillingException(responseCode, "queryProductDetails failed: $responseCode")

  class QueryPurchases(responseCode: Int) :
    BillingException(responseCode, "queryPurchases failed: $responseCode")

  class LaunchBillingFlow(responseCode: Int) :
    BillingException(responseCode, "launchBillingFlow failed: $responseCode")

  class ConsumePurchase(responseCode: Int) :
    BillingException(responseCode, "consumePurchase failed: $responseCode")
}
