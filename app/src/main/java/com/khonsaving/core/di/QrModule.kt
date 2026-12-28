package com.khonsaving.core.di

import android.content.Context
import com.khonsaving.data.qr.InMemoryQrPaymentSession
import com.khonsaving.data.qr.MlKitQrImageReader
import com.khonsaving.domain.qr.repository.QrImageReader
import com.khonsaving.domain.qr.repository.QrPaymentSession
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.android.qualifiers.ApplicationContext
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
internal object QrModule {
    @Provides
    @Singleton
    fun provideQrImageReader(@ApplicationContext context: Context): QrImageReader = MlKitQrImageReader(context)

    @Provides
    @Singleton
    fun provideQrPaymentSession(): QrPaymentSession = InMemoryQrPaymentSession()
}
