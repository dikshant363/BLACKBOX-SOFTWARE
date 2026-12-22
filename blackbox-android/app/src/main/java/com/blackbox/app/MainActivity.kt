package com.blackbox.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.blackbox.app.core.bluetooth.MockBlackboxDevice
import com.blackbox.app.core.database.InMemoryRecordingRepository
import com.blackbox.app.core.designsystem.BlackboxTheme
import com.blackbox.app.navigation.BlackboxNavHost

class MainActivity : ComponentActivity() {
    private val deviceClient by lazy { MockBlackboxDevice() }
    private val repository by lazy { InMemoryRecordingRepository() }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            BlackboxTheme {
                BlackboxNavHost(
                    deviceClient = deviceClient,
                    repository = repository,
                )
            }
        }
    }
}
