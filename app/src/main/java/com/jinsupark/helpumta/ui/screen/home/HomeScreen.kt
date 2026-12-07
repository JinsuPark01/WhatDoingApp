@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.home

import android.Manifest
import android.content.pm.PackageManager
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Add
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.jinsupark.helpumta.domain.model.group.Group
import com.jinsupark.helpumta.domain.model.group.GroupPolicy
import com.jinsupark.helpumta.domain.model.group.GroupToday
import com.jinsupark.helpumta.domain.model.settings.HomeLayout
import com.jinsupark.helpumta.domain.model.record.MonthActivity
import com.jinsupark.helpumta.ui.screen.home.components.GroupCard
import com.jinsupark.helpumta.ui.screen.home.components.GroupListCard
import com.jinsupark.helpumta.ui.screen.home.components.MonthGrass
import com.jinsupark.helpumta.ui.screen.home.components.TodayPlanSection
import com.jinsupark.helpumta.ui.theme.HelpumtaTheme
import com.jinsupark.helpumta.ui.util.openAppNotificationSettings

@Composable
fun HomeScreen(
    viewModel: HomeViewModel = hiltViewModel(),
    onNavigateToGroup: (String) -> Unit,
    onNavigateToCreateGroup: () -> Unit,
    onNavigateToMyPage: () -> Unit,
    onNavigateToExtractPersonal: () -> Unit,
    onNavigateToPlanner: () -> Unit,
    onStartSession: (blockId: String) -> Unit,
    onOpenSession: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val lifecycleOwner = LocalLifecycleOwner.current
    val context = LocalContext.current

    var showPermissionDeniedDialog by remember { mutableStateOf(false) }

    // 안드로이드는 2번 거부하면 다이얼로그를 영구 차단한다.
    // 그래서 거부 직후 이 자리에서 설정 경로를 알려주는 게 유일하게 타이밍이 좋다.
    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (!isGranted) showPermissionDeniedDialog = true
    }

    // 플래너나 운동 진행 화면에서 체크하고 돌아와도 여기서 다시 불러와 오늘의 계획이 맞춰진다
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                viewModel.handleIntent(HomeContract.Intent.LoadGroups)
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
        }
    }

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is HomeContract.SideEffect.NavigateToGroup -> onNavigateToGroup(effect.groupId)
                HomeContract.SideEffect.NavigateToCreateGroup -> onNavigateToCreateGroup()
                is HomeContract.SideEffect.ShowToast ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                HomeContract.SideEffect.RequestNotificationPermission -> {
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.POST_NOTIFICATIONS
                        ) == PackageManager.PERMISSION_GRANTED

                        if (!granted) {
                            notificationPermissionLauncher.launch(
                                Manifest.permission.POST_NOTIFICATIONS
                            )
                        }
                    }
                }
            }
        }
    }

    if (showPermissionDeniedDialog) {
        AlertDialog(
            onDismissRequest = { showPermissionDeniedDialog = false },
            title = { Text("알림을 받을 수 없어요") },
            text = {
                Text("오늘 기록을 남기지 않았을 때 저녁에 알려드려요.\n휴대폰 설정에서 언제든 켤 수 있어요.")
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionDeniedDialog = false
                        context.openAppNotificationSettings()
                    }
                ) {
                    Text("설정으로 이동")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionDeniedDialog = false }) {
                    Text("나중에")
                }
            }
        )
    }

    HomeContent(
        uiState = uiState,
        onGroupClick = { groupId ->
            viewModel.handleIntent(HomeContract.Intent.NavigateToGroup(groupId))
        },
        onCreateClick = {
            viewModel.handleIntent(HomeContract.Intent.NavigateToCreateGroup)
        },
        onMyPageClick = onNavigateToMyPage,
        onExtractPersonalClick = onNavigateToExtractPersonal,
        onPlannerClick = onNavigateToPlanner,
        onTogglePlanItem = { itemId ->
            viewModel.handleIntent(HomeContract.Intent.TogglePlanItem(itemId))
        },
        onStartSession = onStartSession,
        onOpenSession = onOpenSession
    )
}

