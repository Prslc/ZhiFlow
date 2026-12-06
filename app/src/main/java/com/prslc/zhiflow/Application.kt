package com.prslc.zhiflow

import android.app.Application
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import coil3.disk.DiskCache
import coil3.gif.AnimatedImageDecoder
import coil3.memory.MemoryCache
import coil3.network.okhttp.OkHttpNetworkFetcherFactory
import coil3.request.allowHardware
import coil3.request.crossfade
import com.prslc.zhiflow.core.native.Natives
import com.prslc.zhiflow.core.network.HeaderProvider
import com.prslc.zhiflow.di.AppGraph
import dev.zacsweers.metro.createGraphFactory
import okio.Path.Companion.toPath

class Application : Application(), SingletonImageLoader.Factory {

    internal lateinit var appGraph: AppGraph
        private set

    override fun onCreate() {
        super.onCreate()

        // First, and on this thread: System.loadLibrary queues on one monitor inside Runtime, so a
        // worker loading its own library first would make the main thread wait.
        Natives.preload()

        appGraph = createGraphFactory<AppGraph.Factory>().create(this)
        HeaderProvider.init(this, appGraph.sharedPreferences)

        appGraph.sessionManager.prefetchGuestSession()
    }

    override fun newImageLoader(context: PlatformContext): ImageLoader = ImageLoader.Builder(context)
        .components {
            add(OkHttpNetworkFetcherFactory(appGraph.httpClientProvider.imageClient))
            add(AnimatedImageDecoder.Factory())
        }
        .memoryCache {
            MemoryCache.Builder()
                .maxSizePercent(context, 0.25)
                .build()
        }
        .diskCache {
            DiskCache.Builder()
                .directory(context.cacheDir.resolve("image_cache").absolutePath.toPath())
                .maxSizeBytes(64 * 1024 * 1024)
                .build()
        }
        .crossfade(true)
        .allowHardware(true)
        .build()
}
