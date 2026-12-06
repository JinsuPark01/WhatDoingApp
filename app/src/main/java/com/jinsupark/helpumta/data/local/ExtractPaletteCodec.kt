package com.jinsupark.helpumta.data.local

import com.jinsupark.helpumta.domain.model.extract.ExtractColor
import com.jinsupark.helpumta.domain.model.extract.ExtractPalette

// 팔레트 저장 형식 "BLACK:WHITE" (배경:글씨) — 그룹 추출·개인 카드 DataStore가 같이 쓴다
internal object ExtractPaletteCodec {
    private const val SEPARATOR = ":"

    fun encode(palette: ExtractPalette): String =
        "${palette.background.name}$SEPARATOR${palette.text.name}"

    // 깨진 값이나 지원하지 않는 조합이면 null → 호출하는 쪽이 대표 색으로 채운다
    fun decode(raw: String): ExtractPalette? {
        val parts = raw.split(SEPARATOR)
        if (parts.size != 2) return null
        val background = runCatching { ExtractColor.valueOf(parts[0]) }.getOrNull() ?: return null
        val text = runCatching { ExtractColor.valueOf(parts[1]) }.getOrNull() ?: return null
        return ExtractPalette(background, text).takeIf { it.isValid }
    }
}