package io.github.xinya28.Nh

import android.content.Context
import android.content.res.Configuration
import android.graphics.Color
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.xinya28.Nh.debug.AppLogger
import io.github.xinya28.Nh.feature.config.ApiConfigStore
import io.github.xinya28.Nh.feature.schedule.ScheduleController
import io.github.xinya28.Nh.feature.vpn.VpnCertPinning
import io.github.xinya28.Nh.feature.water.WaterCodeController
import io.github.xinya28.Nh.security.BiometricGate
import io.github.xinya28.Nh.ui.CampusHelperApp
import io.github.xinya28.Nh.ui.util.AppStrings

class MainActivity : ComponentActivity() {
    override fun attachBaseContext(newBase: Context) {
        super.attachBaseContext(io.github.xinya28.Nh.ui.util.AppLanguage.wrap(newBase))
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        // 冷启动首帧窗口底色跟随设置：在 super.onCreate 前按已保存的主题选择窗口主题，避免固定白屏。
        val prefs = applicationContext.getSharedPreferences("campus_helper_prefs", MODE_PRIVATE)
        val appearance = prefs.getString("appearance", "system") ?: "system"
        val darkMode = if (prefs.contains("ui_theme_dark_mode")) {
            prefs.getInt("ui_theme_dark_mode", 0)
        } else {
            when (appearance) {
                "dark" -> 2
                "light" -> 1
                else -> 0
            }
        }
        val systemDark = (resources.configuration.uiMode and Configuration.UI_MODE_NIGHT_MASK) ==
            Configuration.UI_MODE_NIGHT_YES
        val dark = when (darkMode) {
            1 -> false
            2 -> true
            else -> systemDark
        }
        // 预测性返回：默认关闭，仅在 Android 14+ 且用户开启时把返回事件交给 OnBackInvoked 通道。
        runCatching {
            io.github.xinya28.Nh.ui.util.PredictiveBackController.applyPredictiveBackEnabled(
                application,
                prefs.getBoolean("ui_predictive_back", false),
            )
        }
        setTheme(
            when {
                darkMode == 1 || (darkMode == 0 && appearance == "light") -> R.style.Theme_NNUHelper_Light
                darkMode == 2 || (darkMode == 0 && appearance == "dark") -> R.style.Theme_NNUHelper_Dark
                else -> R.style.Theme_NNUHelper
            },
        )
        super.onCreate(savedInstanceState)
        // Activity 重建（含应用内语言切换）后刷新 AppStrings 缓存的本地化 Context。
        AppStrings.invalidateLocalizedContext()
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
        setContent {
            BiometricGate {
                CampusHelperApp(state)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        // 用水码轮询跟随 App 前后台：前台启动、后台停止，页面内调用保持幂等。
        WaterCodeController.start(applicationContext)
        // 课表/统一认证会话保活跟随 App 前后台，不依赖首页是否可见。
        ScheduleController.shared(applicationContext).startForegroundKeepAlive()
    }

    override fun onStop() {
        ScheduleController.shared(applicationContext).stopForegroundKeepAlive()
        WaterCodeController.stop()
        super.onStop()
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
