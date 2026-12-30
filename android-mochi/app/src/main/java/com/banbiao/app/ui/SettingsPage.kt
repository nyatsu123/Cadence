package com.banbiao.app.ui

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import ui.feice.mochi.basic.MochiActivityIndicator
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSlider
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.picker.MochiColorWell
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.theme.MochiTheme
import com.banbiao.app.data.AppInfo
import com.banbiao.app.data.AppState
import com.banbiao.app.data.CadenceBackground
import com.banbiao.app.data.ThemeMode
import kotlin.math.roundToInt

private fun brightnessLabel(value: Float): String {
    val percent = (value.coerceIn(-0.35f, 0.35f) * 100f).roundToInt()
    return when {
        percent > 0 -> "+$percent%"
        percent < 0 -> "$percent%"
        else -> "0%"
    }
}

@Composable
private fun AckRow(
    title: String,
    subtitle: String,
    value: String,
    onClick: () -> Unit,
) {
    Row(
        Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Column(Modifier.weight(1f)) {
            Text(
                title,
                style = MochiTheme.textStyles.body,
                color = MochiTheme.colorScheme.onSurface,
            )
            Text(
                subtitle,
                style = MochiTheme.textStyles.footnote,
                color = MochiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(top = 2.dp),
            )
        }
        Row(verticalAlignment = Alignment.CenterVertically) {
            Text(
                value,
                style = MochiTheme.textStyles.footnote,
                color = MochiTheme.colorScheme.onSurfaceVariant,
            )
            Spacer(Modifier.width(6.dp))
            MochiIonicon("chevron-forward", size = 14.dp)
        }
    }
}

