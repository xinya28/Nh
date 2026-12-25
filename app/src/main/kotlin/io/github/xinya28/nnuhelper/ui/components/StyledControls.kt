package io.github.xinya28.nnuhelper.ui.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.text.input.TextFieldLineLimits
import androidx.compose.foundation.text.input.TextFieldState
import androidx.compose.material3.Button as M3Button
import androidx.compose.material3.ButtonDefaults as M3ButtonDefaults
import androidx.compose.material3.Checkbox as M3Checkbox
import androidx.compose.material3.DropdownMenu as M3DropdownMenu
import androidx.compose.material3.DropdownMenuItem as M3DropdownMenuItem
import androidx.compose.material3.HorizontalDivider as M3HorizontalDivider
import androidx.compose.material3.Icon as M3Icon
import androidx.compose.material3.IconButton as M3IconButton
import androidx.compose.material3.ListItem as M3ListItem
import androidx.compose.material3.ListItemDefaults as M3ListItemDefaults
import androidx.compose.material3.MaterialTheme as M3MaterialTheme
import androidx.compose.material3.OutlinedTextField as M3OutlinedTextField
import androidx.compose.material3.RadioButton as M3RadioButton
import androidx.compose.material3.Switch as M3Switch
import androidx.compose.material3.Text as M3Text
import androidx.compose.material3.TextButton as M3TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.rotate
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import io.github.xinya28.nnuhelper.ui.icons.AppSymbol
import io.github.xinya28.nnuhelper.ui.theme.isMaterialStyle
import top.yukonga.miuix.kmp.basic.BasicComponent as MiuixBasicComponent
import top.yukonga.miuix.kmp.basic.Button as MiuixButton
import top.yukonga.miuix.kmp.basic.ButtonDefaults as MiuixButtonDefaults
import top.yukonga.miuix.kmp.basic.HorizontalDivider as MiuixHorizontalDivider
import top.yukonga.miuix.kmp.basic.IconButton as MiuixIconButton
import top.yukonga.miuix.kmp.basic.SmallTitle as MiuixSmallTitle
import top.yukonga.miuix.kmp.basic.Switch as MiuixSwitch
import top.yukonga.miuix.kmp.basic.TextField as MiuixTextField
import top.yukonga.miuix.kmp.basic.TextButton as MiuixTextButton
import top.yukonga.miuix.kmp.preference.ArrowPreference as MiuixArrowPreference
import top.yukonga.miuix.kmp.preference.CheckboxPreference as MiuixCheckboxPreference
import top.yukonga.miuix.kmp.preference.OverlayDropdownPreference as MiuixDropdownPreference
import top.yukonga.miuix.kmp.preference.RadioButtonPreference as MiuixRadioButtonPreference
import top.yukonga.miuix.kmp.preference.SwitchPreference as MiuixSwitchPreference
import top.yukonga.miuix.kmp.theme.LocalContentColor as MiuixLocalContentColor

/**
 * 样式感知控件薄封装：Miuix 样式原样使用 Miuix 组件；Material 样式严格改用 Material 3 组件
 * （Filled Button、TextButton、IconButton、OutlinedTextField、ListItem + Switch/RadioButton/Checkbox）。
 * 页面代码只需引用这里的组件，两套样式自动切换。
 */

@Composable
fun StyleButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
    content: @Composable RowScope.() -> Unit,
) {
    if (isMaterialStyle) {
        val cs = M3MaterialTheme.colorScheme
        val contentCol = if (enabled) cs.onPrimary else cs.onSurface.copy(alpha = 0.38f)
        M3Button(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            shape = M3ButtonDefaults.shape,
            colors = M3ButtonDefaults.buttonColors(
                containerColor = cs.primary,
                contentColor = cs.onPrimary,
                disabledContainerColor = cs.onSurface.copy(alpha = 0.12f),
                disabledContentColor = cs.onSurface.copy(alpha = 0.38f),
            ),
            contentPadding = M3ButtonDefaults.ContentPadding,
        ) {
            val scope = this
            CompositionLocalProvider(MiuixLocalContentColor provides contentCol) {
                scope.content()
            }
        }
    } else {
        MiuixButton(
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (primary) MiuixButtonDefaults.buttonColorsPrimary() else MiuixButtonDefaults.buttonColors(),
            content = content,
        )
    }
}

@Composable
fun StyleTextButton(
    text: String,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    primary: Boolean = false,
) {
    if (isMaterialStyle) {
        M3TextButton(onClick = onClick, modifier = modifier, enabled = enabled) {
            M3Text(text = text, style = M3MaterialTheme.typography.labelLarge)
        }
    } else {
        MiuixTextButton(
            text = text,
            onClick = onClick,
            modifier = modifier,
            enabled = enabled,
            colors = if (primary) MiuixButtonDefaults.textButtonColorsPrimary()
            else MiuixButtonDefaults.textButtonColors(),
        )
    }
}

