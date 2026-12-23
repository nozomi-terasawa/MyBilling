// module: app
// file: CoinShopUiState.kt
package com.nozomiterasawa.mybilling.ui.coin

import com.nozomiterasawa.mybilling.data.CoinProduct

data class CoinShopViewModelState(
  val isLoading: Boolean = true,
  val isError: Boolean = false,
  val balance: Int = 0,
  val products: List<CoinProduct> = emptyList(),
  val selectedProductId: String? = null,
  val isAutoConsumeEnabled: Boolean = true,
  val behaviors: List<CoinShopUiBehavior> = emptyList(),
) {
  fun toUiState(): CoinShopUiState = when {
    isLoading -> CoinShopUiState.Loading
    isError -> CoinShopUiState.Error
    else -> CoinShopUiState.Success(
      balance = balance,
      products = products.map {
        CoinProductUiModel(
          productId = it.productId,
          name = it.name,
          formattedPrice = it.formattedPrice,
          isSelected = it.productId == selectedProductId,
        )
      },
      isPurchaseEnabled = selectedProductId != null,
      isAutoConsumeEnabled = isAutoConsumeEnabled,
    )
  }

  fun toUiBehavior(): List<CoinShopUiBehavior> = behaviors
}

sealed interface CoinShopUiState {
  data object Loading : CoinShopUiState
  data object Error : CoinShopUiState
  data class Success(
    val balance: Int,
    val products: List<CoinProductUiModel>,
    val isPurchaseEnabled: Boolean,
    val isAutoConsumeEnabled: Boolean,
  ) : CoinShopUiState
}

data class CoinProductUiModel(
  val productId: String,
  val name: String,
  val formattedPrice: String,
  val isSelected: Boolean,
)

sealed interface CoinShopUiBehavior {
  data class ShowPurchased(val coinAmount: Int) : CoinShopUiBehavior
  data object ShowPending : CoinShopUiBehavior
  data object ShowCanceled : CoinShopUiBehavior
  data object ShowFailed : CoinShopUiBehavior
}
