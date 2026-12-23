package com.marcvales.noscreen

import android.Manifest
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.marcvales.noscreen.ui.HomeActions
import com.marcvales.noscreen.ui.HomeScreen
import com.marcvales.noscreen.ui.HomeViewModel
import com.marcvales.noscreen.ui.NoscreenTheme
import com.marcvales.noscreen.ui.loadAppIcon
import com.marcvales.noscreen.watch.WatchStatus
import com.marcvales.noscreen.watch.readWatchStatus

class MainActivity : ComponentActivity() {
    private val home by viewModels<HomeViewModel> {
        viewModelFactory { initializer { HomeViewModel(container.pauseRules, container.deviceApps) } }
    }
    private var status by mutableStateOf(WatchStatus())
    private val notificationRequest =
        registerForActivityResult(ActivityResultContracts.RequestPermission()) { isGranted ->
            status = readWatchStatus()
            if (!isGranted) openNotificationSettings()
        }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val actions =
            HomeActions(
                openWatchSettings = { startActivity(Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)) },
                allowNotifications = ::allowNotifications,
                setWait = home::setWait,
                setOpensAutomatically = home::setOpensAutomatically,
                setUnlockTimed = home::setUnlockTimed,
                setUnlockMinutes = home::setUnlockMinutes,
                search = home::search,
                setSelected = home::setSelected,
            )
        setContent {
            val state by home.state.collectAsStateWithLifecycle()
            NoscreenTheme {
                state?.let { HomeScreen(it, status, actions, packageManager::loadAppIcon) }
            }
        }
    }

    override fun onResume() {
        super.onResume()
        status = readWatchStatus()
        home.reloadApps()
    }

    private fun allowNotifications() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            notificationRequest.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            openNotificationSettings()
        }
    }

    private fun openNotificationSettings() {
        startActivity(
            Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, packageName),
        )
    }
}
