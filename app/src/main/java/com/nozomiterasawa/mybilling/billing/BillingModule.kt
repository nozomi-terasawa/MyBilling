// module: app
// file: BillingModule.kt
package com.nozomiterasawa.mybilling.billing

import dagger.Binds
import dagger.Module
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent

@Module
@InstallIn(SingletonComponent::class)
interface BillingModule {
  @Binds
  fun bindMyBillingClient(impl: MyBillingClientImpl): MyBillingClient
}
