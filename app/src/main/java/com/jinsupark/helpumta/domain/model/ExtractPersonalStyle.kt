package com.jinsupark.helpumta.domain.model

enum class ExtractPersonalTemplate {
    SQUARE,
    DOT;

    fun defaultPalette(): ExtractPalette = when (this) {
        SQUARE -> ExtractPalette(ExtractColor.WHITE, ExtractColor.BLACK)
        DOT -> ExtractPalette(ExtractColor.BLACK, ExtractColor.WHITE)
    }
}

/**
 * 개인 카드 스타일. 그룹 추출(ExtractStyle)과 옵션 구성이 달라 따로 둔다.
 * 아직 저장하지 않는다 — 템플릿이 확정되면 DataStore를 붙인다.
 */
data class ExtractPersonalStyle(
    val template: ExtractPersonalTemplate = ExtractPersonalTemplate.SQUARE,
    val ratio: ExtractRatio = ExtractRatio.STORY,
    val showLogo: Boolean = true,
    val fillOutsideDays: Boolean = true,
    val showPhoto: Boolean = true,
    val palettes: Map<ExtractPersonalTemplate, ExtractPalette> = emptyMap()
) {
    val palette: ExtractPalette get() = palettes[template] ?: template.defaultPalette()

    fun withPalette(palette: ExtractPalette): ExtractPersonalStyle =
        copy(palettes = palettes + (template to palette))
}