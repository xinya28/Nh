package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.PasswordVisualTransformation
import top.yukonga.miuix.kmp.basic.BasicComponent as MiuixBasicComponent
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference as MiuixArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference as MiuixCheckboxPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference as MiuixDropdownPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference as MiuixRadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference as MiuixSwitchPreference
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch

/**
 * 全项目统一使用 compose-miuix-ui：这里的 Style* 只是薄封装 / 统一命名，
 * 每个控件都直接调用 Miuix 对应组件，不再保留第二套 Material 3 实现。
 */

@Composable
fun StyleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    MiuixButton(
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = if (primary) MiuixButtonDefaults.buttonColorsPrimary() else MiuixButtonDefaults.buttonColors(),
        content = content,
    )
}

@Composable
fun StyleTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    MiuixTextButton(
        text = text,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
        colors = if (primary) MiuixButtonDefaults.textButtonColorsPrimary()
        else MiuixButtonDefaults.textButtonColors(),
    )
}

@Composable
fun StyleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    MiuixIconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
}

@Composable
fun StyleTextField(
    state: TextFieldState,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    useLabelAsPlaceholder: Boolean = true,
    lineLimits: TextFieldLineLimits = TextFieldLineLimits.SingleLine,
    trailingIcon: (@Composable () -> Unit)? = null,
) {
    MiuixTextField(
        state = state,
        modifier = modifier,
        label = label,
        useLabelAsPlaceholder = useLabelAsPlaceholder,
        enabled = enabled,
        trailingIcon = trailingIcon,
        lineLimits = lineLimits,
    )
}

/** 密码输入框（明文只在内存中，不回显）：Miuix TextField。 */
@Composable
fun StylePasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MiuixTextField(
        value = value,
        onValueChange = onValueChange,
        modifier = modifier,
        label = label,
        useLabelAsPlaceholder = true,
        enabled = enabled,
        singleLine = true,
        visualTransformation = PasswordVisualTransformation(),
    )
}

@Composable
fun StyleSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    MiuixSmallTitle(text = text, modifier = modifier)
}

@Composable
fun StyleSwitchPreference(
    title: String,
    summary: String? = null,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
) {
    MiuixSwitchPreference(
        title = title,
        summary = summary,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        startAction = startAction,
        enabled = enabled,
    )
}

/** 下拉设置项：Miuix OverlayDropdownPreference（右侧当前值 + 点开下拉勾选）。 */
@Composable
fun StyleDropdownPreference(
    title: String,
    items: List<String>,
    selectedIndex: Int,
    onSelectedIndexChange: (Int) -> Unit,
    modifier: Modifier = Modifier,
    summary: String? = null,
    enabled: Boolean = true,
) {
    MiuixDropdownPreference(
        items = items,
        selectedIndex = selectedIndex,
        onSelectedIndexChange = onSelectedIndexChange,
        title = title,
        summary = summary,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun StyleRadioButtonPreference(
    title: String,
    summary: String? = null,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
) {
    MiuixRadioButtonPreference(
        title = title,
        summary = summary,
        selected = selected,
        onClick = onClick,
        modifier = modifier,
        startAction = startAction,
        enabled = enabled,
    )
}

@Composable
fun StyleCheckboxPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MiuixCheckboxPreference(
        title = title,
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun StyleArrowPreference(
    title: String,
    summary: String? = null,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    startAction: (@Composable () -> Unit)? = null,
) {
    MiuixArrowPreference(
        title = title,
        summary = summary,
        onClick = onClick,
        modifier = modifier,
        startAction = startAction,
        enabled = enabled,
    )
}

@Composable
fun StyleBasicComponent(
    title: String,
    summary: String? = null,
    startAction: (@Composable () -> Unit)? = null,
    endActions: (@Composable RowScope.() -> Unit)? = null,
    onClick: (() -> Unit)? = null,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MiuixBasicComponent(
        title = title,
        summary = summary,
        startAction = startAction,
        endActions = endActions,
        onClick = onClick,
        modifier = modifier,
        enabled = enabled,
    )
}

@Composable
fun StyleHorizontalDivider(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    MiuixHorizontalDivider(
        modifier = modifier,
        color = color,
    )
}


@Composable
fun StyleSwitch(
    checked: Boolean,
    onCheckedChange: ((Boolean) -> Unit)?,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    MiuixSwitch(
        checked = checked,
        onCheckedChange = onCheckedChange,
        modifier = modifier,
        enabled = enabled,
    )
}