@Composable
private fun HomeContent(
    uiState: HomeContract.UiState,
    onGroupClick: (String) -> Unit,
    onCreateClick: () -> Unit,
    onMyPageClick: () -> Unit,
    onExtractPersonalClick: () -> Unit,
    onPlannerClick: () -> Unit,
    onTogglePlanItem: (String) -> Unit,
    onStartSession: (String) -> Unit,
    onOpenSession: () -> Unit
) {
    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = {
                    Text(
                        text = "헬품타",
                        style = MaterialTheme.typography.titleLarge
                    )
                },
                actions = {
                    IconButton(onClick = onMyPageClick) {
                        Icon(
                            Icons.Default.AccountCircle,
                            contentDescription = "마이페이지",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onCreateClick,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                elevation = FloatingActionButtonDefaults.elevation(
                    defaultElevation = 0.dp,
                    pressedElevation = 0.dp
                )
            ) {
                Icon(Icons.Default.Add, contentDescription = "그룹 만들기")
            }
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when {
                uiState.isLoading && uiState.groups.isEmpty() -> {
                    CircularProgressIndicator(
                        modifier = Modifier.align(Alignment.Center)
                    )
                }
                uiState.errorMessage != null -> {
                    Text(
                        text = uiState.errorMessage,
                        modifier = Modifier.align(Alignment.Center),
                        color = MaterialTheme.colorScheme.error,
                        style = MaterialTheme.typography.bodyLarge
                    )
                }
                uiState.groups.isEmpty() -> {
                    EmptyGuide(modifier = Modifier.align(Alignment.Center))
                }
                else -> {
                    val padding = PaddingValues(
                        start = 20.dp,
                        end = 20.dp,
                        top = 8.dp,
                        bottom = 100.dp   // FAB 가림 방지
                    )

                    val todayPlan: @Composable () -> Unit = {
                        HomeSection {
                            TodayPlanSection(
                                plan = uiState.todayPlan,
                                activeSession = uiState.activeSession,
                                onToggle = onTogglePlanItem,
                                onOpenPlanner = onPlannerClick,
                                onStartSession = onStartSession,
                                onOpenSession = onOpenSession
                            )
                        }
                    }

                    when (uiState.homeLayout) {
                        HomeLayout.GRID -> {
                            LazyVerticalGrid(
                                columns = GridCells.Fixed(2),
                                contentPadding = padding,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                verticalArrangement = Arrangement.spacedBy(12.dp)
                            ) {
                                uiState.monthActivity?.let { activity ->
                                    item(key = MONTH_GRASS_KEY, span = { GridItemSpan(maxLineSpan) }) {
                                        HomeSection { MonthGrass(activity = activity, onMakeCard = onExtractPersonalClick) }
                                    }
                                }
                                if (uiState.isPlanLoaded) {
                                    item(key = TODAY_PLAN_KEY, span = { GridItemSpan(maxLineSpan) }) {
                                        todayPlan()
                                    }
                                }
                                item(key = GROUP_TITLE_KEY, span = { GridItemSpan(maxLineSpan) }) {
                                    SectionTitle("내 그룹")
                                }
                                items(
                                    items = uiState.groups,
                                    key = { it.group.id }
                                ) { item ->
                                    GroupCard(
                                        item = item,
                                        onClick = { onGroupClick(item.group.id) }
                                    )
                                }
                            }
                        }
                        HomeLayout.LIST -> {
                            LazyColumn(
                                contentPadding = padding,
                                verticalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                uiState.monthActivity?.let { activity ->
                                    item(key = MONTH_GRASS_KEY) {
                                        HomeSection { MonthGrass(activity = activity, onMakeCard = onExtractPersonalClick) }
                                    }
                                }
                                if (uiState.isPlanLoaded) {
                                    item(key = TODAY_PLAN_KEY) {
                                        todayPlan()
                                    }
                                }
                                item(key = GROUP_TITLE_KEY) {
                                    SectionTitle("내 그룹")
                                }
                                items(
                                    items = uiState.groups,
                                    key = { it.group.id }
                                ) { item ->
                                    GroupListCard(
                                        item = item,
                                        onClick = { onGroupClick(item.group.id) }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

private const val MONTH_GRASS_KEY = "month_grass"
private const val TODAY_PLAN_KEY = "today_plan"
private const val GROUP_TITLE_KEY = "group_title"

// 섹션 사이는 구분선 대신 여백으로 — 항목 간격(10~12dp)보다 확실히 넓어야 섹션이 갈린다
@Composable
private fun HomeSection(content: @Composable () -> Unit) {
    Column(modifier = Modifier.fillMaxWidth()) {
        content()
        Spacer(Modifier.height(32.dp))
    }
}

@Composable
private fun SectionTitle(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.titleMedium,
        color = MaterialTheme.colorScheme.onSurface
    )
}

@Composable
private fun EmptyGuide(
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 32.dp)
    ) {
        // IntrinsicSize.Min을 줘야 Row 높이가 텍스트 높이로 정해지고,
        // 그래야 세로선의 fillMaxHeight가 그 높이를 따라간다.
        Row(modifier = Modifier.height(IntrinsicSize.Min)) {
            Box(
                modifier = Modifier
                    .width(3.dp)
                    .fillMaxHeight()
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary)
            )

            Spacer(Modifier.width(14.dp))

            Column {
                Text(
                    text = "헬품타에 오신 걸 환영해요",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Spacer(Modifier.height(10.dp))

                Text(
                    text = "친구들과 그룹을 만들어\n운동 기록을 함께 공유해보세요",
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }

        Spacer(Modifier.height(36.dp))

        GuideLine("최대 ${GroupPolicy.MAX_MEMBERS}명까지 함께할 수 있어요")
        GuideLine("하루에 한 번 운동 기록을 남겨요")
        GuideLine("그룹원들의 하루 기록을 사진 한 장으로 저장해요")

        Spacer(Modifier.height(36.dp))

        // 실제 FAB를 축소해서 문장에 넣는다.
        // "오른쪽 아래 + 버튼"이라고 글로 설명하는 것보다 모양을 보여주는 게 빠르다.
        Row(verticalAlignment = Alignment.CenterVertically) {
            Box(
                modifier = Modifier
                    .size(22.dp)
                    .clip(MaterialTheme.shapes.extraSmall)
                    .background(MaterialTheme.colorScheme.primary),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(15.dp)
                )
            }

            Spacer(Modifier.width(10.dp))

            Text(
                text = "버튼으로 그룹을 만들어보세요",
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )
        }

        Spacer(Modifier.height(10.dp))

        Text(
            text = "친구에게 받은 초대 링크로도 참여할 수 있어요",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}

@Composable
private fun GuideLine(text: String) {
    Row(
        modifier = Modifier.padding(vertical = 7.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(4.dp)
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.outlineVariant)
        )
        Spacer(Modifier.width(12.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurface
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeContentPreview() {
    val dummyState = HomeContract.UiState(
        groups = listOf(
            GroupToday(
                group = Group(id = "1", name = "아침 운동 크루", memberCount = 4),
                wroteCount = 2, didIWrite = false
            ),
            GroupToday(
                group = Group(id = "2", name = "저녁 헬스 팀", memberCount = 3),
                wroteCount = 3, didIWrite = true
            )
        ),
        monthActivity = MonthActivity(
            monthStart = 0L,
            year = 2026,
            month = 11,
            daysInMonth = 30,
            firstDayOffset = 6,
            lastDay = 29,
            days = setOf(2, 3, 5, 6, 9, 10, 12, 13, 16, 17, 19, 20, 24, 26, 27),
            photos = emptyList()
        ),
        todayPlan = null,
        isPlanLoaded = true
    )

    HelpumtaTheme {
        HomeContent(
            uiState = dummyState,
            onGroupClick = {},
            onCreateClick = {},
            onMyPageClick = {},
            onExtractPersonalClick = {},
            onPlannerClick = {},
            onTogglePlanItem = {},
            onStartSession = {},
            onOpenSession = {}
        )
    }
}

@Preview(showBackground = true, showSystemUi = true)
@Composable
private fun HomeContentEmptyPreview() {
    HelpumtaTheme {
        HomeContent(
            uiState = HomeContract.UiState(),
            onGroupClick = {},
            onCreateClick = {},
            onMyPageClick = {},
            onExtractPersonalClick = {},
            onPlannerClick = {},
            onTogglePlanItem = {},
            onStartSession = {},
            onOpenSession = {}
        )
    }
}
