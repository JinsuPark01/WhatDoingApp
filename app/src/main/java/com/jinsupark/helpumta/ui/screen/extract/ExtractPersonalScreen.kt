@file:OptIn(ExperimentalMaterial3Api::class)

package com.jinsupark.helpumta.ui.screen.extract

import android.Manifest
import android.os.Build
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asAndroidBitmap
import androidx.compose.ui.graphics.rememberGraphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil3.compose.AsyncImage
import com.jinsupark.helpumta.domain.model.ExtractPalette
import com.jinsupark.helpumta.domain.model.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.model.ExtractPersonalTemplate
import com.jinsupark.helpumta.domain.model.ExtractRatio
import com.jinsupark.helpumta.domain.model.ExtractTemplate
import com.jinsupark.helpumta.ui.component.PillChip
import com.jinsupark.helpumta.ui.screen.extract.components.ControlRow
import com.jinsupark.helpumta.ui.screen.extract.components.ExtractPersonalPreview
import com.jinsupark.helpumta.ui.screen.extract.components.PaletteSwatch
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun ExtractPersonalScreen(
    viewModel: ExtractPersonalViewModel = hiltViewModel(),
    onNavigateBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val captureLayer = rememberGraphicsLayer()

    val activity = uiState.activity
    val photos = activity?.photos.orEmpty()
    val photoUrl = uiState.selectedPhotoUrl.takeIf { uiState.style.showPhoto }

    // 배경 사진이 로드되기 전에 캡처하면 빈 배경으로 저장된다
    var isPhotoSettled by remember(photoUrl) { mutableStateOf(false) }
    val isImageReady = photoUrl == null || isPhotoSettled

    val saveBitmap: () -> Unit = {
        scope.launch {
            val bitmap = captureLayer.toImageBitmap().asAndroidBitmap()
            viewModel.handleIntent(ExtractPersonalContract.Intent.Save(bitmap))
        }
    }

    // Android 9 이하용
    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) saveBitmap()
        else Toast.makeText(context, "저장하려면 권한이 필요해요", Toast.LENGTH_SHORT).show()
    }

    LaunchedEffect(viewModel) {
        viewModel.sideEffect.collect { effect ->
            when (effect) {
                is ExtractPersonalContract.SideEffect.ShowToast ->
                    Toast.makeText(context, effect.message, Toast.LENGTH_SHORT).show()
                ExtractPersonalContract.SideEffect.NavigateBack -> onNavigateBack()
            }
        }
    }

    Scaffold(
        containerColor = MaterialTheme.colorScheme.background,
        topBar = {
            TopAppBar(
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                ),
                title = { Text("내 운동 카드", style = MaterialTheme.typography.titleLarge) },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "뒤로가기")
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
            MonthSwitcher(
                monthStart = uiState.monthStart,
                canGoNext = !uiState.isCurrentMonth,
                onPrev = { viewModel.handleIntent(ExtractPersonalContract.Intent.MoveMonth(-1)) },
                onNext = { viewModel.handleIntent(ExtractPersonalContract.Intent.MoveMonth(1)) }
            )

            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when {
                    uiState.isLoading -> CircularProgressIndicator()

                    uiState.errorMessage != null -> Text(
                        text = uiState.errorMessage!!,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.error
                    )

                    activity == null -> Unit

                    activity.activeDays == 0 -> Text(
                        text = "이 달엔 운동 기록이 없어요",
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    else -> ExtractPersonalPreview(
                        activity = activity,
                        style = uiState.style,
                        photoUrl = photoUrl,
                        captureLayer = captureLayer,
                        onImageSettled = { isPhotoSettled = true },
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(horizontal = 24.dp, vertical = 8.dp)
                    )
                }
            }

            ExtractPersonalControls(
                style = uiState.style,
                photos = photos,
                selectedPhotoUrl = uiState.selectedPhotoUrl,
                onStyleChange = { style ->
                    viewModel.handleIntent(ExtractPersonalContract.Intent.UpdateStyle(style))
                },
                onSelectPhoto = { url ->
                    viewModel.handleIntent(ExtractPersonalContract.Intent.SelectPhoto(url))
                }
            )

            val canSave = activity != null && activity.activeDays > 0 && !uiState.isLoading
            val busy = uiState.isSaving || (canSave && !isImageReady)

            Button(
                onClick = {
                    if (busy || !canSave) return@Button
                    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                        saveBitmap()
                    } else {
                        permissionLauncher.launch(Manifest.permission.WRITE_EXTERNAL_STORAGE)
                    }
                },
                enabled = canSave,
                shape = MaterialTheme.shapes.medium,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 20.dp, end = 20.dp, top = 12.dp, bottom = 20.dp)
                    .height(52.dp)
            ) {
                // 버튼을 스피너로 갈아끼우면 높이가 달라져 화면이 들썩인다 → 내용만 교체
                if (busy) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = MaterialTheme.colorScheme.onPrimary,
                        strokeWidth = 2.dp
                    )
                } else {
                    Text("이미지 저장", style = MaterialTheme.typography.labelLarge)
                }
            }
        }
    }
}

