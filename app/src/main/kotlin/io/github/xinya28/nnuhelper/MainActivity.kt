package io.github.xinya28.nnuhelper

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import io.github.xinya28.nnuhelper.feature.config.ApiConfigStore
import io.github.xinya28.nnuhelper.feature.vpn.VpnCertPinning
import io.github.xinya28.nnuhelper.net.NetworkDiagnostics
import io.github.xinya28.nnuhelper.ui.CampusHelperApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val state = AppState(applicationContext)
        ApiConfigStore.bind(applicationContext)
        VpnCertPinning.bind(applicationContext)
        // 自动化/调试入口：am start ... --ez run_network_diag true 即在后台跑一次网络诊断（结果写 logcat DirectNetDiag）
        if (intent?.getBooleanExtra("run_network_diag", false) == true) {
            NetworkDiagnostics.runAsync(applicationContext)
        }
        setContent {
            CampusHelperApp(state)
        }
    }
}
