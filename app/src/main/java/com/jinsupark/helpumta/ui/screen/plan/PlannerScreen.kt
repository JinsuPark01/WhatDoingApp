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
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinsupark.helpumta.domain.model.plan.PlanBlock
import com.jinsupark.helpumta.domain.model.plan.PlanItem
import com.jinsupark.helpumta.domain.model.plan.PlanPolicy
import com.jinsupark.helpumta.domain.model.plan.WeeklyPlan
import com.jinsupark.helpumta.ui.components.AppMenu
import com.jinsupark.helpumta.ui.components.AppMenuItem
import com.jinsupark.helpumta.ui.screen.plan.components.BlockTitleSheet
import com.jinsupark.helpumta.ui.screen.plan.components.PlanItemSheet
import com.jinsupark.helpumta.ui.util.WEEKDAY_FULL
import com.jinsupark.helpumta.ui.util.WEEKDAY_SHORT
import com.jinsupark.helpumta.ui.util.detailText

private data class ItemSheetTarget(val blockId: String, val item: PlanItem?)
private data class BlockSheetTarget(val blockId: String?, val title: String)   // blockId == null이면 추가

@Composable
fun PlannerScreen(
    viewModel: PlannerViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToImport: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var itemSheet by remember { mutableStateOf<ItemSheetTarget?>(null) }
    var blockSheet by remember { mutableStateOf<BlockSheetTarget?>(null) }
    var blockToDelete by remember { mutableStateOf<PlanBlock?>(null) }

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

    val blocks = uiState.plan.dayOf(uiState.selectedWeekday)?.blocks.orEmpty()

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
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
                    WeekdayStrip(
                        plan = uiState.plan,
                        selected = uiState.selectedWeekday,
                        today = uiState.todayWeekday,
                        onSelect = { viewModel.handleIntent(PlannerContract.Intent.SelectWeekday(it)) }
                    )

                    Text(
                        text = WEEKDAY_FULL[uiState.selectedWeekday],
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 4.dp)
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