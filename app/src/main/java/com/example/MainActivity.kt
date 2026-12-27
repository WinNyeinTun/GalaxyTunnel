package com.example

import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.model.AppThemeMode
import com.example.ui.GalaxyTunnelApp
import com.example.ui.theme.GalaxyTunnelTheme
import com.example.viewmodel.GalaxyViewModel

class MainActivity : ComponentActivity() {

    private val viewModel: GalaxyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
        )

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            val isDark = state.themeMode == AppThemeMode.DARK || state.startup.isVisible

            LaunchedEffect(isDark) {
                if (isDark) {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.dark(Color.TRANSPARENT),
                    )
                } else {
                    enableEdgeToEdge(
                        statusBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                        navigationBarStyle = SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT),
                    )
                }
            }

            GalaxyTunnelTheme(
                darkTheme = state.themeMode == AppThemeMode.DARK,
                fontScale = state.fontSize.scale,
                isMyanmar = state.language == com.example.model.AppLanguage.MY,
            ) {
                GalaxyTunnelApp(viewModel = viewModel)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        notifyUiVisibility(true)
    }

    override fun onStop() {
        notifyUiVisibility(false)
        super.onStop()
    }

    private fun notifyUiVisibility(visible: Boolean) {
        val intent = android.content.Intent(com.example.vpn.VpnIpc.ACTION_UI_VISIBILITY).apply {
            setPackage(packageName)
            putExtra(com.example.vpn.VpnIpc.EXTRA_UI_VISIBLE, visible)
        }
        sendBroadcast(intent)
    }
}
