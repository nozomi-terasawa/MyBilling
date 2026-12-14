// module: app
// file: CoinShopActivity.kt
package com.nozomiterasawa.mybilling.ui.coin

import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.viewModels
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.LifecycleResumeEffect
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.nozomiterasawa.mybilling.R
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class CoinShopActivity : ComponentActivity() {

  private val viewModel: CoinShopViewModel by viewModels()

  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    setContent { CoinShopCoordinator(viewModel) }
  }

  @Composable
  private fun CoinShopCoordinator(viewModel: CoinShopViewModel) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val uiBehaviors by viewModel.uiBehavior.collectAsStateWithLifecycle()

    LifecycleResumeEffect(Unit) {
      viewModel.onResume()
      onPauseOrDispose { }
    }

    LaunchedEffect(uiBehaviors) {
      uiBehaviors.forEach { behavior ->
        val message = when (behavior) {
          is CoinShopUiBehavior.ShowPurchased ->
            getString(R.string.coin_shop_purchased, behavior.coinAmount)
          CoinShopUiBehavior.ShowPending -> getString(R.string.coin_shop_pending)
          CoinShopUiBehavior.ShowCanceled -> getString(R.string.coin_shop_canceled)
          CoinShopUiBehavior.ShowFailed -> getString(R.string.coin_shop_failed)
        }
        Toast.makeText(this@CoinShopActivity, message, Toast.LENGTH_SHORT).show()
        viewModel.consumeBehavior(behavior)
      }
    }

    MaterialTheme {
      CoinShopScreen(
        uiState = uiState,
        onClickProduct = viewModel::onClickProduct,
        onClickPurchase = { viewModel.onClickPurchase(this) },
        onClickRetry = viewModel::onClickRetry,
      )
    }
  }
}
