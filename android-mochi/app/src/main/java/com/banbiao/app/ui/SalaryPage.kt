package com.banbiao.app.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.background
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.selection.toggleable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.BlurredEdgeTreatment
import androidx.compose.ui.draw.blur
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import kotlinx.collections.immutable.persistentListOf
import kotlinx.collections.immutable.toImmutableList
import kotlinx.coroutines.delay
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiDialog
import ui.feice.mochi.basic.MochiDialogAction
import ui.feice.mochi.basic.MochiDialogActionRole
import ui.feice.mochi.basic.MochiDialogTextField
import ui.feice.mochi.basic.MochiDropdown
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiItem
import ui.feice.mochi.basic.MochiSegmentedControl
import ui.feice.mochi.basic.Text
import ui.feice.mochi.effect.content.MochiBlurCrossfade
import ui.feice.mochi.effect.content.MochiBlurText
import ui.feice.mochi.effect.content.MochiBlurTransitions
import ui.feice.mochi.effect.content.MochiCounterText
import ui.feice.mochi.effect.elastic.mochiPressDeform
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.list.MochiListDefaults
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.theme.MochiGraphics
import ui.feice.mochi.theme.MochiTheme
import com.banbiao.app.data.AppState

private const val MIN_SALARY_YEAR = 2000
private const val MAX_SALARY_YEAR = 2100
private const val MAX_SALARY_CENTS = 100_000_000_000L // 10 亿元
private val INPUT_AMOUNT = Regex("^\\d{0,9}(\\.\\d{0,2})?$")

private data class SalaryActionState(
    val current: Boolean,
    val showBack: Boolean,
    val showEdit: Boolean,
    val hasRecord: Boolean,
)

