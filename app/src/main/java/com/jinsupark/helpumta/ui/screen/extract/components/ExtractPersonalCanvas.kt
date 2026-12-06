package com.jinsupark.helpumta.ui.screen.extract.components

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.layer.GraphicsLayer
import androidx.compose.ui.graphics.layer.drawLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.LineHeightStyle
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import coil3.compose.AsyncImage
import com.jinsupark.helpumta.domain.model.extract.ExtractColor
import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalStyle
import com.jinsupark.helpumta.domain.model.extract.ExtractPersonalTemplate
import com.jinsupark.helpumta.domain.model.extract.ExtractRatio
import com.jinsupark.helpumta.domain.model.extract.ExtractTemplate
import com.jinsupark.helpumta.domain.model.record.MonthActivity

// 저장되어 밖으로 나가는 이미지라 앱 테마를 따르지 않는다.
// 360dp 고정 폭으로 그리고 미리보기만 축소한다 (360dp × 밀도 3.0 ≈ 1080px).
private val CANVAS_WIDTH = 360.dp
private val CARD_PADDING = 22.dp
private val TOP_LOGO_HEIGHT = 22.dp
private val CELL_GAP = 4.dp
private val WEEKDAY_LABEL_HEIGHT = 16.dp
private val OUTSIDE_DOT = 4.dp
private val CELL_SHAPE = RoundedCornerShape(6.dp)
private val WEEKDAYS = listOf("월", "화", "수", "목", "금", "토", "일")
private val BrandOrange = Color(0xFFFD6F22)

private data class CardColors(
    val background: Color,
    val text: Color,
    val textSecondary: Color,
    val accent: Color,
    val onAccent: Color,
    val emptyCell: Color
)

private fun ExtractPersonalStyle.cardColors(): CardColors {
    val p = palette
    // 칸이 촘촘한 화면이라 완전 흰/검정보다 카드 템플릿의 베이지·차콜이 덜 쨍하다
    val background = p.background.backgroundColor(ExtractTemplate.CARD)
    val text = p.text.textColor()
    // 주황 배경이면 주황 칸이 묻힌다 → 강조색을 글씨색으로
    val accentIsOrange = p.background != ExtractColor.ORANGE
    val accent = if (accentIsOrange) BrandOrange else text
    val orangeInvolved = p.background == ExtractColor.ORANGE || p.text == ExtractColor.ORANGE
    return CardColors(
        background = background,
        text = text,
        textSecondary = text.copy(alpha = if (orangeInvolved) 0.85f else 0.6f),
        accent = accent,
        onAccent = if (accentIsOrange) Color.White else background,
        emptyCell = text.copy(alpha = 0.1f)
    )
}

// 사진 위는 어둡게 깐 그라데이션을 전제로 흰 글씨 고정 — 팔레트를 따르면 검정 글씨가 사진에 묻힌다
private val PhotoColors = CardColors(
    background = Color.Black,
    text = Color.White,
    textSecondary = Color.White.copy(alpha = 0.75f),
    accent = BrandOrange,
    onAccent = Color.White,
    emptyCell = Color.White.copy(alpha = 0.18f)
)

@Composable
fun ExtractPersonalPreview(
    activity: MonthActivity,
    style: ExtractPersonalStyle,
    photoUrl: String?,
    captureLayer: GraphicsLayer,
    onImageSettled: () -> Unit,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val canvasHeight = CANVAS_WIDTH / style.ratio.widthOverHeight()
    val colors = if (photoUrl != null) PhotoColors else style.cardColors()

    BoxWithConstraints(modifier = modifier, contentAlignment = Alignment.Center) {
        val scale = minOf(maxWidth / CANVAS_WIDTH, maxHeight / canvasHeight, 1f)

        // 미리보기만 모서리를 자른다. 캡처는 안쪽 원본이라 저장 이미지엔 모서리가 남지 않는다
        Box(
            modifier = Modifier
                .size(CANVAS_WIDTH * scale, canvasHeight * scale)
                .clip(MaterialTheme.shapes.large)
        ) {
            // 시스템 글꼴 크기에 따라 저장 이미지가 달라지지 않게 배율 1 고정
            CompositionLocalProvider(
                LocalDensity provides Density(density = density.density, fontScale = 1f)
            ) {
                Box(
                    modifier = Modifier
                        .wrapContentSize(Alignment.TopStart, unbounded = true)
                        .requiredSize(CANVAS_WIDTH, canvasHeight)
                        // 축소는 표시에만 — drawWithContent는 축소 전 원본을 기록한다
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            transformOrigin = TransformOrigin(0f, 0f)
                        }
                        .drawWithContent {
                            captureLayer.record { this@drawWithContent.drawContent() }
                            drawLayer(captureLayer)
                        }
                        .background(colors.background)
                ) {
                    if (photoUrl != null) {
                        PhotoBackground(url = photoUrl, onImageSettled = onImageSettled)
                    }

                    Column(modifier = Modifier.fillMaxSize()) {
                        TopRow(activity = activity, showLogo = style.showLogo, colors = colors)
                        when (style.template) {
                            ExtractPersonalTemplate.SQUARE -> SquareBody(
                                activity = activity,
                                colors = colors,
                                fillOutsideDays = style.fillOutsideDays,
                                modifier = Modifier.weight(1f)
                            )
                            ExtractPersonalTemplate.DOT -> DotBody(
                                activity = activity,
                                ratio = style.ratio,
                                colors = colors,
                                fillOutsideDays = style.fillOutsideDays,
                                modifier = Modifier.weight(1f)
                            )
                        }
                    }
                }
            }
        }
    }
}

