@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.plan

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.MoreHoriz
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.model.plan.PlanScope
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.domain.model.plan.isEmpty
import com.jinsupark.helpumta.ui.components.AppMenu
import com.jinsupark.helpumta.ui.components.AppMenuItem
import com.jinsupark.helpumta.ui.screen.plan.components.BlockTitleSheet
import com.jinsupark.helpumta.ui.screen.plan.components.PlanItemSheet
import com.jinsupark.helpumta.ui.util.WEEKDAY_FULL
import com.jinsupark.helpumta.ui.util.WEEKDAY_SHORT
import com.jinsupark.helpumta.ui.util.detailText

private data class ItemSheetTarget(val blockId: String, val item: PlanItem?)
private data class BlockSheetTarget(val blockId: String?, val title: String)   // blockId == null이면 추가

private enum class WeekConfirm { CLEAR, RESET }

@Composable
fun PlannerScreen(
    viewModel: PlannerViewModel = hiltViewModel(),
    planImported: Boolean,
    onPlanImportedHandled: () -> Unit,
    onNavigateBack: () -> Unit,
    onNavigateToImport: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val snackbarHostState = remember { SnackbarHostState() }

    var itemSheet by remember { mutableStateOf<ItemSheetTarget?>(null) }
    var blockSheet by remember { mutableStateOf<BlockSheetTarget?>(null) }
    var blockToDelete by remember { mutableStateOf<PlanBlock?>(null) }
    var showSwapDialog by remember { mutableStateOf(false) }
    var weekConfirm by remember { mutableStateOf<WeekConfirm?>(null) }

    // AI 가져오기에서 계획을 바꾸고 돌아오면 다시 불러와야 한다
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.handleIntent(PlannerContract.Intent.Load)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is PlannerContract.SideEffect.ShowToast ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
            }
        }
    }

    // 처리 완료 표시는 스낵바가 닫힌 뒤에 — 먼저 지우면 이 효과가 취소되면서 스낵바도 바로 사라진다
    LaunchedEffect(planImported) {
        if (!planImported) return@LaunchedEffect
        val result = snackbarHostState.showSnackbar(
            message = "AI 계획을 적용했어요",
            actionLabel = "되돌리기",
            duration = SnackbarDuration.Long
        )
        if (result == SnackbarResult.ActionPerformed) {
            viewModel.handleIntent(PlannerContract.Intent.UndoImport)
        }
        onPlanImportedHandled()
    }

    val plan = uiState.displayed
    val blocks = plan.dayOf(uiState.selectedWeekday)?.blocks.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        snackbarHost = { SnackbarHost(snackbarHostState) },
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("플래너", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로가기")
                    }
                },
                actions = {
                    TextButton(onClick = onNavigateToImport) {
                        Text("AI로 가져오기", style = MaterialTheme.typography.labelLarge)
                    }
                }
            )
        }
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) { CircularProgressIndicator() }

                uiState.errorMessage != null -> Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth(),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = uiState.errorMessage!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )
                }

                else -> {
                    ScopeTabs(
                        selected = uiState.scope,
                        onSelect = { viewModel.handleIntent(PlannerContract.Intent.SelectScope(it)) }
                    )

                    ScopeBanner(
                        uiState = uiState,
                        onClearWeek = { weekConfirm = WeekConfirm.CLEAR },
                        onResetWeek = { weekConfirm = WeekConfirm.RESET },
                        onCopyLastWeek = { viewModel.handleIntent(PlannerContract.Intent.CopyLastWeek) }
                    )

                    WeekdayStrip(
                        plan = plan,
                        selected = uiState.selectedWeekday,
                        today = uiState.todayWeekday,
                        onSelect = { viewModel.handleIntent(PlannerContract.Intent.SelectWeekday(it)) }
                    )

                    DayHeader(
                        weekday = uiState.selectedWeekday,
                        hasBlocks = blocks.isNotEmpty(),
                        onSwap = { showSwapDialog = true },
                        onClear = { viewModel.handleIntent(PlannerContract.Intent.ClearDay) }
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (blocks.isEmpty()) {
                            item { EmptyDay() }
                        }
                        blocks.forEach { block ->
                            item(key = "header_${block.id}") {
                                BlockHeader(
                                    title = block.title,
                                    onRename = { blockSheet = BlockSheetTarget(block.id, block.title) },
                                    onDelete = {
                                        // 항목이 없으면 잃을 게 없어서 확인 없이 지운다
                                        if (block.items.isEmpty()) {
                                            viewModel.handleIntent(PlannerContract.Intent.DeleteBlock(block.id))
                                        } else {
                                            blockToDelete = block
                                        }
                                    }
                                )
                            }
                            items(items = block.items, key = { "${block.id}_${it.id}" }) { item ->
                                PlanItemRow(
                                    item = item,
                                    onEdit = { itemSheet = ItemSheetTarget(block.id, item) },
                                    onDelete = {
                                        viewModel.handleIntent(PlannerContract.Intent.DeleteItem(block.id, item.id))
                                    }
                                )
                            }
                            if (block.items.size < PlanPolicy.MAX_ITEMS_PER_BLOCK) {
                                item(key = "add_${block.id}") {
                                    AddItemRow(onClick = { itemSheet = ItemSheetTarget(block.id, null) })
                                }
                            }
                        }
                    }

                    Button(
                        onClick = { blockSheet = BlockSheetTarget(blockId = null, title = "") },
                        enabled = blocks.size < PlanPolicy.MAX_BLOCKS_PER_DAY,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                            .height(52.dp)
                    ) {
                        Text("운동 추가", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    itemSheet?.let { target ->
        PlanItemSheet(
            initial = target.item,
            onDismiss = { itemSheet = null },
            onSave = { item ->
                itemSheet = null
                viewModel.handleIntent(PlannerContract.Intent.SaveItem(target.blockId, item))
            }
        )
    }

    blockSheet?.let { target ->
        BlockTitleSheet(
            initialTitle = target.title,
            isNew = target.blockId == null,
            onDismiss = { blockSheet = null },
            onSave = { title ->
                blockSheet = null
                viewModel.handleIntent(
                    if (target.blockId == null) PlannerContract.Intent.AddBlock(title)
                    else PlannerContract.Intent.RenameBlock(target.blockId, title)
                )
            }
        )
    }

    blockToDelete?.let { block ->
        AlertDialog(
            onDismissRequest = { blockToDelete = null },
            title = { Text("운동을 삭제할까요?") },
            text = { Text("'${block.title.ifBlank { "이름 없음" }}'의 항목 ${block.items.size}개도 함께 삭제돼요.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        blockToDelete = null
                        viewModel.handleIntent(PlannerContract.Intent.DeleteBlock(block.id))
                    }
                ) { Text("삭제", color = MaterialTheme.colorScheme.error) }
            },
            dismissButton = {
                TextButton(onClick = { blockToDelete = null }) { Text("취소") }
            }
        )
    }

    if (showSwapDialog) {
        SwapDayDialog(
            plan = plan,
            from = uiState.selectedWeekday,
            onDismiss = { showSwapDialog = false },
            onSelect = { target ->
                showSwapDialog = false
                viewModel.handleIntent(PlannerContract.Intent.SwapDay(target))
            }
        )
    }

    weekConfirm?.let { confirm ->
        AlertDialog(
            onDismissRequest = { weekConfirm = null },
            title = {
                Text(if (confirm == WeekConfirm.CLEAR) "이번 주 계획을 비울까요?" else "기본 루틴으로 되돌릴까요?")
            },
            text = {
                Text(
                    if (confirm == WeekConfirm.CLEAR) "이번 주는 계획 없이 지내요. 기본 루틴은 그대로라 다음 주엔 다시 깔려요."
                    else "이번 주에 바꾼 내용이 사라지고 기본 루틴이 다시 보여요."
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        weekConfirm = null
                        viewModel.handleIntent(
                            if (confirm == WeekConfirm.CLEAR) PlannerContract.Intent.ClearWeek
                            else PlannerContract.Intent.ResetWeek
                        )
                    }
                ) { Text(if (confirm == WeekConfirm.CLEAR) "비우기" else "되돌리기") }
            },
            dismissButton = {
                TextButton(onClick = { weekConfirm = null }) { Text("취소") }
            }
        )
    }
}

