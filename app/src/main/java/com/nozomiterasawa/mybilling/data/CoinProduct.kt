// module: app
// file: CoinProduct.kt
package com.nozomiterasawa.mybilling.data

/**
 * Play Console に登録する消費型の商品。productId は Play Console の「商品 ID」と一致させる。
 * 付与するコイン数は Play Console に持たせられないのでアプリ側で持つ（本番ではサーバーが持つ）
 */
enum class CoinProductDefinition(val productId: String, val coinAmount: Int) {
  COIN_100("coin_100", 100),
  COIN_500("coin_500", 500),
  ;

  companion object {
    fun findByProductId(productId: String): CoinProductDefinition? =
      entries.firstOrNull { it.productId == productId }
  }
}

data class CoinProduct(
  val productId: String,
  val name: String,
  val coinAmount: Int,
  // Play から返る現地通貨の表示用価格（例: "￥120"）
  val formattedPrice: String,
)

sealed interface CoinPurchaseResult {
  data class Granted(val coinAmount: Int) : CoinPurchaseResult
  data object Pending : CoinPurchaseResult
  data object Canceled : CoinPurchaseResult
  data object Failed : CoinPurchaseResult
}
