package io.github.xinya28.nnuhelper.ui.util

/** 文案透传工具（移植自 XMillet ui/util/TxResolver.kt 的最小实现）：本项目文案直接为中文，无需翻译解析。 */
fun txt(text: String?): String = text.orEmpty()