// 위(제목)·아래(달력)는 어둡게, 가운데는 사진이 살도록
@Composable
private fun PhotoBackground(url: String, onImageSettled: () -> Unit) {
    Box(modifier = Modifier.fillMaxSize()) {
        AsyncImage(
            model = url,
            contentDescription = null,
            contentScale = ContentScale.Crop,
            modifier = Modifier.fillMaxSize(),
            // 성공/실패 모두 "더 기다릴 필요 없음" — 저장 버튼 대기 해제용
            onSuccess = { onImageSettled() },
            onError = { onImageSettled() }
        )
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(
                    Brush.verticalGradient(
                        0f to Color.Black.copy(alpha = 0.5f),
                        0.3f to Color.Black.copy(alpha = 0.15f),
                        0.55f to Color.Black.copy(alpha = 0.3f),
                        1f to Color.Black.copy(alpha = 0.75f)
                    )
                )
        )
    }
}

@Composable
private fun TopRow(
    activity: MonthActivity,
    showLogo: Boolean,
    colors: CardColors
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(
                start = CARD_PADDING,
                top = CARD_PADDING,
                // 로고가 있으면 오른쪽 여백 없이 — 밑줄이 캔버스 끝까지 나간다
                end = if (showLogo) 0.dp else CARD_PADDING
            ),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = "${activity.year}년 ${activity.month}월",
            color = colors.text,
            fontSize = 20.sp,
            fontWeight = FontWeight.SemiBold,
            modifier = Modifier.weight(1f)
        )
        if (showLogo) {
            Spacer(Modifier.width(12.dp))
            LogoWithUnderline(
                height = TOP_LOGO_HEIGHT,
                color = colors.text,
                modifier = Modifier.width(TOP_LOGO_HEIGHT * LOGO_ASPECT + CARD_PADDING)
            )
        }
    }
}

// ─────────────────────────────────────────────
// 스퀘어
// ─────────────────────────────────────────────

@Composable
private fun SquareBody(
    activity: MonthActivity,
    colors: CardColors,
    fillOutsideDays: Boolean,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(start = CARD_PADDING, end = CARD_PADDING, bottom = CARD_PADDING)
    ) {
        Spacer(Modifier.height(4.dp))
        Row {
            Text(
                text = "${activity.activeDays}",
                color = colors.accent,
                fontSize = 17.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = "일 운동했어요",
                color = colors.textSecondary,
                fontSize = 15.sp,
                modifier = Modifier.alignByBaseline()
            )
        }

        // 달력을 아래로 — 사진 배경일 때 가운데가 사진 자리로 비는 구도. 사진이 없을 때도 어색하지 않다
        Spacer(Modifier.weight(1f))

        // 칸 폭은 항상 꽉 채운다 — 정사각을 고집하면 짧은 비율에서 달력이 가운데로 몰려
        // 제목과 시작선이 어긋난다
        MonthGrid(
            activity = activity,
            colors = colors,
            alignment = Alignment.BottomStart,
            fillWidth = true,
            maxCellHeight = SQUARE_MAX_CELL,
            outsideCell = if (fillOutsideDays) { width, height ->
                Box(
                    Modifier
                        .size(width, height)
                        .clip(CELL_SHAPE)
                        .background(colors.emptyCell.copy(alpha = colors.emptyCell.alpha * 0.4f))
                )
            } else null
        ) { day, width, height ->
            SquareCell(day = day, width = width, height = height, activity = activity, colors = colors)
        }
    }
}

