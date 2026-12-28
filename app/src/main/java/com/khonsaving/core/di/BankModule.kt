package com.khonsaving.core.di

import android.content.Context
import com.khonsaving.data.bank.AndroidPaymentAppLauncher
import com.khonsaving.data.bank.AndroidPaymentClipboard
import com.khonsaving.data.bank.InMemoryPaymentHandoffTracker
import com.khonsaving.data.bank.InstalledAppsProviderImpl
import com.khonsaving.data.bank.repository.PaymentAppRepositoryImpl
import com.khonsaving.data.ledger.datasource.local.LedgerDatabase
import com.khonsaving.data.onboarding.OnboardingRepositoryImpl
import com.khonsaving.domain.bank.repository.InstalledAppsProvider
import com.khonsaving.domain.bank.repository.OnboardingRepository
import com.khonsaving.domain.bank.repository.PaymentAppLauncher
import com.khonsaving.domain.bank.repository.PaymentAppRepository
import com.khonsaving.domain.bank.repository.PaymentClipboard
import com.khonsaving.domain.bank.repository.PaymentHandoffTracker
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object BankModule {
    @Provides
    @Singleton
    fun paymentAppRepository(database: LedgerDatabase): PaymentAppRepository = PaymentAppRepositoryImpl(database)

    @Provides
    @Singleton
    fun installedAppsProvider(@ApplicationContext context: Context): InstalledAppsProvider =
        InstalledAppsProviderImpl(context)

    @Provides
    @Singleton
    fun paymentAppLauncher(@ApplicationContext context: Context): PaymentAppLauncher = AndroidPaymentAppLauncher(context)

    @Provides
    @Singleton
    fun paymentClipboard(@ApplicationContext context: Context): PaymentClipboard = AndroidPaymentClipboard(context)

    @Provides
    @Singleton
    fun paymentHandoffTracker(): PaymentHandoffTracker = InMemoryPaymentHandoffTracker()

    @Provides
    @Singleton
    fun onboardingRepository(@ApplicationContext context: Context): OnboardingRepository = OnboardingRepositoryImpl(
        context.getSharedPreferences(OnboardingRepositoryImpl.PREFERENCES_FILE, Context.MODE_PRIVATE),
    )
}
