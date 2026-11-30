package com.jinsupark.helpumta.ui.screen.group.components

import androidx.compose.foundation.clickable
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.DpOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/**
 * 앱 공통 드롭다운 메뉴. 기본값 네 가지를 메뉴 안에서만 갈아끼운다.
 *
 *  - 모서리: shapes.extraSmall(4dp)을 가져가는데 이 앱의 카드·사진은 12~16dp다.
 *  - 배경: surfaceContainer는 라이트에서 회색빛이라 흰 배경 위에 판때기로 뜬다.
 *    흰색으로 두고 그림자로 띄운다. 다크는 반대로 배경보다 밝아야 떠 보인다.
 *  - surfaceTint: tonalElevation(3dp)이 이걸 덧칠해서 흰색을 지정해도 주황빛이 돈다.
 *  - 위치: 기준 버튼의 오른쪽 모서리에 정렬돼 화면 가장자리에 붙는다.
 */
@Composable
fun AppMenu(
    expanded: Boolean,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    MaterialTheme(
        colorScheme = scheme.copy(
            surfaceContainer = if (isSystemInDarkTheme()) scheme.surfaceContainerHigh
            else scheme.surface,
            surfaceTint = Color.Transparent
        ),
        shapes = MaterialTheme.shapes.copy(extraSmall = RoundedCornerShape(16.dp))
    ) {
        DropdownMenu(
            expanded = expanded,
            onDismissRequest = onDismissRequest,
            offset = DpOffset(x = (-8).dp, y = 4.dp),
            content = content
        )
    }
}

/**
 * DropdownMenuItem을 쓰지 않고 Row로 직접 그린다.
 *
 * 메뉴 폭은 DropdownMenu의 Column이 width(IntrinsicSize.Max)로 가장 긴 항목에 맞춰 잡는데,
 * DropdownMenuItem은 minWidth 112dp를 안쪽에 박아둬서 짧은 항목만 있는 메뉴도 112dp로 벌어진다.
 * 바깥 modifier로는 이걸 못 이긴다 — Column이 읽는 건 측정값이 아니라 intrinsic 폭이고,
 * 그 값이 이미 112로 올라온 뒤이기 때문. 그래서 래퍼를 걷어내고 상수를 직접 쥔다.
 */
@Composable
fun AppMenuItem(
    text: String,
    destructive: Boolean = false,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            // 긴 항목이 생겨도 화면을 넘지 않게 — M3가 걸어두던 상한을 그대로 둔다
            .widthIn(max = 280.dp)
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .height(40.dp)
            .padding(start = 20.dp, end = 48.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            // 기본 스타일은 labelLarge다 — 버튼용으로 키운 크기가 메뉴까지 따라온다
            fontSize = 12.sp,
            lineHeight = 16.sp,
            fontWeight = FontWeight.Medium,
            color = if (destructive) MaterialTheme.colorScheme.error
            else MaterialTheme.colorScheme.onSurface,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}