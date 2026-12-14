// module: app
// file: CoinShopViewModel.kt
package com.nozomiterasawa.mybilling.ui.coin

import android.app.Activity
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.nozomiterasawa.mybilling.data.CoinPurchaseResult
import com.nozomiterasawa.mybilling.data.CoinRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class CoinShopViewModel @Inject constructor(
  private val coinRepository: CoinRepository,
) : ViewModel() {

  private val viewModelState = MutableStateFlow(CoinShopViewModelState())

  val uiState: StateFlow<CoinShopUiState> = viewModelState
    .map { it.toUiState() }
    .stateIn(viewModelScope, SharingStarted.Eagerly, viewModelState.value.toUiState())

  val uiBehavior: StateFlow<List<CoinShopUiBehavior>> = viewModelState
    .map { it.toUiBehavior() }
    .stateIn(viewModelScope, SharingStarted.Eagerly, emptyList())

  init {
    viewModelScope.launch {
      coinRepository.coinBalance.collect { balance ->
        viewModelState.update { it.copy(balance = balance) }
      }
    }
    viewModelScope.launch {
      coinRepository.purchaseResult.collect { result ->
        addBehavior(result.toBehavior())
      }
    }
    load()
  }

  // 保留中だった支払いの完了や、前回落ちて消費できなかった購入をここで拾う（公式ドキュメントの推奨は onResume）
  fun onResume() {
    viewModelScope.launch {
      if (!coinRepository.connect()) return@launch
      runCatching { coinRepository.processUnhandledPurchases() }
        .onFailure { Log.e(TAG, "processUnhandledPurchases failed", it) }
    }
  }

  fun onClickRetry() {
    load()
  }

  fun onClickProduct(productId: String) {
    viewModelState.update { it.copy(selectedProductId = productId) }
  }

  // ankara-Android と同じく、購入画面を出すために Activity を受け取る
  fun onClickPurchase(activity: Activity) {
    val productId = viewModelState.value.selectedProductId ?: return
    viewModelScope.launch {
      runCatching { coinRepository.purchase(activity, productId) }
        .onFailure {
          Log.e(TAG, "purchase failed", it)
          addBehavior(CoinShopUiBehavior.ShowFailed)
        }
    }
  }

  fun consumeBehavior(behavior: CoinShopUiBehavior) {
    viewModelState.update { it.copy(behaviors = it.behaviors - behavior) }
  }

  private fun load() {
    viewModelState.update { it.copy(isLoading = true, isError = false) }
    viewModelScope.launch {
      runCatching {
        check(coinRepository.connect()) { "billing setup failed" }
        coinRepository.getCoinProducts()
      }.onSuccess { products ->
        viewModelState.update { it.copy(isLoading = false, products = products) }
      }.onFailure { e ->
        Log.e(TAG, "load failed", e)
        viewModelState.update { it.copy(isLoading = false, isError = true) }
      }
    }
  }

  private fun addBehavior(behavior: CoinShopUiBehavior) {
    viewModelState.update { it.copy(behaviors = it.behaviors + behavior) }
  }

  private fun CoinPurchaseResult.toBehavior(): CoinShopUiBehavior = when (this) {
    is CoinPurchaseResult.Granted -> CoinShopUiBehavior.ShowPurchased(coinAmount)
    CoinPurchaseResult.Pending -> CoinShopUiBehavior.ShowPending
    CoinPurchaseResult.Canceled -> CoinShopUiBehavior.ShowCanceled
    CoinPurchaseResult.Failed -> CoinShopUiBehavior.ShowFailed
  }

  private companion object {
    const val TAG = "CoinShopViewModel"
  }
}