@Composable
internal fun SettingsPage(
    state: AppState,
    update: (AppState) -> Unit,
    changeTheme: (ThemeMode) -> Unit,
    dark: Boolean,
    checkingUpdate: Boolean,
    onCheckUpdate: () -> Unit,
) {
    val sheetState = rememberMochiSheetState()
    val uriHandler = LocalUriHandler.current
    var changelogOpen by remember { mutableStateOf(false) }

    LaunchedEffect(changelogOpen) {
        if (changelogOpen) sheetState.show()
    }

    MochiLazyLargeTitleScaffold(
        title = "设置",
        subtitle = "外观与应用信息",
        background = Color.Transparent,
    ) {
        item {
            MochiListSection(
                header = "外观",
                footer = "点击按钮切换浅色/深色；玫瑰强调色 + 灰度背景。",
            ) {
                MochiListCard {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "界面主题",
                                style = MochiTheme.textStyles.body,
                                color = MochiTheme.colorScheme.onSurface,
                            )
                            Text(
                                when (state.themeMode) {
                                    ThemeMode.System -> "当前：跟随系统（${if (dark) "深色" else "浅色"}）"
                                    ThemeMode.Light -> "当前：浅色"
                                    ThemeMode.Dark -> "当前：深色"
                                },
                                style = MochiTheme.textStyles.footnote,
                                color = MochiTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        MochiButton(
                            onClick = {
                                changeTheme(if (dark) ThemeMode.Light else ThemeMode.Dark)
                            },
                            style = MochiButtonStyle.ProminentGlass,
                        ) {
                            MochiIonicon(
                                if (dark) "sunny-outline" else "moon-outline",
                                size = 18.dp,
                            )
                            Spacer(Modifier.width(6.dp))
                            Text(if (dark) "浅色" else "深色")
                        }
                    }
                }
            }
        }
        item {
            val background = state.background
            MochiListSection(
                header = "背景",
                footer = "自定义背景只影响本机的外观；明暗度会同时调整卡片与文字底色。",
            ) {
                MochiListCard {
                    Row(
                        Modifier.fillMaxWidth().padding(16.dp),
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        Column(Modifier.weight(1f)) {
                            Text(
                                "自定义背景",
                                style = MochiTheme.textStyles.body,
                                color = MochiTheme.colorScheme.onSurface,
                            )
                            Text(
                                if (background.enabled) "已开启 · ${brightnessLabel(background.brightness)}" else "当前为默认背景",
                                style = MochiTheme.textStyles.footnote,
                                color = MochiTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.padding(top = 2.dp),
                            )
                        }
                        MochiSwitch(
                            checked = background.enabled,
                            onCheckedChange = { enabled ->
                                update(state.copy(background = background.copy(enabled = enabled)))
                            },
                        )
                    }
                    if (background.enabled) {
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Column(Modifier.weight(1f)) {
                                Text(
                                    "背景颜色",
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurface,
                                )
                                Text(
                                    "点击色块选择颜色",
                                    style = MochiTheme.textStyles.footnote,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.padding(top = 2.dp),
                                )
                            }
                            MochiColorWell(
                                color = Color(background.color),
                                onColorChange = { color ->
                                    update(
                                        state.copy(
                                            background = background.copy(color = color.toArgb()),
                                        ),
                                    )
                                },
                                supportsAlpha = false,
                                size = 36.dp,
                            )
                        }
                        Column(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp)) {
                            Row(
                                Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                Text(
                                    "明暗度",
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurface,
                                    modifier = Modifier.weight(1f),
                                )
                                Text(
                                    brightnessLabel(background.brightness),
                                    style = MochiTheme.textStyles.footnote,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            MochiSlider(
                                value = background.brightness,
                                onValueChange = { value ->
                                    update(
                                        state.copy(
                                            background = background.copy(
                                                brightness = value.coerceIn(-0.35f, 0.35f),
                                            ),
                                        ),
                                    )
                                },
                                valueRange = -0.35f..0.35f,
                                modifier = Modifier.fillMaxWidth().padding(top = 6.dp),
                            )
                        }
                        Row(
                            Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MochiButton(
                                onClick = { update(state.copy(background = CadenceBackground())) },
                                style = MochiButtonStyle.Glass,
                            ) {
                                Text("恢复默认背景")
                            }
                        }
                    }
                }
            }
        }
        item {
            MochiListSection(
                header = "鸣谢",
                footer = "点击作者或组件库打开 GitHub 页面",
            ) {
                AckRow(
                    title = "作者",
                    subtitle = "aioniaa",
                    value = "GitHub",
                    onClick = { uriHandler.openUri("https://github.com/aioniaa") },
                )
                AckRow(
                    title = "组件库",
                    subtitle = "mochi-compose · feice11",
                    value = "GitHub",
                    onClick = { uriHandler.openUri("https://github.com/feice11/mochi-compose") },
                )
                AckRow(
                    title = "开源许可证",
                    subtitle = "Apache License 2.0",
                    value = "查看",
                    onClick = { uriHandler.openUri("https://www.apache.org/licenses/LICENSE-2.0") },
                )
            }
        }
        item {
            MochiListSection(
                header = "关于",
                footer = "点击版本号检查更新",
            ) {
                MochiListRow(title = "应用", value = "Cadence")
                MochiListRow(
                    title = "版本",
                    value = if (checkingUpdate) "检查中…" else AppInfo.version,
                    enabled = !checkingUpdate,
                    trailing = {
                        if (checkingUpdate) {
                            MochiActivityIndicator(
                                size = 16.dp,
                                color = MochiTheme.colorScheme.primary,
                            )
                        } else {
                            MochiIonicon("chevron-forward", size = 14.dp)
                        }
                    },
                    onClick = onCheckUpdate,
                )
                MochiListRow(title = "配色", value = "玫瑰 + 灰度")
                MochiListRow(title = "数据", value = "仅保存在本机")
                MochiListRow(
                    title = "更新日志",
                    subtitle = "版本迭代与修复记录",
                    chevron = true,
                    onClick = { changelogOpen = true },
                )
            }
        }
    }

    MochiSheet(
        sheetState,
        onDismiss = { changelogOpen = false },
    ) {
        if (changelogOpen) {
            ChangelogSheet(sheetState)
        }
    }
}