// 9:16에서 칸이 세로로 끝없이 커지지 않게 — 정사각 근처에서 멈춘다
private val SQUARE_MAX_CELL = 42.dp

@Composable
private fun SquareCell(
    day: Int,
    width: Dp,
    height: Dp,
    activity: MonthActivity,
    colors: CardColors
) {
    val isActive = activity.isActive(day)
    val isFuture = activity.isFuture(day)

    Box(
        modifier = Modifier
            .size(width, height)
            .clip(CELL_SHAPE)
            .background(
                when {
                    isActive -> colors.accent
                    isFuture -> Color.Transparent
                    else -> colors.emptyCell
                }
            )
    ) {
        // 폰트 기본 줄 높이가 글자 위에 여백을 만든다 → 깎아서 숫자를 칸 위쪽에 붙인다
        Text(
            text = "$day",
            color = when {
                isActive -> colors.onAccent
                isFuture -> colors.textSecondary.copy(alpha = 0.4f)
                else -> colors.textSecondary
            },
            fontSize = 9.sp,
            fontWeight = FontWeight.SemiBold,
            style = TextStyle(
                lineHeight = 9.sp,
                lineHeightStyle = LineHeightStyle(
                    alignment = LineHeightStyle.Alignment.Center,
                    trim = LineHeightStyle.Trim.Both
                )
            ),
            modifier = Modifier.padding(start = 4.dp, top = 2.dp)
        )
    }
}

// ─────────────────────────────────────────────
// 도트
// ─────────────────────────────────────────────

@Composable
private fun DotBody(
    activity: MonthActivity,
    ratio: ExtractRatio,
    colors: CardColors,
    fillOutsideDays: Boolean,
    modifier: Modifier = Modifier
) {
    // 점이 칸보다 작아야 이번 달 칸과 구분된다 (홈 잔디와 같은 방식)
    val outsideCell: (@Composable (Dp, Dp) -> Unit)? = if (fillOutsideDays) { width, height ->
        Box(
            modifier = Modifier.size(width, height),
            contentAlignment = Alignment.Center
        ) {
            Box(
                Modifier
                    .size(OUTSIDE_DOT)
                    .clip(CircleShape)
                    .background(colors.text.copy(alpha = 0.2f))
            )
        }
    } else null

    if (ratio == ExtractRatio.STORY) {
        Column(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = CARD_PADDING, end = CARD_PADDING, bottom = CARD_PADDING)
        ) {
            Spacer(Modifier.height(20.dp))
            DotCount(activity = activity, colors = colors)
            Spacer(Modifier.height(24.dp))
            MonthGrid(
                activity = activity,
                colors = colors,
                alignment = Alignment.BottomCenter,
                fillWidth = false,
                outsideCell = outsideCell,
                modifier = Modifier.weight(1f)
            ) { day, width, _ ->
                Dot(day = day, size = width, activity = activity, colors = colors)
            }
        }
    } else {
        // 짧은 비율에서 위아래로 쌓으면 큰 숫자가 세로를 먹어 점이 작아진다 → 숫자 왼쪽 위, 달력 오른쪽 아래.
        // 달력 폭을 비율로 묶지 않으면 남은 폭을 전부 먹어 숫자에 붙어 보인다
        val gridFraction = if (ratio == ExtractRatio.FEED) 0.78f else 0.64f

        BoxWithConstraints(
            modifier = modifier
                .fillMaxWidth()
                .padding(start = CARD_PADDING, end = CARD_PADDING, top = 20.dp, bottom = CARD_PADDING)
        ) {
            DotCount(
                activity = activity,
                colors = colors,
                modifier = Modifier.align(Alignment.TopStart)
            )
            MonthGrid(
                activity = activity,
                colors = colors,
                alignment = Alignment.BottomEnd,
                fillWidth = false,
                outsideCell = outsideCell,
                modifier = Modifier
                    .align(Alignment.BottomEnd)
                    .width(maxWidth * gridFraction)
                    .fillMaxHeight()
            ) { day, width, _ ->
                Dot(day = day, size = width, activity = activity, colors = colors)
            }
        }
    }
}

