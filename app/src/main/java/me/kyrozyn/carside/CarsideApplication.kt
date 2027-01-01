package me.kyrozyn.carside

import android.app.Application
import coil.ImageLoader
import coil.ImageLoaderFactory
import me.kyrozyn.carside.di.AppContainer
import okhttp3.OkHttpClient

class CarsideApplication : Application(), ImageLoaderFactory {

    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        setupCrashHandler()
        me.kyrozyn.carside.core.AppLogger.i("App", "Carside Application dimulai")
        container = AppContainer(this)
        me.kyrozyn.carside.core.GoogleMapsHelper.init(this)
    }

    override fun newImageLoader(): ImageLoader {
        val http = OkHttpClient.Builder()
            .addInterceptor { chain ->
                chain.proceed(
                    chain.request().newBuilder()
                        .header(
                            "User-Agent",
                            "Mozilla/5.0 (Linux; Android 14; Mobile) AppleWebKit/537.36 " +
                                "(KHTML, like Gecko) Chrome/122.0.0.0 Mobile Safari/537.36 Carside/1.0",
                        )
                        .build(),
                )
            }
            .build()
        return ImageLoader.Builder(this)
            .okHttpClient(http)
            .build()
    }

    private fun setupCrashHandler() {
        val defaultHandler = Thread.getDefaultUncaughtExceptionHandler()
        Thread.setDefaultUncaughtExceptionHandler { thread, throwable ->
            me.kyrozyn.carside.core.AppLogger.e("Crash", "Uncaught Exception pada thread: ${thread.name}", throwable)
            defaultHandler?.uncaughtException(thread, throwable)
        }
    }
}
