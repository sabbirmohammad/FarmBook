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
    val summaryLines: List<String> = emptyList(),
    val fxRateNote: String? = null
)

@Suppress("LongParameterList")
data class ReportLabels(
    val titlePnlTemplate: (String) -> String = { "Project P&L · $it" },
    val titleAnimalTemplate: (String) -> String = { "Animal Growth Sheet · $it" },
    val titleBatchTemplate: (String) -> String = { "Batch Closing Report · $it" },
    val titlePondTemplate: (String) -> String = { "Pond Cycle Report · $it" },
    val titleCropTemplate: (String) -> String = { "Crop Season Report · $it" },
    val titleLabour: String = "Labour Attendance & Wage Sheet",
    val pnlHeaders: List<String> = listOf("Date", "Kind", "Category", "Note", "Amount"),
    val animalHeaders: List<String> = listOf("Tag", "Name / Breed", "Mode", "Latest weight", "Method", "ADG"),
    val batchHeaders: List<String> = listOf("Batch", "Strain", "Age", "Alive / Placed", "Livability", "FCR", "EPEF"),
    val pondHeaders: List<String> = listOf("Pond", "Cycle", "Species", "Biomass", "Survival", "FCR", "Harvested"),
    val cropHeaders: List<String> = listOf(
        "Plot",
        "Crop / Season",
        "Yield / area",
        "Cost",
        "Revenue",
        "B:C",
        "Break-even/kg"
    ),
    val labourHeaders: List<String> = listOf("Worker", "Pay type", "Rate", "Days", "Est. earned", "Paid"),
    val sumIncome: (String) -> String = { "Income: $it" },
    val sumExpense: (String) -> String = { "Operating expense: $it" },
    val sumLabour: (String) -> String = { "Labour: $it" },
    val sumNetProfit: (String) -> String = { "Net profit: $it" },
    val sumStockValue: (String) -> String = { "Unsold stock value: $it" },
    val sumUnpaidWages: (String) -> String = { "Unpaid worker wages: $it" },
    val sumTrueAdjustedProfit: (String) -> String = { "True adjusted profit: $it" },
    val sumDues: (String, String) -> String = { rec, pay -> "Receivables / Payables: $rec / $pay" },
    val sumAnimals: (String) -> String = { "Animals tracked: $it" },
    val sumBatches: (String) -> String = { "Batches: $it" },
    val sumPonds: (String) -> String = { "Ponds: $it" },
    val sumCrops: (String) -> String = { "Crop cycles: $it" },
    val sumWages: (String) -> String = { "Total wages paid: $it" },
    val kgPerDaySuffix: String = "kg/d",
    val daysSuffix: String = "d",
    val areaUnitLabel: String? = null,
    val resolveLedgerKind: (LedgerKind) -> String = { it.name },
    val resolveAnimalMode: (AnimalMode) -> String = { it.name },
    val resolveWeightMethod: (WeightMethod) -> String = { it.name },
    val resolvePayType: (PayType) -> String = { it.name },
    val resolveBreed: (String) -> String = { it },
    val resolveSpecies: (String) -> String = { it },
    val resolveSeason: (String) -> String = { it },
    val fxRateNote: String? = null
)
