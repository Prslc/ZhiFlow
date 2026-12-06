package com.prslc.zhiflow.di

import android.content.Context
import android.content.SharedPreferences
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.prslc.zhiflow.core.network.CredentialStore
import com.prslc.zhiflow.core.network.HttpClientProvider
import com.prslc.zhiflow.core.network.SessionCookieJar
import com.prslc.zhiflow.core.network.SessionGate
import com.prslc.zhiflow.core.preference.LanguageStore
import com.prslc.zhiflow.core.preference.LanguageStoreImpl
import com.prslc.zhiflow.core.preference.SearchHistoryStore
import com.prslc.zhiflow.core.preference.SearchHistoryStoreImpl
import com.prslc.zhiflow.core.preference.SettingsStore
import com.prslc.zhiflow.core.preference.SettingsStoreImpl
import com.prslc.zhiflow.data.session.CredentialStoreImpl
import com.prslc.zhiflow.data.session.SessionManager
import com.prslc.zhiflow.ui.component.widget.ImageLightboxController
import com.prslc.zhiflow.ui.page.feed.BlockedContent
import dev.zacsweers.metro.AppScope
import dev.zacsweers.metro.Binds
import dev.zacsweers.metro.DependencyGraph
import dev.zacsweers.metro.Provides
import dev.zacsweers.metro.SingleIn
import dev.zacsweers.metrox.viewmodel.MetroViewModelFactory
import dev.zacsweers.metrox.viewmodel.ViewModelGraph
import okhttp3.CookieJar
import okhttp3.OkHttpClient

@DependencyGraph(AppScope::class)
internal interface AppGraph : ViewModelGraph {
    val sharedPreferences: SharedPreferences
    val httpClientProvider: HttpClientProvider
    val sessionManager: SessionManager
    val settingsStore: SettingsStore
    val imageLightboxController: ImageLightboxController
    val blockedContent: BlockedContent

    @DependencyGraph.Factory
    fun interface Factory {
        fun create(@Provides context: Context): AppGraph
    }

    @Provides
    @SingleIn(AppScope::class)
    private fun provideSharedPreferences(context: Context): SharedPreferences =
        context.getSharedPreferences("temp_auth_prefs", Context.MODE_PRIVATE)

    @Provides
    private fun provideOkHttpClient(provider: HttpClientProvider): OkHttpClient =
        provider.okHttpClient

    // Settings clears the cache used by AsyncImage.
    @Provides
    @SingleIn(AppScope::class)
    private fun provideImageLoader(context: Context): ImageLoader =
        SingletonImageLoader.get(context)

    @Binds
    private val SessionCookieJar.bindCookieJar: CookieJar get() = this

    @Binds
    private val CredentialStoreImpl.bindCredentialStore: CredentialStore get() = this

    @Binds
    private val SessionManager.bindSessionGate: SessionGate get() = this

    @Binds
    private val SettingsStoreImpl.bindSettingsStore: SettingsStore get() = this

    @Binds
    private val LanguageStoreImpl.bindLanguageStore: LanguageStore get() = this

    @Binds
    private val SearchHistoryStoreImpl.bindSearchHistoryStore: SearchHistoryStore get() = this

    @Binds
    private val AppViewModelFactory.bindViewModelFactory: MetroViewModelFactory get() = this
}
