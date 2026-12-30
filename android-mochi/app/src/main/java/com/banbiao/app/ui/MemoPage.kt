package com.banbiao.app.ui

import android.Manifest
import android.app.AlarmManager
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.provider.Settings
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.animation.expandVertically
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.shrinkVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.banbiao.app.data.AppState
import com.banbiao.app.data.Memo
import ui.feice.mochi.basic.MochiBarButton
import ui.feice.mochi.basic.MochiBarIconButton
import ui.feice.mochi.basic.MochiButton
import ui.feice.mochi.basic.MochiButtonStyle
import ui.feice.mochi.basic.MochiCheckbox
import ui.feice.mochi.basic.MochiIconButton
import ui.feice.mochi.basic.MochiSheet
import ui.feice.mochi.basic.MochiSwitch
import ui.feice.mochi.basic.MochiTextField
import ui.feice.mochi.basic.MochiToastHost
import ui.feice.mochi.basic.Text
import ui.feice.mochi.basic.rememberMochiSheetState
import ui.feice.mochi.basic.rememberMochiToastState
import ui.feice.mochi.icons.MochiIonicon
import ui.feice.mochi.list.MochiListCard
import ui.feice.mochi.list.MochiListRow
import ui.feice.mochi.list.MochiListSection
import ui.feice.mochi.navigation.MochiLazyLargeTitleScaffold
import ui.feice.mochi.picker.MochiTime
import ui.feice.mochi.picker.MochiTimePicker
import ui.feice.mochi.theme.MochiTheme
import java.time.Instant
import java.time.LocalDate
import java.time.LocalTime
import java.time.ZoneId
import java.util.UUID

private data class MemoEditTarget(
    val memo: Memo?,
    val parentId: String?,
    val parentTitle: String?,
)