@Composable
fun StyleIconButton(
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
    content: @Composable () -> Unit,
) {
    if (isMaterialStyle) {
        M3IconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    } else {
        MiuixIconButton(onClick = onClick, modifier = modifier, enabled = enabled, content = content)
    }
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
    if (isMaterialStyle) {
        M3OutlinedTextField(
            state = state,
            modifier = modifier,
            enabled = enabled,
            label = if (useLabelAsPlaceholder) null else {
                { M3Text(label, style = M3MaterialTheme.typography.bodySmall) }
            },
            placeholder = if (useLabelAsPlaceholder) {
                { M3Text(label, style = M3MaterialTheme.typography.bodyLarge) }
            } else null,
            trailingIcon = trailingIcon,
            lineLimits = lineLimits,
            shape = M3MaterialTheme.shapes.extraSmall,
        )
    } else {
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
}

/** 密码输入框（明文只在内存中，不回显）：Miuix TextField / Material OutlinedTextField。 */
@Composable
fun StylePasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (isMaterialStyle) {
        M3OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            modifier = modifier,
            enabled = enabled,
            placeholder = { M3Text(label, style = M3MaterialTheme.typography.bodyLarge) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = M3MaterialTheme.shapes.extraSmall,
        )
    } else {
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
}

/** 分组小标题：Material 样式使用 M3 titleSmall + primary 色。 */
@Composable
fun StyleSectionTitle(
    text: String,
    modifier: Modifier = Modifier,
) {
    if (isMaterialStyle) {
        M3Text(
            text = text,
            style = M3MaterialTheme.typography.titleSmall,
            color = M3MaterialTheme.colorScheme.primary,
            modifier = modifier
                .fillMaxWidth()
                .padding(start = 16.dp, end = 16.dp, top = 16.dp, bottom = 8.dp),
        )
    } else {
        MiuixSmallTitle(text = text, modifier = modifier)
    }
}

@Composable
private fun MaterialListItem(
    title: String,
    summary: String?,
    startAction: (@Composable () -> Unit)?,
    trailing: (@Composable () -> Unit)?,
    modifier: Modifier = Modifier,
) {
    M3ListItem(
        headlineContent = {
            M3Text(
                text = title,
                style = M3MaterialTheme.typography.bodyLarge,
                color = M3MaterialTheme.colorScheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
        },
        supportingContent = if (!summary.isNullOrEmpty()) {
            {
                M3Text(
                    text = summary,
                    style = M3MaterialTheme.typography.bodyMedium,
                    color = M3MaterialTheme.colorScheme.onSurfaceVariant,
                )
            }
        } else null,
        leadingContent = startAction,
        trailingContent = trailing,
        colors = M3ListItemDefaults.colors(
            containerColor = Color.Transparent,
            headlineColor = M3MaterialTheme.colorScheme.onSurface,
            supportingColor = M3MaterialTheme.colorScheme.onSurfaceVariant,
        ),
        modifier = modifier,
    )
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
    if (isMaterialStyle) {
        MaterialListItem(
            title = title,
            summary = summary,
            startAction = startAction,
            trailing = {
                M3Switch(
                    checked = checked,
                    onCheckedChange = null,
                    enabled = enabled,
                )
            },
            modifier = modifier.toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Switch,
                onValueChange = onCheckedChange,
            ),
        )
    } else {
        MiuixSwitchPreference(
            title = title,
            summary = summary,
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            startAction = startAction,
        )
    }
}

/**
 * 样式感知下拉设置项（KernelSU「界面风格」同款栏）：
 * - Miuix：OverlayDropdownPreference（右侧显示当前值 + 上下箭头，点开下拉勾选）；
 * - Material：M3 ListItem 行 + DropdownMenu。
 */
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
    if (!isMaterialStyle) {
        MiuixDropdownPreference(
            items = items,
            selectedIndex = selectedIndex,
            onSelectedIndexChange = onSelectedIndexChange,
            title = title,
            summary = summary,
            modifier = modifier,
            enabled = enabled,
        )
        return
    }
    val cs = M3MaterialTheme.colorScheme
    val typo = M3MaterialTheme.typography
    var expanded by remember { mutableStateOf(false) }
    val canOpen = enabled && items.isNotEmpty()
    val selectedLabel = items.getOrNull(selectedIndex)
    Box(modifier = modifier.fillMaxWidth()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(enabled = canOpen) { expanded = true }
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(2.dp),
            ) {
                M3Text(
                    text = title,
                    style = typo.bodyLarge,
                    color = if (canOpen) cs.onSurface else cs.onSurface.copy(alpha = 0.38f),
                )
                if (!summary.isNullOrBlank()) {
                    M3Text(
                        text = summary,
                        style = typo.bodyMedium,
                        color = if (canOpen) cs.onSurfaceVariant else cs.onSurface.copy(alpha = 0.38f),
                        maxLines = 2,
                    )
                }
            }
            M3Text(
                text = selectedLabel.orEmpty(),
                style = typo.bodyMedium,
                color = if (canOpen) cs.onSurfaceVariant else cs.onSurface.copy(alpha = 0.38f),
                maxLines = 1,
                modifier = Modifier.padding(start = 8.dp),
            )
            M3Icon(
                imageVector = AppSymbol.Arrow,
                contentDescription = null,
                tint = cs.onSurfaceVariant,
                modifier = Modifier
                    .padding(start = 4.dp)
                    .size(20.dp)
                    .rotate(90f),
            )
        }
        M3DropdownMenu(expanded = expanded, onDismissRequest = { expanded = false }) {
            items.forEachIndexed { index, item ->
                M3DropdownMenuItem(
                    text = {
                        M3Text(
                            text = item,
                            color = if (index == selectedIndex) cs.primary else cs.onSurface,
                        )
                    },
                    onClick = {
                        expanded = false
                        onSelectedIndexChange(index)
                    },
                )
            }
        }
    }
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
    if (isMaterialStyle) {
        MaterialListItem(
            title = title,
            summary = summary,
            startAction = startAction,
            trailing = {
                M3RadioButton(selected = selected, onClick = null, enabled = enabled)
            },
            modifier = modifier.selectable(
                selected = selected,
                enabled = enabled,
                role = Role.RadioButton,
                onClick = onClick,
            ),
        )
    } else {
        MiuixRadioButtonPreference(
            title = title,
            summary = summary,
            selected = selected,
            onClick = onClick,
            modifier = modifier,
            startAction = startAction,
        )
    }
}

