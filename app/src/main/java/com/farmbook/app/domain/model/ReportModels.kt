package com.farmbook.app.domain.model

enum class ReportTemplate {
    PROJECT_PNL,
    ANIMAL_GROWTH,
    BATCH_CLOSING,
    POND_CYCLE,
    CROP_SEASON,
    LABOUR_SHEET
}

data class ReportDocument(
    val template: ReportTemplate,
    val title: String,
    val subtitle: String,
    val headers: List<String>,
    val rows: List<List<String>>,
    val summaryLines: List<String> = emptyList()
)