@Composable
internal fun MemoPage(state: AppState, update: (AppState) -> Unit) {
    val today = LocalDate.now()
    var selectedKey by rememberSaveable { mutableStateOf(today.toString()) }
    var expandedTasks by rememberSaveable { mutableStateOf(emptyList<String>()) }
    var pendingOpen by rememberSaveable { mutableStateOf(true) }
    var doneOpen by rememberSaveable { mutableStateOf(false) }
    var target by remember { mutableStateOf<MemoEditTarget?>(null) }
    var sheetOpen by remember { mutableStateOf(false) }
    val sheetState = rememberMochiSheetState(initial = ui.feice.mochi.basic.MochiSheetDetent.Large)
    val toast = rememberMochiToastState()
    val context = LocalContext.current
    val selectedDate = runCatching { LocalDate.parse(selectedKey) }.getOrDefault(today)
    val memos = state.memosOn(selectedKey)
    val roots = memos.filter { it.parentId == null }
    val pendingRoots = roots.filterNot { it.done }.sortedByDescending { it.flag }
    val doneRoots = roots.filter { it.done }.sortedByDescending { it.flag }
    val pending = memos.count { !it.done }
    val done = memos.size - pending
    val expandedSet = expandedTasks.toSet()

    val notificationPermission = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission(),
    ) { granted ->
        toast.show(if (granted) "提醒通知已开启" else "提醒已保存，请在系统设置中允许通知")
    }

    fun openEditor(next: MemoEditTarget) {
        target = next
        sheetOpen = true
    }

    fun toggleExpanded(id: String) {
        expandedTasks = if (id in expandedSet) expandedTasks - id else expandedTasks + id
    }

    val toggleTodo: (Memo) -> Unit = { memo ->
        update(state.toggleMemo(selectedKey, memo.id))
        toast.show(if (memo.done) "已恢复这项" else "已完成")
    }
    val editTodo: (Memo) -> Unit = { memo ->
        openEditor(
            MemoEditTarget(
                memo = memo,
                parentId = memo.parentId,
                parentTitle = memos.firstOrNull { it.id == memo.parentId }?.text,
            ),
        )
    }
    val addChild: (Memo) -> Unit = { memo ->
        expandedTasks = (expandedTasks + memo.id).distinct()
        openEditor(MemoEditTarget(memo = null, parentId = memo.id, parentTitle = memo.text))
    }

    LaunchedEffect(sheetOpen) {
        if (sheetOpen) sheetState.show() else sheetState.hide()
    }

    Box(Modifier.fillMaxWidth()) {
        MochiLazyLargeTitleScaffold(
            title = "备忘",
            subtitle = "像 TodoList 一样，把事情一件件收好",
            background = Color.Transparent,
        ) {
            item {
                MochiListSection(header = "清单日期") {
                    MochiListCard {
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            MochiIconButton(
                                onClick = { selectedKey = selectedDate.minusDays(1).toString() },
                                style = MochiButtonStyle.Glass,
                                size = 36.dp,
                            ) { MochiIonicon("chevron-back", size = 18.dp) }
                            Column(
                                modifier = Modifier.weight(1f),
                                horizontalAlignment = Alignment.CenterHorizontally,
                            ) {
                                Text(
                                    dateLabel(selectedDate),
                                    style = MochiTheme.textStyles.navTitle,
                                )
                                Text(
                                    when {
                                        memos.isEmpty() -> "今天还没有待办"
                                        pending == 0 -> "全部完成 · $done 项"
                                        else -> "$pending 项待办 · $done 项完成"
                                    },
                                    style = MochiTheme.textStyles.footnote,
                                    color = MochiTheme.colorScheme.onSurfaceVariant,
                                )
                            }
                            MochiIconButton(
                                onClick = { selectedKey = selectedDate.plusDays(1).toString() },
                                style = MochiButtonStyle.Glass,
                                size = 36.dp,
                            ) { MochiIonicon("chevron-forward", size = 18.dp) }
                        }
                        if (selectedDate != today) {
                            MochiListRow(
                                title = "回到今天",
                                leading = { MochiIonicon("calendar-outline", size = 18.dp) },
                                onClick = { selectedKey = today.toString() },
                            )
                        }
                    }
                }
            }

            item {
                TodoSection(
                    title = "待办",
                    count = pending,
                    expanded = pendingOpen,
                    onToggle = { pendingOpen = !pendingOpen },
                ) {
                    if (pendingRoots.isEmpty()) {
                        EmptyRow(
                            title = "没有未完成的事",
                            subtitle = "点下面添加一条，或去已完成里看看",
                            onClick = { openEditor(MemoEditTarget(null, null, null)) },
                        )
                    } else {
                        pendingRoots.forEach { memo ->
                            TodoBranch(
                                memo = memo,
                                depth = 0,
                                all = memos,
                                expanded = expandedSet,
                                onToggle = toggleTodo,
                                onExpand = { id -> toggleExpanded(id) },
                                onEdit = editTodo,
                                onAddChild = addChild,
                            )
                        }
                    }
                    AddRow(
                        label = "添加待办",
                        depth = 0,
                        onClick = { openEditor(MemoEditTarget(null, null, null)) },
                    )
                }
            }

            item {
                TodoSection(
                    title = "已完成",
                    count = done,
                    expanded = doneOpen,
                    onToggle = { doneOpen = !doneOpen },
                ) {
                    if (doneRoots.isEmpty()) {
                        EmptyRow(
                            title = "还没有完成的事",
                            subtitle = "完成的待办会收在这里",
                            onClick = null,
                        )
                    } else {
                        doneRoots.forEach { memo ->
                            TodoBranch(
                                memo = memo,
                                depth = 0,
                                all = memos,
                                expanded = expandedSet,
                                onToggle = toggleTodo,
                                onExpand = { id -> toggleExpanded(id) },
                                onEdit = editTodo,
                                onAddChild = addChild,
                            )
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(24.dp)) }
        }

        MochiSheet(
            state = sheetState,
            onDismiss = {
                sheetOpen = false
                target = null
            },
        ) {
            target?.let { editing ->
                MemoEditorSheet(
                    dateKey = selectedKey,
                    initial = editing.memo,
                    parentId = editing.parentId,
                    parentTitle = editing.parentTitle,
                    onDismiss = {
                        sheetOpen = false
                        target = null
                    },
                    onSave = { text, notes, flag, remindAt ->
                        val base = editing.memo
                            ?: Memo(
                                id = UUID.randomUUID().toString(),
                                text = text,
                                parentId = editing.parentId,
                            )
                        update(
                            state.withMemo(
                                selectedKey,
                                base.copy(
                                    text = text,
                                    notes = notes,
                                    flag = flag,
                                    remindAt = remindAt,
                                    parentId = editing.memo?.parentId ?: editing.parentId,
                                ),
                            ),
                        )
                        if (remindAt > 0L &&
                            Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
                            ContextCompat.checkSelfPermission(
                                context,
                                Manifest.permission.POST_NOTIFICATIONS,
                            ) != PackageManager.PERMISSION_GRANTED
                        ) {
                            notificationPermission.launch(Manifest.permission.POST_NOTIFICATIONS)
                        }
                        toast.show(if (remindAt > 0L) "待办已保存，提醒已安排" else "待办已保存")
                        sheetOpen = false
                        target = null
                    },
                    onDelete = {
                        editing.memo?.let { memo ->
                            update(state.removeMemo(selectedKey, memo.id))
                            toast.show("已删除待办及其子项")
                        }
                        sheetOpen = false
                        target = null
                    },
                )
            }
        }
        MochiToastHost(toast)
    }
}

