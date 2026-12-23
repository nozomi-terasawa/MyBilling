// module: app
// file: CoinShopScreen.kt
package com.nozomiterasawa.mybilling.ui.coin

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.RadioButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Switch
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
  onClickPurchase: () -> Unit,
  onClickRetry: () -> Unit,
  onChangeAutoConsume: (enabled: Boolean) -> Unit,
) {
  Scaffold(
    topBar = { TopAppBar(title = { Text(stringResource(R.string.coin_shop_title)) }) },
    bottomBar = {
      if (uiState is CoinShopUiState.Success) {
        Button(
          onClick = onClickPurchase,
          enabled = uiState.isPurchaseEnabled,
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        ) {
          Text(stringResource(R.string.coin_shop_purchase))
        }
      }
    },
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
        isAutoConsumeEnabled = uiState.isAutoConsumeEnabled,
        onClickProduct = onClickProduct,
        onChangeAutoConsume = onChangeAutoConsume,
        modifier = modifier,
      )
    }
  }
}

@Composable
private fun SuccessSection(
  balance: Int,
  products: List<CoinProductUiModel>,
  isAutoConsumeEnabled: Boolean,
  onClickProduct: (productId: String) -> Unit,
  onChangeAutoConsume: (enabled: Boolean) -> Unit,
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
    item {
      Row(verticalAlignment = Alignment.CenterVertically) {
        Text(
          text = stringResource(R.string.coin_shop_auto_consume),
          modifier = Modifier.weight(1f),
        )
        Switch(checked = isAutoConsumeEnabled, onCheckedChange = onChangeAutoConsume)
      }
    }
    if (products.isEmpty()) {
      // Play Console に商品が無い・有効になっていないと空になる
      item { Text(stringResource(R.string.coin_shop_empty)) }
    }
    items(products, key = { it.productId }) { product ->
      ProductCard(
        product = product,
        onClick = { onClickProduct(product.productId) },
      )
    }
  }
}

@Composable
private fun ProductCard(
  product: CoinProductUiModel,
  onClick: () -> Unit,
) {
  Card(
    onClick = onClick,
    modifier = Modifier.fillMaxWidth(),
    border = if (product.isSelected) {
      BorderStroke(2.dp, MaterialTheme.colorScheme.primary)
    } else {
      null
    },
    colors = CardDefaults.cardColors(
      containerColor = if (product.isSelected) {
        MaterialTheme.colorScheme.primaryContainer
      } else {
        MaterialTheme.colorScheme.surfaceVariant
      },
    ),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalAlignment = Alignment.CenterVertically,
    ) {
      // タップ判定は Card 側で持つので onClick は null
      RadioButton(selected = product.isSelected, onClick = null)
      Column(
        modifier = Modifier
          .weight(1f)
          .padding(start = 12.dp),
      ) {
        Text(product.name, style = MaterialTheme.typography.titleMedium)
        Text(product.productId, style = MaterialTheme.typography.bodySmall)
      }
      Text(product.formattedPrice, style = MaterialTheme.typography.titleMedium)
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
          CoinProductUiModel("coin_100", "100コイン", "￥120", isSelected = false),
          CoinProductUiModel("coin_500", "500コイン", "￥600", isSelected = true),
        ),
        isPurchaseEnabled = true,
        isAutoConsumeEnabled = true,
      ),
      onClickProduct = {},
      onClickPurchase = {},
      onClickRetry = {},
      onChangeAutoConsume = {},
    )
  }
}
