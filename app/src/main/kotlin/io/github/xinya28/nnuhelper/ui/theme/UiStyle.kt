package io.github.xinya28.nnuhelper.ui.theme

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

/** 两套界面样式（全局 UI 风格）：Miuix 与 Material。 */
enum class UiStyle(val key: String, val label: String, val summary: String) {
    Miuix("miuix", "Miuix", "Miuix 默认风格：浅底白卡片、蓝色强调、玻璃顶栏与底栏"),
    Material("material", "Material", "Material 3 完整设计：M3 顶栏 / 底部导航 / 卡片 / 按钮 / 列表控件与紫青配色");

    companion object {
        fun fromKey(key: String?): UiStyle = when (key) {
            Material.key -> Material
            // 旧版本持久化值兼容：hyperos3 / hyperos4 / liquid_glass 一律回落到 Miuix
            "hyperos3", "hyperos4", "liquid_glass" -> Miuix
            else -> Miuix
        }
    }
}

/**
 * 轻量全局样式镜像：AppState 在初始化与 setUiStyle 时同步写入。
 * 这样即使 CampusHelperApp 调用 CampusHelperTheme(appearance = ...) 不显式传 uiStyle，
 * 主题也能实时拿到当前样式（同时支持显式传参覆盖）。
 */
object UiStyleStore {
    var current by mutableStateOf(UiStyle.Miuix)
}