@Composable
private fun TodoSection(
    title: String,
    count: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    content: @Composable () -> Unit,
) {
    Column(Modifier.fillMaxWidth().padding(top = 14.dp)) {
        SectionHeader(title = title, count = count, expanded = expanded, onClick = onToggle)
        AnimatedVisibility(
            visible = expanded,
            enter = expandVertically(tween(200)) + fadeIn(tween(160)),
            exit = shrinkVertically(tween(180)) + fadeOut(tween(120)),
        ) {
            MochiListSection(header = null) {
                MochiListCard(showDividers = false) {
                    content()
                }
            }
        }
    }
}

@Composable
private fun SectionHeader(
    title: String,
    count: Int,
    expanded: Boolean,
    onClick: () -> Unit,
) {
    val scheme = MochiTheme.colorScheme
    val degree by animateFloatAsState(
        // chevron-back points left; 180deg folds it to "collapsed" (right),
        // 270deg folds it to "expanded" (down), matching a tree disclosure control.
        targetValue = if (expanded) 270f else 180f,
        animationSpec = tween(200),
        label = "todo-section-chevron",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(androidx.compose.foundation.shape.RoundedCornerShape(12.dp))
            .clickable(role = Role.Button, onClick = onClick)
            .padding(horizontal = 6.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Text(title, style = MochiTheme.textStyles.navTitle, color = scheme.onSurface)
        Spacer(Modifier.width(8.dp))
        Text(
            "$count",
            style = MochiTheme.textStyles.footnote,
            color = scheme.onSurfaceVariant,
        )
        Spacer(Modifier.weight(1f))
        MochiIonicon(
            "chevron-back",
            size = 15.dp,
            tint = scheme.onSurfaceVariant,
            modifier = Modifier
                .padding(end = 4.dp)
                .graphicsLayer { rotationZ = degree },
        )
    }
}

@Composable
private fun TodoBranch(
    memo: Memo,
    depth: Int,
    all: List<Memo>,
    expanded: Set<String>,
    onToggle: (Memo) -> Unit,
    onExpand: (String) -> Unit,
    onEdit: (Memo) -> Unit,
    onAddChild: (Memo) -> Unit,
) {
    val children = all
        .filter { it.parentId == memo.id }
        .sortedWith(compareByDescending<Memo> { it.flag }.thenBy { it.done })
    val open = memo.id in expanded
    Column(Modifier.fillMaxWidth()) {
        TodoRow(
            memo = memo,
            depth = depth,
            childCount = children.size,
            expanded = open,
            onToggle = { onToggle(memo) },
            onExpand = { onExpand(memo.id) },
            onEdit = { onEdit(memo) },
            onAddChild = { onAddChild(memo) },
        )
        AnimatedVisibility(
            visible = open && children.isNotEmpty(),
            enter = expandVertically(tween(180)) + fadeIn(tween(140)),
            exit = shrinkVertically(tween(160)) + fadeOut(tween(100)),
        ) {
            Column {
                children.forEach { child ->
                    TodoBranch(
                        memo = child,
                        depth = depth + 1,
                        all = all,
                        expanded = expanded,
                        onToggle = onToggle,
                        onExpand = onExpand,
                        onEdit = onEdit,
                        onAddChild = onAddChild,
                    )
                }
                AddRow(label = "添加子项", depth = depth + 1, onClick = { onAddChild(memo) })
            }
        }
    }
}

@Composable
private fun TodoRow(
    memo: Memo,
    depth: Int,
    childCount: Int,
    expanded: Boolean,
    onToggle: () -> Unit,
    onExpand: () -> Unit,
    onEdit: () -> Unit,
    onAddChild: () -> Unit,
) {
    val scheme = MochiTheme.colorScheme
    val degree by animateFloatAsState(
        targetValue = if (expanded) 270f else 180f,
        animationSpec = tween(180),
        label = "todo-row-chevron",
    )
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = 12.dp + (depth * 16).dp,
                end = 6.dp,
                top = 8.dp,
                bottom = 8.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MochiCheckbox(checked = memo.done, onCheckedChange = { onToggle() })
        Spacer(Modifier.width(10.dp))
        Column(
            modifier = Modifier
                .weight(1f)
                .clip(androidx.compose.foundation.shape.RoundedCornerShape(10.dp))
                .clickable(role = Role.Button, onClick = onEdit)
                .padding(vertical = 4.dp),
        ) {
            Text(
                memo.text,
                style = MochiTheme.textStyles.body.copy(
                    textDecoration = if (memo.done) TextDecoration.LineThrough else null,
                ),
                color = if (memo.done) scheme.onSurfaceVariant else scheme.onSurface,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
            )
            val subtitle = memoSubtitle(memo, childCount)
            if (subtitle.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    subtitle,
                    style = MochiTheme.textStyles.footnote,
                    color = scheme.onSurfaceVariant,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
        if (memo.flag == 1 && !memo.done) {
            MochiIonicon("flag", size = 12.dp, tint = scheme.primary)
            Spacer(Modifier.width(4.dp))
        }
        if (childCount > 0) {
            Box(
                modifier = Modifier
                    .size(32.dp)
                    .clip(CircleShape)
                    .clickable(role = Role.Button, onClick = onExpand),
                contentAlignment = Alignment.Center,
            ) {
                MochiIonicon(
                    "chevron-back",
                    size = 15.dp,
                    tint = scheme.onSurfaceVariant,
                    modifier = Modifier.graphicsLayer { rotationZ = degree },
                )
            }
        } else if (!memo.done) {
            MochiIconButton(
                onClick = onAddChild,
                style = MochiButtonStyle.Glass,
                size = 30.dp,
            ) { MochiIonicon("add", size = 15.dp) }
        } else {
            Spacer(Modifier.width(30.dp))
        }
    }
}

@Composable
private fun AddRow(label: String, depth: Int, onClick: () -> Unit) {
    val scheme = MochiTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(role = Role.Button, onClick = onClick)
            .padding(
                start = 52.dp + (depth * 16).dp,
                end = 16.dp,
                top = 10.dp,
                bottom = 10.dp,
            ),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MochiIonicon("add", size = 16.dp, tint = scheme.primary)
        Spacer(Modifier.width(8.dp))
        Text(label, style = MochiTheme.textStyles.body, color = scheme.primary)
    }
}

@Composable
private fun EmptyRow(title: String, subtitle: String, onClick: (() -> Unit)?) {
    val scheme = MochiTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .then(if (onClick != null) Modifier.clickable(role = Role.Button, onClick = onClick) else Modifier)
            .padding(horizontal = 16.dp, vertical = 14.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        MochiIonicon("checkmark-circle-outline", size = 22.dp, tint = scheme.onSurfaceVariant)
        Spacer(Modifier.width(10.dp))
        Column {
            Text(title, style = MochiTheme.textStyles.body, color = scheme.onSurface)
            Text(subtitle, style = MochiTheme.textStyles.footnote, color = scheme.onSurfaceVariant)
        }
    }
}

private fun memoSubtitle(memo: Memo, childCount: Int): String {
    val parts = buildList {
        if (childCount > 0) add("$childCount 个子项")
        if (!memo.done && memo.remindAt > 0L) {
            val time = Instant.ofEpochMilli(memo.remindAt)
                .atZone(ZoneId.systemDefault())
                .toLocalTime()
            add("%02d:%02d 提醒".format(time.hour, time.minute))
        }
        if (memo.notes.isNotBlank()) add(memo.notes.lineSequence().firstOrNull().orEmpty())
    }
    return parts.joinToString(" · ")
}

private fun dateLabel(date: LocalDate): String {
    val week = when (date.dayOfWeek.value) {
        1 -> "周一"
        2 -> "周二"
        3 -> "周三"
        4 -> "周四"
        5 -> "周五"
        6 -> "周六"
        else -> "周日"
    }
    return "${date.monthValue}月${date.dayOfMonth}日 $week"
}

@Composable
private fun MemoEditorSheet(
    dateKey: String,
    initial: Memo?,
    parentId: String?,
    parentTitle: String?,
    onDismiss: () -> Unit,
    onSave: (String, String, Int, Long) -> Unit,
    onDelete: () -> Unit,
) {
    val now = LocalTime.now()
    var text by remember(initial, parentId) { mutableStateOf(initial?.text.orEmpty()) }
    var notes by remember(initial, parentId) { mutableStateOf(initial?.notes.orEmpty()) }
    var important by remember(initial, parentId) { mutableStateOf(initial?.flag == 1) }
    var reminderOn by remember(initial, parentId) {
        mutableStateOf(initial?.remindAt?.let { it > System.currentTimeMillis() } == true)
    }
    val initialTime = remember(initial, parentId) {
        initial?.remindAt?.takeIf { it > 0L }?.let {
            Instant.ofEpochMilli(it).atZone(ZoneId.systemDefault()).toLocalTime()
        } ?: now.plusHours(1).withMinute(0)
    }
    var time by remember(initial, parentId) {
        mutableStateOf(MochiTime(initialTime.hour, initialTime.minute))
    }
    val date = remember(dateKey) { runCatching { LocalDate.parse(dateKey) }.getOrDefault(LocalDate.now()) }
    val remindAt = date.atTime(time.hour, time.minute)
        .atZone(ZoneId.systemDefault())
        .toInstant()
        .toEpochMilli()
    val future = remindAt > System.currentTimeMillis()
    val canSave = text.isNotBlank() && (!reminderOn || future)
    val context = LocalContext.current
    val exactAlarmAllowed = Build.VERSION.SDK_INT < 31 ||
        context.getSystemService(AlarmManager::class.java)?.canScheduleExactAlarms() == true

    CadenceSheetScaffold(
        title = if (initial == null) "新建待办" else "编辑待办",
        navigationIcon = {
            MochiBarIconButton(
                onClick = onDismiss,
                navId = "memo.page.close",
                contentKey = "close",
            ) { MochiIonicon("close", size = 20.dp) }
        },
        actions = {
            MochiBarButton(
                "保存",
                enabled = canSave,
                onClick = { onSave(text, notes, if (important) 1 else 0, if (reminderOn) remindAt else 0L) },
            )
        },
    ) {
        if (parentTitle != null) {
            MochiListSection(header = "位置") {
                MochiListCard {
                    MochiListRow(
                        title = "子项",
                        subtitle = "添加到「$parentTitle」下面",
                        leading = { MochiIonicon("return-down-forward", size = 18.dp) },
                    )
                }
            }
        }
        MochiListSection(
            header = "内容",
            footer = "标题最多 120 字，备注最多 1000 字，只保存在本机。",
        ) {
            MochiListCard {
                MochiTextField(
                    value = text,
                    onValueChange = { text = it.take(120) },
                    placeholder = "例如：交班前检查设备",
                    singleLine = true,
                    maxLength = 120,
                    clearButton = false,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                )
                MochiTextField(
                    value = notes,
                    onValueChange = { notes = it.take(1000) },
                    placeholder = "备注（可选）",
                    singleLine = false,
                    maxLines = 4,
                    maxLength = 1000,
                    clearButton = false,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                )
            }
        }
        MochiListSection(header = "标记") {
            MochiListCard {
                MochiListRow(
                    title = "重要",
                    subtitle = "在待办里优先显示",
                    leading = { MochiIonicon("flag", size = 18.dp) },
                    trailing = {
                        MochiSwitch(checked = important, onCheckedChange = { important = it })
                    },
                )
            }
        }
        MochiListSection(
            header = "提醒",
            footer = if (reminderOn && !future) "这个时间已经过去了，请换一个时间。" else "到点会发一条通知；应用不需要保持打开。",
        ) {
            MochiListCard {
                MochiListRow(
                    title = "定时提醒",
                    subtitle = if (reminderOn) {
                        "今天 ${"%02d:%02d".format(time.hour, time.minute)}"
                    } else {
                        "关闭"
                    },
                    trailing = {
                        MochiSwitch(
                            checked = reminderOn,
                            onCheckedChange = { reminderOn = it },
                        )
                    },
                )
                if (reminderOn) {
                    MochiTimePicker(
                        time = time,
                        onTimeChange = { time = it },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 8.dp),
                    )
                }
            }
        }
        if (reminderOn && !exactAlarmAllowed) {
            Text(
                "系统尚未允许精确闹钟，提醒可能延迟几分钟。",
                style = MochiTheme.textStyles.footnote,
                color = MochiTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp),
            )
            MochiButton(
                onClick = {
                    val packageUri = Uri.fromParts(
                        "package",
                        context.applicationContext.packageName,
                        null,
                    )
                    val opened = runCatching {
                        context.startActivity(
                            Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM, packageUri),
                        )
                    }.isSuccess
                    if (!opened) {
                        runCatching {
                            context.startActivity(
                                Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri),
                            )
                        }.onFailure {
                            Toast.makeText(
                                context,
                                "请在系统设置中允许“闹钟和提醒”",
                                Toast.LENGTH_LONG,
                            ).show()
                        }
                    }
                },
                style = MochiButtonStyle.Glass,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 6.dp),
            ) { Text("允许准时提醒") }
        }
        if (initial != null) {
            MochiButton(
                onClick = onDelete,
                style = MochiButtonStyle.Glass,
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
            ) { Text("删除这项及其子项") }
        }
    }
}