@Composable
internal fun SalaryPage(state: AppState, update: (AppState) -> Unit) {
    val today = LocalDate.now()
    var year by rememberSaveable { mutableIntStateOf(today.year) }
    var month by rememberSaveable { mutableIntStateOf(today.monthValue) }
    var mode by rememberSaveable { mutableIntStateOf(0) } // 0 月 / 1 年
    var editingKey by remember { mutableStateOf<String?>(null) }
    var openMenu by remember { mutableStateOf<String?>(null) }
    var totalHidden by rememberSaveable { mutableStateOf(false) }

    val total = state.totalSalary()
    val selectedMonthKey = AppState.salaryKey(year, month)
    val selectedTotal = if (mode == 0) state.salaryOf(selectedMonthKey) else state.salaryYear(year)
    val recordedMonths = state.salaryMonths(year)
    val currentPeriod = year == today.year && (mode == 1 || month == today.monthValue)
    val actionState = SalaryActionState(
        current = currentPeriod,
        showBack = !currentPeriod,
        showEdit = mode == 0,
        hasRecord = selectedTotal > 0,
    )
    val yearItems = remember {
        (MIN_SALARY_YEAR..MAX_SALARY_YEAR).map { MochiItem("${it}年") }.toImmutableList()
    }
    val monthItems = remember { (1..12).map { MochiItem("${it}月") }.toImmutableList() }

    MochiLazyLargeTitleScaffold(
        title = "工资",
        subtitle = "记录每一份到手的工资",
        background = Color.Transparent,
    ) {
        item {
            SalarySummary(
                total = total,
                months = state.salaries.size,
                hidden = totalHidden,
                onToggleHidden = { totalHidden = !totalHidden },
            )
        }
        item {
            MochiListSection(
                header = "按年月查询",
                footer = if (mode == 0) {
                    "按月只统计所选月份；切换到按年可以看全年合计。"
                } else {
                    "按年汇总所选年份中已记录的所有月份。"
                },
            ) {
                Column(Modifier.fillMaxWidth().padding(16.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            "查看范围",
                            style = MochiTheme.textStyles.body,
                            color = MochiTheme.colorScheme.onSurface,
                            modifier = Modifier.weight(1f),
                        )
                        MochiSegmentedControl(
                            selectedIndex = mode,
                            onSelect = { mode = it },
                            items = persistentListOf("按月", "按年"),
                            modifier = Modifier.width(150.dp),
                        )
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(
                        Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        MochiIconButton(
                            onClick = {
                                if (mode == 0) {
                                    if (month == 1) {
                                        if (year > MIN_SALARY_YEAR) {
                                            year--
                                            month = 12
                                        }
                                    } else {
                                        month--
                                    }
                                } else if (year > MIN_SALARY_YEAR) {
                                    year--
                                }
                            },
                        ) { MochiIonicon("chevron-back", size = 20.dp) }

                        MochiDropdown(
                            expanded = openMenu == "year",
                            onExpandedChange = { openMenu = if (it) "year" else null },
                            items = yearItems,
                            onItemClick = { index ->
                                year = MIN_SALARY_YEAR + index
                            },
                            selectedIndex = year - MIN_SALARY_YEAR,
                            buttonPadding = PaddingValues(horizontal = 12.dp),
                        ) {
                            Text(
                                "${year}年",
                                style = MochiTheme.textStyles.body,
                                color = MochiTheme.colorScheme.onSurface,
                            )
                            Spacer(Modifier.width(4.dp))
                            MochiIonicon(
                                "chevron-down",
                                size = 16.dp,
                                tint = MochiTheme.colorScheme.onSurfaceVariant,
                            )
                        }

                        if (mode == 0) {
                            MochiDropdown(
                                expanded = openMenu == "month",
                                onExpandedChange = { openMenu = if (it) "month" else null },
                                items = monthItems,
                                onItemClick = { index ->
                                    month = index + 1
                                },
                                selectedIndex = month - 1,
                                buttonPadding = PaddingValues(horizontal = 12.dp),
                            ) {
                                MochiCounterText(
                                    value = month.toLong(),
                                    style = MochiTheme.textStyles.body,
                                    color = MochiTheme.colorScheme.onSurface,
                                    format = { "${it}月" },
                                )
                                Spacer(Modifier.width(4.dp))
                                MochiIonicon(
                                    "chevron-down",
                                    size = 16.dp,
                                    tint = MochiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                        }

                        MochiIconButton(
                            onClick = {
                                if (mode == 0) {
                                    if (month == 12) {
                                        if (year < MAX_SALARY_YEAR) {
                                            year++
                                            month = 1
                                        }
                                    } else {
                                        month++
                                    }
                                } else if (year < MAX_SALARY_YEAR) {
                                    year++
                                }
                            },
                        ) { MochiIonicon("chevron-forward", size = 20.dp) }
                    }
                    Column(
                        Modifier.fillMaxWidth().padding(top = 20.dp, bottom = 28.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                    ) {
                        MochiCounterText(
                            text = formatSalary(selectedTotal),
                            direction = 1,
                            style = MochiTheme.textStyles.titleLarge.copy(
                                fontSize = if (formatSalary(selectedTotal).length > 14) 24.sp else 30.sp,
                                fontWeight = FontWeight.Bold,
                            ),
                            color = MochiTheme.colorScheme.primary,
                        )
                        Text(
                            if (mode == 0) {
                                if (selectedTotal > 0) "已记录" else "这个月还没有记录"
                            } else {
                                "${recordedMonths.size} 个月有记录"
                            },
                            style = MochiTheme.textStyles.footnote,
                            color = MochiTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.padding(top = 2.dp),
                        )
                    }
                    MochiBlurCrossfade(
                        targetState = actionState,
                        transition = MochiBlurTransitions.Replace,
                        modifier = Modifier.fillMaxWidth(),
                    ) { actions ->
                        if (actions.showBack || actions.showEdit) {
                            Row(
                                Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                if (actions.showBack) {
                                    MochiButton(
                                        onClick = {
                                            mode = 0
                                            year = today.year
                                            month = today.monthValue
                                        },
                                        style = MochiButtonStyle.Glass,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text("回到本月")
                                    }
                                }
                                if (actions.showEdit) {
                                    MochiButton(
                                        onClick = { editingKey = selectedMonthKey },
                                        style = MochiButtonStyle.Glass,
                                        modifier = Modifier.weight(1f),
                                    ) {
                                        Text(
                                            when {
                                                actions.hasRecord && actions.current -> "修改这个月的工资"
                                                actions.hasRecord -> "修改"
                                                actions.current -> "录入这个月的工资"
                                                else -> "录入"
                                            },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        item {
            MochiCounterText(
                value = year.toLong(),
                style = MochiTheme.textStyles.navTitle,
                color = MochiTheme.colorScheme.onSurfaceVariant,
                format = { "${it}年明细" },
                modifier = Modifier
                    .padding(horizontal = MochiListDefaults.TextRowPadding)
                    .padding(bottom = MochiListDefaults.HeaderGap),
            )
            MochiListSection(
                header = null,
                footer = "工资仅保存在本机，卸载应用会一并删除。",
            ) {
                if (recordedMonths.isEmpty()) {
                    MochiListRow(
                        title = "还没有记录",
                        subtitle = "在首页底部记录当月工资",
                    )
                } else {
                    recordedMonths.forEach { (recordedMonth, cents) ->
                        MochiListRow(
                            title = "${recordedMonth}月",
                            subtitle = if (recordedMonth == today.monthValue && year == today.year) {
                                "本月 · 点击修改"
                            } else {
                                "点击修改"
                            },
                            chevron = true,
                            trailing = { SalaryAmountCell(cents) },
                            onClick = {
                                editingKey = AppState.salaryKey(year, recordedMonth)
                            },
                        )
                    }
                }
            }
        }
    }

    editingKey?.let { key ->
        SalaryEntryDialog(
            monthKey = key,
            initialCents = state.salaryOf(key),
            onDismiss = { editingKey = null },
            onSave = { cents ->
                update(state.withSalary(key, cents))
            },
        )
    }
}

@Composable
private fun SalarySummary(
    total: Long,
    months: Int,
    hidden: Boolean,
    onToggleHidden: () -> Unit,
) {
    val scheme = MochiTheme.colorScheme
    val amountText = formatSalary(total)
    val amountStyle = MochiTheme.textStyles.displaySmall.copy(
        fontSize = when {
            amountText.length > 17 -> 22.sp
            amountText.length > 14 -> 28.sp
            else -> 36.sp
        },
        fontWeight = FontWeight.Bold,
    )
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = MochiListDefaults.TextRowPadding)
            .padding(top = 8.dp, bottom = 24.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Box(
            modifier = Modifier
                .toggleable(
                    value = !hidden,
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    role = Role.Switch,
                    onValueChange = { onToggleHidden() },
                )
                .mochiPressDeform()
                .padding(horizontal = 16.dp, vertical = 8.dp),
            contentAlignment = Alignment.Center,
        ) {
            if (hidden) {
                BlurredAmount(text = amountText, style = amountStyle, color = scheme.onSurface)
            } else {
                MochiCounterText(
                    text = amountText,
                    direction = 1,
                    style = amountStyle,
                    color = scheme.onSurface,
                )
            }
        }
        Spacer(Modifier.height(10.dp))
        Text(
            if (months == 0) {
                "还没有记录，去首页底部记一笔"
            } else {
                "已记录 $months 个月 · 每一笔都算数"
            },
            style = MochiTheme.textStyles.footnote.copy(textAlign = TextAlign.Center),
            color = scheme.onSurfaceVariant,
        )
    }
}

/**
 * 隐私状态下的金额：真实数字按原位数模糊，字数和宽度都不变，不换成圆点。
 * Android 12 以下没有 RenderEffect，用几层错开的描影叠出看不清的字形。
 */
@Composable
private fun BlurredAmount(text: String, style: TextStyle, color: Color) {
    if (MochiGraphics.blur) {
        Text(
            text = text,
            style = style,
            color = color.copy(alpha = 0.86f),
            modifier = Modifier.blur(
                radius = 10.dp * MochiGraphics.blurScale,
                edgeTreatment = BlurredEdgeTreatment.Unbounded,
            ),
        )
        return
    }
    Box {
        listOf(
            -2.6f to 0f, 2.6f to 0f, 0f to -2f, 0f to 2f,
            -1.8f to -1.4f, 1.8f to 1.4f, -1.8f to 1.4f, 1.8f to -1.4f, 0f to 0f,
        ).forEach { (dx, dy) ->
            Text(
                text = text,
                style = style,
                color = color.copy(alpha = 0.26f),
                modifier = Modifier.offset(x = dx.dp, y = dy.dp),
            )
        }
    }
}

/** 列表行里居中的工资金额：固定宽度，水平、垂直都居中。 */
@Composable
private fun SalaryAmountCell(cents: Long) {
    val colors = MochiListDefaults.colors()
    Box(
        modifier = Modifier.width(SalaryAmountWidth),
        contentAlignment = Alignment.Center,
    ) {
        MochiBlurText(
            text = formatSalary(cents),
            style = MochiTheme.textStyles.body,
            color = colors.secondary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            contentAlignment = Alignment.Center,
        )
    }
}

private val SalaryAmountWidth = 108.dp

@Composable
internal fun SalaryEntryDialog(
    monthKey: String,
    initialCents: Long,
    onDismiss: () -> Unit,
    onSave: (Long) -> Unit,
) {
    var visible by remember(monthKey) { mutableStateOf(true) }
    var value by remember(monthKey) {
        mutableStateOf(
            if (initialCents > 0) {
                BigDecimal.valueOf(initialCents, 2).toPlainString()
            } else {
                ""
            },
        )
    }
    LaunchedEffect(visible) {
        if (!visible) {
            delay(600)
            onDismiss()
        }
    }
    BackHandler(enabled = visible) { visible = false }
    val cents = parseSalaryInput(value)
    val error = when {
        value.isNotBlank() && cents == null -> "请输入有效金额"
        cents != null && cents > MAX_SALARY_CENTS -> "金额过大"
        else -> null
    }
    val canSave = cents != null && error == null
    val year = monthKey.substringBefore('-').toIntOrNull() ?: 0
    val month = monthKey.substringAfter('-').toIntOrNull() ?: 0

    MochiDialog(
        visible = visible,
        onDismissRequest = { if (visible) visible = false },
        title = "记录 ${year}年${month}月工资",
        message = "输入实际到手的金额，数据只保存在本机。",
        actions = persistentListOf(
            MochiDialogAction(
                label = "取消",
                role = MochiDialogActionRole.Cancel,
                enabled = true,
                onClick = { if (visible) visible = false },
            ),
            MochiDialogAction(
                label = "保存",
                role = MochiDialogActionRole.Default,
                enabled = canSave,
                onClick = {
                    val amount = cents
                    if (visible && amount != null) {
                        onSave(amount)
                        visible = false
                    }
                },
            ),
        ),
        content = {
            MochiDialogTextField(
                value = value,
                onValueChange = { input ->
                    val cleaned = input.replace(",", "").replace("，", "")
                    if (cleaned.isBlank() || cleaned.matches(INPUT_AMOUNT)) {
                        value = cleaned
                    }
                },
                placeholder = "例如 12000",
                error = error,
                keyboardOptions = KeyboardOptions(
                    keyboardType = KeyboardType.Decimal,
                    imeAction = ImeAction.Done,
                ),
                keyboardActions = KeyboardActions(
                    onDone = {
                        val amount = cents
                        if (visible && amount != null) {
                            onSave(amount)
                            visible = false
                        }
                    },
                ),
            )
            Text(
                "单位：元，可输入两位小数。输入 0 可清除这个月的记录。",
                style = MochiTheme.textStyles.footnote.copy(textAlign = TextAlign.Center),
                color = MochiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        },
    )
}

internal fun formatSalary(cents: Long): String {
    val safe = cents.coerceAtLeast(0L)
    val yuan = safe / 100
    val fen = (safe % 100).toInt()
    return "¥${groupDigits(yuan)}.${fen.toString().padStart(2, '0')}"
}

private fun groupDigits(value: Long): String =
    value.toString().reversed().chunked(3).joinToString(",").reversed()

private fun parseSalaryInput(value: String): Long? {
    val text = value.trim()
    if (text.isBlank() || text == ".") return null
    val amount = text.toBigDecimalOrNull() ?: return null
    if (amount < BigDecimal.ZERO) return null
    return runCatching {
        amount.movePointRight(2).setScale(0, RoundingMode.HALF_UP).longValueExact()
    }.getOrNull()
}