@Composable
private fun DotCount(
    activity: MonthActivity,
    colors: CardColors,
    modifier: Modifier = Modifier
) {
    Column(modifier = modifier) {
        Row {
            Text(
                text = "${activity.activeDays}",
                color = colors.accent,
                fontSize = 64.sp,
                lineHeight = 64.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alignByBaseline()
            )
            Text(
                text = "일",
                color = colors.text,
                fontSize = 22.sp,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.alignByBaseline()
            )
        }
        // 상단에 달이 있으니 반복하지 않는다 (지난달 카드에 '이번 달'이 찍히지 않게)
        Text(
            text = "운동한 날",
            color = colors.textSecondary,
            fontSize = 14.sp
        )
    }
}

@Composable
private fun Dot(
    day: Int,
    size: Dp,
    activity: MonthActivity,
    colors: CardColors
) {
    Box(
        modifier = Modifier
            .size(size)
            .clip(CircleShape)
            .then(
                when {
                    activity.isActive(day) -> Modifier.background(colors.accent)
                    activity.isFuture(day) -> Modifier.border(1.dp, colors.emptyCell, CircleShape)
                    else -> Modifier.background(colors.emptyCell)
                }
            )
    )
}

// ─────────────────────────────────────────────
// 공통 달력: 요일 줄 + 주 단위 칸
// fillWidth = true  → 칸 폭은 가로를 꽉 채우고 높이만 남는 공간에 맞춘다
// fillWidth = false → 정사각, 폭·높이 중 작은 쪽에 맞춘다
// outsideCell = null → 그 달이 아닌 칸은 비워둔다
// ─────────────────────────────────────────────

@Composable
private fun MonthGrid(
    activity: MonthActivity,
    colors: CardColors,
    alignment: Alignment,
    fillWidth: Boolean,
    outsideCell: (@Composable (width: Dp, height: Dp) -> Unit)?,
    modifier: Modifier = Modifier,
    maxCellHeight: Dp = Dp.Infinity,
    cell: @Composable (day: Int, width: Dp, height: Dp) -> Unit
) {
    BoxWithConstraints(
        modifier = modifier.fillMaxWidth(),
        contentAlignment = alignment
    ) {
        val rows = activity.weekCount
        val byWidth = ((maxWidth - CELL_GAP * 6) / 7).coerceAtLeast(0.dp)
        // 요일 줄 + 칸 줄 사이 간격(rows개) + 칸 rows개
        val byHeight = ((maxHeight - WEEKDAY_LABEL_HEIGHT - CELL_GAP * rows) / rows).coerceAtLeast(0.dp)
        val cellHeight = minOf(byWidth, byHeight, maxCellHeight)
        val cellWidth = if (fillWidth) byWidth else cellHeight

        Column(verticalArrangement = Arrangement.spacedBy(CELL_GAP)) {
            Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                WEEKDAYS.forEach { label ->
                    Box(
                        modifier = Modifier
                            .width(cellWidth)
                            .height(WEEKDAY_LABEL_HEIGHT),
                        contentAlignment = Alignment.Center
                    ) {
                        // 폰트 기본 줄 높이가 칸 높이보다 커서 글자 아래가 잘렸다 → 줄 높이를 직접 정하고 위아래 여백을 깎는다
                        Text(
                            text = label,
                            color = colors.textSecondary,
                            fontSize = 10.sp,
                            style = TextStyle(
                                lineHeight = 12.sp,
                                lineHeightStyle = LineHeightStyle(
                                    alignment = LineHeightStyle.Alignment.Center,
                                    trim = LineHeightStyle.Trim.Both
                                )
                            )
                        )
                    }
                }
            }
            repeat(rows) { week ->
                Row(horizontalArrangement = Arrangement.spacedBy(CELL_GAP)) {
                    repeat(7) { weekday ->
                        val day = activity.dayAt(week, weekday)
                        when {
                            day != null -> cell(day, cellWidth, cellHeight)
                            outsideCell != null -> outsideCell(cellWidth, cellHeight)
                            else -> Spacer(Modifier.size(cellWidth, cellHeight))
                        }
                    }
                }
            }
        }
    }
}

private fun ExtractRatio.widthOverHeight(): Float = when (this) {
    ExtractRatio.STORY -> 9f / 16f
    ExtractRatio.FEED -> 4f / 5f
    ExtractRatio.SQUARE -> 1f
}