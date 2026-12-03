package com.example.appmusicav3.ui

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class EqualizerIntentTest {
    @Test
    fun unavailableSystemPanelReturnsNoLaunchIntent() {
        val context = ApplicationProvider.getApplicationContext<Context>()

        assertNull(createEqualizerIntent(context.packageManager, context.packageName, 1))
        assertNull(createEqualizerIntent(context.packageManager, context.packageName, 0))
    }
}