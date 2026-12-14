package com.example.lab5

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool

class GameSounds(context: Context) {
    private val attributes = AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()
    private val pool = SoundPool.Builder().setMaxStreams(6).setAudioAttributes(attributes).build()
    private val ballId: Int
    private var ready = false
    private var earlyBounces = 0

    // Specjalne odbicie ma własny odtwarzacz, więc znamy dokładny koniec MP3.
    private fun player(context: Context, id: Int) =
        MediaPlayer.create(context, id, attributes, AudioManager.AUDIO_SESSION_ID_GENERATE)

    private val tenth = player(context, R.raw.pilka)
    private val cheer = player(context, R.raw.radosc)
    private var paused = true
    private var pendingTenths = 0
    private val celebrations = CelebrationQueue { if (!paused) cheer.start() }

    init {
        pool.setOnLoadCompleteListener { _, _, status ->
            ready = status == 0
            if (ready && !paused) playEarlyBounces()
        }
        ballId = pool.load(context, R.raw.pilka, 1)
        tenth.setOnCompletionListener {
            pendingTenths--
            celebrations.enqueue()
            if (!paused && pendingTenths > 0) playTenth()
        }
        cheer.setOnCompletionListener { celebrations.completed() }
    }

    private fun playTenth() {
        val volume = if (celebrations.playing) 0.4f else 1f
        tenth.setVolume(volume, volume)
        tenth.start()
    }

    private fun playEarlyBounces() {
        repeat(earlyBounces) { bounce(false) }
        earlyBounces = 0
    }

    fun bounce(milestone: Boolean) {
        if (milestone) {
            pendingTenths++
            if (pendingTenths == 1) playTenth()
        } else if (!ready) {
            earlyBounces++
        } else {
            val volume = if (celebrations.playing) 0.4f else 1f
            pool.play(ballId, volume, volume, 1, 0, 1f)
        }
    }

    fun pause() {
        paused = true
        pool.autoPause()
        if (tenth.isPlaying) tenth.pause()
        if (cheer.isPlaying) cheer.pause()
    }

    fun resume() {
        paused = false
        pool.autoResume()
        if (ready) playEarlyBounces()
        if (pendingTenths > 0) playTenth()
        if (celebrations.playing) cheer.start()
    }

    fun release() {
        pool.release()
        tenth.release()
        cheer.release()
    }
}