@Composable
private fun ScopeTabs(
    selected: PlanScope,
    onSelect: (PlanScope) -> Unit
) {
    SingleChoiceSegmentedButtonRow(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 4.dp)
    ) {
        SegmentedButton(
            selected = selected == PlanScope.WEEK,
            onClick = { onSelect(PlanScope.WEEK) },
            shape = SegmentedButtonDefaults.itemShape(index = 0, count = 2),
            icon = {}
        ) { Text("이번 주") }
        SegmentedButton(
            selected = selected == PlanScope.ROUTINE,
            onClick = { onSelect(PlanScope.ROUTINE) },
            shape = SegmentedButtonDefaults.itemShape(index = 1, count = 2),
            icon = {}
        ) { Text("기본 루틴") }
    }
}

/** 지금 보는 계획이 어디서 왔는지와, 이번 주에만 할 수 있는 일을 알려준다 */
@Composable
private fun ScopeBanner(
    uiState: PlannerContract.UiState,
    onClearWeek: () -> Unit,
    onResetWeek: () -> Unit,
    onCopyLastWeek: () -> Unit
) {
    val week = uiState.week
    val routineEmpty = uiState.isRoutineEmpty

    val message: String
    val actions = mutableListOf<Pair<String, () -> Unit>>()

    when (uiState.scope) {
        PlanScope.ROUTINE -> {
            message = if (uiState.hasWeekOverride) {
                "매주 자동으로 깔리는 계획이에요. 이번 주는 따로 바꾼 계획이 있어서, 여기서 고친 건 다음 주부터 보여요."
            } else {
                "매주 자동으로 깔리는 계획이에요. 여기서 고치면 이번 주에도 바로 반영돼요."
            }
        }
        PlanScope.WEEK -> when {
            week == null && routineEmpty -> {
                message = "이번 주 계획이 비어 있어요. 지난주 계획을 가져오거나 새로 짜보세요."
                actions += "지난주 계획 가져오기" to onCopyLastWeek
            }
            week == null -> {
                message = "기본 루틴대로 보여주고 있어요. 여기서 고치면 이번 주에만 적용돼요."
                actions += "이번 주 비우기" to onClearWeek
            }
            week?.isEmpty == true -> {
                message = "이번 주는 계획을 비웠어요."
                actions += "지난주 계획 가져오기" to onCopyLastWeek
                if (!routineEmpty) actions += "루틴으로 되돌리기" to onResetWeek
            }
            else -> {
                message = "이번 주만 따로 바꾼 계획이에요. 다음 주엔 다시 기본 루틴이 깔려요."
                actions += "이번 주 비우기" to onClearWeek
                if (!routineEmpty) actions += "루틴으로 되돌리기" to onResetWeek
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 20.dp, top = 8.dp)
            .clip(MaterialTheme.shapes.medium)
            .background(MaterialTheme.colorScheme.surfaceContainerHigh)
            .padding(start = 16.dp, end = 8.dp, top = 12.dp, bottom = if (actions.isEmpty()) 12.dp else 2.dp)
    ) {
        Text(
            text = message,
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(end = 8.dp)
        )
        if (actions.isNotEmpty()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.End
            ) {
                actions.forEach { (label, onClick) ->
                    TextButton(onClick = onClick, enabled = !uiState.isBusy) {
                        Text(label, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }
}

@Composable
private fun WeekdayStrip(
    plan: WeeklyPlan,
    selected: Int,
    today: Int,
    onSelect: (Int) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        repeat(7) { weekday ->
            val isSelected = weekday == selected
            val hasPlan = plan.dayOf(weekday)?.blocks?.isNotEmpty() == true

            Column(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(12.dp))
                    .background(
                        if (isSelected) MaterialTheme.colorScheme.onSurface
                        else MaterialTheme.colorScheme.surfaceContainerHigh
                    )
                    .selectable(selected = isSelected, role = Role.Tab, onClick = { onSelect(weekday) })
                    .padding(vertical = 10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = WEEKDAY_SHORT[weekday],
                    style = MaterialTheme.typography.labelLarge,
                    color = when {
                        isSelected -> MaterialTheme.colorScheme.surface
                        weekday == today -> MaterialTheme.colorScheme.primary
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }
                )
                Spacer(Modifier.height(4.dp))
                Box(
                    modifier = Modifier
                        .size(4.dp)
                        .clip(CircleShape)
                        .background(
                            when {
                                !hasPlan -> Color.Transparent
                                isSelected -> MaterialTheme.colorScheme.surface
                                else -> MaterialTheme.colorScheme.primary
                            }
                        )
                )
            }
        }
    }
}

@Composable
private fun DayHeader(
    weekday: Int,
    hasBlocks: Boolean,
    onSwap: () -> Unit,
    onClear: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 4.dp, top = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = WEEKDAY_FULL[weekday],
            style = MaterialTheme.typography.titleLarge,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    Icons.Default.MoreHoriz,
                    contentDescription = "요일 메뉴",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                AppMenuItem("다른 요일과 바꾸기") {
                    menuExpanded = false
                    onSwap()
                }
                if (hasBlocks) {
                    AppMenuItem("이 요일 비우기", destructive = true) {
                        menuExpanded = false
                        onClear()
                    }
                }
            }
        }
    }
}

