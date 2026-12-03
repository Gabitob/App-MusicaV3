package com.example.appmusicav3.ui

import android.content.Intent
import android.content.pm.PackageManager
import android.media.audiofx.AudioEffect

internal fun createEqualizerIntent(
    packageManager: PackageManager,
    packageName: String,
    audioSessionId: Int
): Intent? {
    if (audioSessionId <= 0) return null

    val intent = Intent(AudioEffect.ACTION_DISPLAY_AUDIO_EFFECT_CONTROL_PANEL)
        .putExtra(AudioEffect.EXTRA_AUDIO_SESSION, audioSessionId)
        .putExtra(AudioEffect.EXTRA_PACKAGE_NAME, packageName)
        .putExtra(AudioEffect.EXTRA_CONTENT_TYPE, AudioEffect.CONTENT_TYPE_MUSIC)
    return intent.takeIf { it.resolveActivity(packageManager) != null }
}