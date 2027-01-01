package me.kyrozyn.carside.data.alert

import android.content.Context
import android.media.AudioAttributes
import android.media.SoundPool
import android.os.Handler
import android.os.Looper
import me.kyrozyn.carside.R

/**
 * Memutar nada peringatan kecepatan dari `res/raw/autopilot_alert.mp3` menggunakan `SoundPool`.
 * Menggunakan `USAGE_MEDIA` + `CONTENT_TYPE_SONIFICATION` tanpa meminta audio focus dan dengan gain lembut,
 * sehingga tidak memicu ducking / naik-turun volume musik (Spotify, BT Music, Radio) di head unit Android.
 */
class SoftSpeedTonePlayer(context: Context) {

    private val appContext = context.applicationContext
    private val mainHandler = Handler(Looper.getMainLooper())

    private var soundPool: SoundPool? = null
    private var soundId: Int = 0
    private var isLoaded: Boolean = false
    private var playWhenLoaded: Boolean = false
    private var activeStreamId: Int = 0

    fun play() {
        mainHandler.post {
            ensureInitialized()
            if (isLoaded && soundId != 0) {
                playLoadedSound()
            } else {
                playWhenLoaded = true
            }
        }
    }

    fun release() {
        mainHandler.post {
            playWhenLoaded = false
            isLoaded = false
            soundId = 0
            activeStreamId = 0
            runCatching { soundPool?.release() }
            soundPool = null
        }
    }

    private fun ensureInitialized() {
        if (soundPool != null) return
        val pool = try {
            SoundPool.Builder()
                .setMaxStreams(1)
                .setAudioAttributes(sonificationAudioAttributes())
                .build()
        } catch (_: Throwable) {
            return
        }
        pool.setOnLoadCompleteListener { loadedPool, sampleId, status ->
            mainHandler.post {
                if (soundPool !== loadedPool || sampleId != soundId) return@post
                if (status == 0) {
                    isLoaded = true
                    if (playWhenLoaded) {
                        playWhenLoaded = false
                        playLoadedSound()
                    }
                } else {
                    playWhenLoaded = false
                }
            }
        }
        soundPool = pool
        soundId = runCatching {
            pool.load(appContext, R.raw.autopilot_alert, 1)
        }.getOrDefault(0)
    }

    private fun playLoadedSound() {
        val pool = soundPool ?: return
        if (activeStreamId != 0) {
            runCatching { pool.stop(activeStreamId) }
            activeStreamId = 0
        }
        activeStreamId = runCatching {
            pool.play(soundId, ALERT_VOLUME, ALERT_VOLUME, 1, 0, 1f)
        }.getOrDefault(0)
    }

    private fun sonificationAudioAttributes(): AudioAttributes =
        AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_MEDIA)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build()

    private companion object {
        const val ALERT_VOLUME: Float = 0.55f
    }
}