@Composable
private fun SwapDayDialog(
    plan: WeeklyPlan,
    from: Int,
    onDismiss: () -> Unit,
    onSelect: (Int) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("${WEEKDAY_FULL[from]}과 바꿀 요일") },
        text = {
            Column {
                (0..6).filter { it != from }.forEach { weekday ->
                    val summary = plan.dayOf(weekday)?.blocks.orEmpty()
                        .joinToString(", ") { it.title.ifBlank { "운동" } }
                        .ifBlank { "쉬는 날" }
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(MaterialTheme.shapes.small)
                            .clickable { onSelect(weekday) }
                            .padding(vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = WEEKDAY_FULL[weekday],
                            style = MaterialTheme.typography.bodyLarge,
                            color = MaterialTheme.colorScheme.onSurface,
                            modifier = Modifier.width(64.dp)
                        )
                        Text(
                            text = summary,
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("취소") }
        }
    )
}

@Composable
private fun BlockHeader(
    title: String,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 4.dp, top = 16.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = title.ifBlank { "이름 없음" },
            style = MaterialTheme.typography.titleMedium,
            color = if (title.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
            else MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.weight(1f)
        )
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    Icons.Default.MoreHoriz,
                    contentDescription = "운동 메뉴",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                AppMenuItem("이름 바꾸기") {
                    menuExpanded = false
                    onRename()
                }
                AppMenuItem("삭제", destructive = true) {
                    menuExpanded = false
                    onDelete()
                }
            }
        }
    }
}

