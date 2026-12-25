package io.github.xinya28.nnuhelper

import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.xinya28.nnuhelper.debug.AppLogger
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.vpn.VpnCertPinning
import io.github.xinya28.nnuhelper.net.NetworkDiagnostics
import io.github.xinya28.nnuhelper.ui.CampusHelperApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        // 冷启动首帧窗口底色跟随设置：在 super.onCreate 前按已保存的外观选择窗口主题，避免固定白屏。
        val appearance = applicationContext
            .getSharedPreferences("campus_helper_prefs", MODE_PRIVATE)
            .getString("appearance", "system") ?: "system"
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = when (appearance) {
            "dark" -> true
            "light" -> false
            else -> systemDark
        }
        setTheme(
            when {
                appearance == "light" -> R.style.Theme_NNUHelper_Light
                appearance == "dark" -> R.style.Theme_NNUHelper_Dark
                else -> R.style.Theme_NNUHelper
            },
        )
        super.onCreate(savedInstanceState)
        AppLogger.configure(applicationContext)
        AppLogger.i("MainActivity", "onCreate appearance=$appearance dark=$dark version=${BuildConfig.VERSION_NAME}(${BuildConfig.VERSION_CODE})")
        val statusBarStyle = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        val navigationBarStyle = if (dark) {
            SystemBarStyle.dark(Color.TRANSPARENT)
        } else {
            SystemBarStyle.light(Color.TRANSPARENT, Color.TRANSPARENT)
        }
        enableEdgeToEdge(statusBarStyle = statusBarStyle, navigationBarStyle = navigationBarStyle)
        val state = AppState(applicationContext)
        ApiConfigStore.bind(applicationContext)
        VpnCertPinning.bind(applicationContext)
        // 自动化/调试入口：am start ... --ez run_network_diag true 即在后台跑一次网络诊断（结果写 logcat DirectNetDiag）
        if (intent?.getBooleanExtra("run_network_diag", false) == true) {
            AppLogger.i("MainActivity", "intent run_network_diag=true")
            NetworkDiagnostics.runAsync(applicationContext)
        }
        setContent {
            CampusHelperApp(state)
        }
    }

    override fun onResume() {
        super.onResume()
        AppLogger.d("MainActivity", "onResume")
    }

    override fun onDestroy() {
        AppLogger.d("MainActivity", "onDestroy finishing=$isFinishing")
        super.onDestroy()
    }
}