@Composable
fun StyleCheckboxPreference(
    title: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (isMaterialStyle) {
        MaterialListItem(
            title = title,
            summary = null,
            startAction = null,
            trailing = {
                M3Checkbox(checked = checked, onCheckedChange = null, enabled = enabled)
            },
            modifier = modifier.toggleable(
                value = checked,
                enabled = enabled,
                role = Role.Checkbox,
                onValueChange = onCheckedChange,
            ),
        )
    } else {
        MiuixCheckboxPreference(
            title = title,
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
        )
    }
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
    if (isMaterialStyle) {
        MaterialListItem(
            title = title,
            summary = summary,
            startAction = startAction,
            trailing = {
                M3Icon(
                    imageVector = AppSymbol.Next,
                    contentDescription = null,
                    tint = M3MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.size(24.dp),
                )
            },
            modifier = modifier.clickable(enabled = enabled, onClick = onClick),
        )
    } else {
        MiuixArrowPreference(
            title = title,
            summary = summary,
            onClick = onClick,
            modifier = modifier,
            startAction = startAction,
        )
    }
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
    if (isMaterialStyle) {
        val rowModifier = if (onClick != null) {
            modifier.clickable(enabled = enabled, onClick = onClick)
        } else modifier
        MaterialListItem(
            title = title,
            summary = summary,
            startAction = startAction,
            trailing = if (endActions != null) {
                {
                    androidx.compose.foundation.layout.Row(
                        verticalAlignment = androidx.compose.ui.Alignment.CenterVertically,
                    ) {
                        endActions()
                    }
                }
            } else null,
            modifier = rowModifier,
        )
    } else {
        MiuixBasicComponent(
            title = title,
            summary = summary,
            startAction = startAction,
            endActions = endActions,
            onClick = onClick,
            modifier = modifier,
        )
    }
}


@Composable
fun StyleHorizontalDivider(
    modifier: Modifier = Modifier,
    color: Color = Color.Unspecified,
) {
    if (isMaterialStyle) {
        M3HorizontalDivider(
            modifier = modifier,
            color = if (color != Color.Unspecified) color else M3MaterialTheme.colorScheme.outlineVariant,
        )
    } else if (color != Color.Unspecified) {
        MiuixHorizontalDivider(modifier = modifier, color = color)
    } else {
        MiuixHorizontalDivider(modifier = modifier)
    }
}


@Composable
fun StyleSwitch(
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    modifier: Modifier = Modifier,
    enabled: Boolean = true,
) {
    if (isMaterialStyle) {
        M3Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    } else {
        MiuixSwitch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            modifier = modifier,
            enabled = enabled,
        )
    }
}