@Composable
private fun PlanItemRow(
    item: PlanItem,
    onEdit: () -> Unit,
    onDelete: () -> Unit
) {
    var menuExpanded by remember { mutableStateOf(false) }
    val detail = item.detailText()

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = item.name,
                style = MaterialTheme.typography.bodyLarge,
                color = MaterialTheme.colorScheme.onSurface
            )
            if (detail.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = detail,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            if (item.note.isNotBlank()) {
                Spacer(Modifier.height(2.dp))
                Text(
                    text = item.note,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                )
            }
        }
        Box {
            IconButton(onClick = { menuExpanded = true }) {
                Icon(
                    Icons.Default.MoreHoriz,
                    contentDescription = "항목 메뉴",
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            AppMenu(
                expanded = menuExpanded,
                onDismissRequest = { menuExpanded = false }
            ) {
                AppMenuItem("수정") {
                    menuExpanded = false
                    onEdit()
                }
                AppMenuItem("삭제", destructive = true) {
                    menuExpanded = false
                    onDelete()
                }
            }
        }
    }
}

@Composable
private fun AddItemRow(onClick: () -> Unit) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 20.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            Icons.Default.Add,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.size(18.dp)
        )
        Spacer(Modifier.width(8.dp))
        Text(
            text = "항목 추가",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun EmptyDay() {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 20.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Text(
            text = "쉬는 날이에요",
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
        Spacer(Modifier.height(4.dp))
        Text(
            text = "운동을 추가하면 이 요일의 계획이 돼요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
