// module: app
// file: CoinShopScreen.kt
package com.nozomiterasawa.mybilling.ui.coin

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.nozomiterasawa.mybilling.R

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CoinShopScreen(
  uiState: CoinShopUiState,
  onClickProduct: (productId: String) -> Unit,
  onClickRetry: () -> Unit,
) {
  Scaffold(
    topBar = { TopAppBar(title = { Text(stringResource(R.string.coin_shop_title)) }) },
  ) { padding ->
    val modifier = Modifier
      .fillMaxSize()
      .padding(padding)
    when (uiState) {
      CoinShopUiState.Loading -> Box(modifier, contentAlignment = Alignment.Center) {
        CircularProgressIndicator()
      }
      CoinShopUiState.Error -> Column(
        modifier = modifier,
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Text(stringResource(R.string.coin_shop_error))
        Button(onClick = onClickRetry) { Text(stringResource(R.string.coin_shop_retry)) }
      }
      is CoinShopUiState.Success -> SuccessSection(
        balance = uiState.balance,
        products = uiState.products,
        onClickProduct = onClickProduct,
        modifier = modifier,
      )
    }
  }
}

@Composable
private fun SuccessSection(
  balance: Int,
  products: List<CoinProductUiModel>,
  onClickProduct: (productId: String) -> Unit,
  modifier: Modifier = Modifier,
) {
  LazyColumn(
    modifier = modifier,
    contentPadding = PaddingValues(16.dp),
    verticalArrangement = Arrangement.spacedBy(12.dp),
  ) {
    item {
      Text(
        text = stringResource(R.string.coin_shop_balance, balance),
        style = MaterialTheme.typography.headlineSmall,
      )
    }
    items(products, key = { it.productId }) { product ->
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(product.name)
        Button(onClick = { onClickProduct(product.productId) }) { Text(product.formattedPrice) }
      }
    }
  }
}

@Preview
@Composable
private fun CoinShopScreenPreview() {
  MaterialTheme {
    CoinShopScreen(
      uiState = CoinShopUiState.Success(
        balance = 300,
        products = listOf(
          CoinProductUiModel("coin_100", "100コイン", "￥120"),
          CoinProductUiModel("coin_500", "500コイン", "￥600"),
        ),
      ),
      onClickProduct = {},
      onClickRetry = {},
    )
  }
}
