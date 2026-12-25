package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/**
 * 界面风格：全项目统一使用 compose-miuix-ui（Miuix）组件与主题。
 * 旧版本持久化值（material / hyperos3 / hyperos4 / liquid_glass）一律回落到 Miuix。
 */
enum class UiStyle(val key: String, val label: String, val summary: String) {
    Miuix("miuix", "Miuix", "Miuix 组件与主题：浅底卡片、蓝色强调、玻璃顶栏与底栏");

    companion object {
        fun fromKey(key: String?): UiStyle = Miuix
    }
}

/** 轻量全局样式镜像：AppState 在初始化时同步写入。 */
object UiStyleStore {
    var current by mutableStateOf(UiStyle.Miuix)
}
