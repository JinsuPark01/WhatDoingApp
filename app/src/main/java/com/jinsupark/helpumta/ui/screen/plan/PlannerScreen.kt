@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.plan

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Edit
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
import com.jinsupark.helpumta.domain.model.PlanItem
import com.jinsupark.helpumta.domain.model.PlanPolicy
import com.jinsupark.helpumta.domain.model.WeeklyPlan
import com.jinsupark.helpumta.ui.components.AppMenu
import com.jinsupark.helpumta.ui.components.AppMenuItem
import com.jinsupark.helpumta.ui.screen.plan.components.DayTitleSheet
import com.jinsupark.helpumta.ui.screen.plan.components.PlanItemSheet
import com.jinsupark.helpumta.ui.util.WEEKDAY_FULL
import com.jinsupark.helpumta.ui.util.WEEKDAY_SHORT
import com.jinsupark.helpumta.ui.util.detailText

@Composable
fun PlannerScreen(
    viewModel: PlannerViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit,
    onNavigateToImport: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    var showItemSheet by remember { mutableStateOf(false) }
    var editingItem by remember { mutableStateOf<PlanItem?>(null) }
    var showTitleSheet by remember { mutableStateOf(false) }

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

    val day = uiState.plan.dayOf(uiState.selectedWeekday)
    val items = day?.items.orEmpty()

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

                    DayHeader(
                        weekday = uiState.selectedWeekday,
                        title = day?.title.orEmpty(),
                        onEditTitle = { showTitleSheet = true }
                    )

                    LazyColumn(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth(),
                        contentPadding = PaddingValues(bottom = 16.dp)
                    ) {
                        if (items.isEmpty()) {
                            item { EmptyDay() }
                        } else {
                            items(items = items, key = { it.id }) { item ->
                                PlanItemRow(
                                    item = item,
                                    onEdit = {
                                        editingItem = item
                                        showItemSheet = true
                                    },
                                    onDelete = {
                                        viewModel.handleIntent(PlannerContract.Intent.DeleteItem(item.id))
                                    }
                                )
                            }
                        }
                    }

                    Button(
                        onClick = {
                            editingItem = null
                            showItemSheet = true
                        },
                        enabled = items.size < PlanPolicy.MAX_ITEMS_PER_DAY,
                        shape = MaterialTheme.shapes.medium,
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(start = 20.dp, end = 20.dp, top = 8.dp, bottom = 20.dp)
                            .height(52.dp)
                    ) {
                        Text("항목 추가", style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
        }
    }

    if (showItemSheet) {
        PlanItemSheet(
            initial = editingItem,
            onDismiss = { showItemSheet = false },
            onSave = { item ->
                showItemSheet = false
                viewModel.handleIntent(PlannerContract.Intent.SaveItem(item))
            }
        )
    }

    if (showTitleSheet) {
        DayTitleSheet(
            weekday = uiState.selectedWeekday,
            current = day?.title.orEmpty(),
            onDismiss = { showTitleSheet = false },
            onSave = { title ->
                showTitleSheet = false
                viewModel.handleIntent(PlannerContract.Intent.SetDayTitle(title))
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
            val hasPlan = plan.dayOf(weekday)?.items?.isNotEmpty() == true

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
    title: String,
    onEditTitle: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(start = 20.dp, end = 8.dp, top = 12.dp, bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = WEEKDAY_FULL[weekday],
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Text(
                text = title.ifBlank { "이름 없음" },
                style = MaterialTheme.typography.titleLarge,
                color = if (title.isBlank()) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.onSurface
            )
        }
        IconButton(onClick = onEditTitle) {
            Icon(
                Icons.Default.Edit,
                contentDescription = "요일 이름 변경",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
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
            .padding(start = 20.dp, end = 4.dp, top = 10.dp, bottom = 10.dp),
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
            text = "항목을 추가하면 이 요일의 계획이 돼요",
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}