@Composable
private fun MonthSwitcher(
    monthStart: Long,
    canGoNext: Boolean,
    onPrev: () -> Unit,
    onNext: () -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        IconButton(onClick = onPrev) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                contentDescription = "이전 달",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Text(
            text = formatMonth(monthStart),
            style = MaterialTheme.typography.titleMedium,
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.padding(horizontal = 8.dp)
        )
        IconButton(onClick = onNext, enabled = canGoNext) {
            Icon(
                Icons.AutoMirrored.Filled.KeyboardArrowRight,
                contentDescription = "다음 달",
                tint = if (canGoNext) MaterialTheme.colorScheme.onSurfaceVariant
                else MaterialTheme.colorScheme.outlineVariant
            )
        }
    }
}

@Composable
private fun ExtractPersonalControls(
    style: ExtractPersonalStyle,
    photos: List<String>,
    selectedPhotoUrl: String?,
    onStyleChange: (ExtractPersonalStyle) -> Unit,
    onSelectPhoto: (String) -> Unit
) {
    val hasPhotos = photos.isNotEmpty()
    val isPhotoOn = style.showPhoto && hasPhotos

    Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        ControlRow(label = "스타일") {
            ExtractPersonalTemplate.entries.forEach { template ->
                PillChip(
                    text = template.label(),
                    selected = style.template == template,
                    onClick = { onStyleChange(style.copy(template = template)) }
                )
            }
        }
        ControlRow(label = "비율") {
            ExtractRatio.entries.forEach { ratio ->
                PillChip(
                    text = ratio.label(),
                    selected = style.ratio == ratio,
                    onClick = { onStyleChange(style.copy(ratio = ratio)) }
                )
            }
        }
        ControlRow(label = "표시") {
            PillChip(
                text = "사진",
                selected = isPhotoOn,
                enabled = hasPhotos,
                onClick = { onStyleChange(style.copy(showPhoto = !style.showPhoto)) }
            )
            PillChip(
                text = "로고",
                selected = style.showLogo,
                onClick = { onStyleChange(style.copy(showLogo = !style.showLogo)) }
            )
            PillChip(
                text = "빈칸 채우기",
                selected = style.fillOutsideDays,
                onClick = { onStyleChange(style.copy(fillOutsideDays = !style.fillOutsideDays)) }
            )
        }
        // 사진이 배경을 전부 덮으면 색 옵션은 쓸 데가 없다 → 같은 자리를 배경 선택이 넘겨받는다.
        // 두 줄의 내용 높이가 달라도 미리보기가 들썩이지 않게 높이를 고정한다
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(SWAP_ROW_HEIGHT),
            contentAlignment = Alignment.CenterStart
        ) {
            if (isPhotoOn) {
                ControlRow(label = "배경") {
                    photos.forEach { url ->
                        PhotoThumb(
                            url = url,
                            selected = url == selectedPhotoUrl,
                            onClick = { onSelectPhoto(url) }
                        )
                    }
                }
            } else {
                ControlRow(label = "색") {
                    ExtractPalette.ALL.forEach { palette ->
                        PaletteSwatch(
                            palette = palette,
                            template = ExtractTemplate.CARD,
                            selected = style.palette == palette,
                            onClick = { onStyleChange(style.withPalette(palette)) }
                        )
                    }
                }
            }
        }
    }
}

private val SWAP_ROW_HEIGHT = 44.dp
private val THUMB_SIZE = 40.dp   // 색 견본과 같은 크기

@Composable
private fun PhotoThumb(
    url: String,
    selected: Boolean,
    onClick: () -> Unit
) {
    val shape = RoundedCornerShape(10.dp)
    AsyncImage(
        model = url,
        contentDescription = null,
        contentScale = ContentScale.Crop,
        modifier = Modifier
            .size(THUMB_SIZE)
            .clip(shape)
            .then(
                if (selected) Modifier.border(2.dp, MaterialTheme.colorScheme.primary, shape)
                else Modifier
            )
            .clickable(onClick = onClick)
    )
}

private fun ExtractPersonalTemplate.label(): String = when (this) {
    ExtractPersonalTemplate.SQUARE -> "스퀘어"
    ExtractPersonalTemplate.DOT -> "도트"
}

private fun ExtractRatio.label(): String = when (this) {
    ExtractRatio.STORY -> "9:16"
    ExtractRatio.FEED -> "4:5"
    ExtractRatio.SQUARE -> "1:1"
}

private fun formatMonth(millis: Long): String {
    if (millis <= 0L) return ""
    return SimpleDateFormat("yyyy년 M월", Locale.KOREA).format(Date(millis))
}