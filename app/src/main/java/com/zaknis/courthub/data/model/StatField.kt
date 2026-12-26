package com.zaknis.courthub.data.model

private const val MAKS_ANGKA = 200

/**
 * Angka yang dicatat per pemain per pertandingan. Poin tidak termasuk karena dihitung.
 *
 * @property maks batas atas yang diterima backend.
 */
enum class StatField(val label: String, val nama: String, val maks: Int = MAKS_ANGKA) {
    MENIT("MIN", "menit bermain", maks = 60),
    PF("PF", "foul", maks = 5),
    FGM("FGM", "tembakan masuk"),
    FGA("FGA", "percobaan tembakan"),
    TPM("3PM", "tiga angka masuk"),
    TPA("3PA", "percobaan tiga angka"),
    FTM("FTM", "lemparan bebas masuk"),
    FTA("FTA", "percobaan lemparan bebas"),
    OREB("OREB", "rebound ofensif"),
    DREB("DREB", "rebound defensif"),
    AST("AST", "assist"),
    STL("STL", "steal"),
    BLK("BLK", "block"),
    TOV("TOV", "turnover"),
}

typealias BoxScore = Map<StatField, Int>

private operator fun BoxScore.invoke(field: StatField) = this[field] ?: 0

/** FGM sudah termasuk tembakan tiga angka, jadi 3PM hanya menambah satu poin lagi. */
val BoxScore.poin: Int
    get() = 2 * this(StatField.FGM) + this(StatField.TPM) + this(StatField.FTM)

val BoxScore.rebound: Int get() = this(StatField.OREB) + this(StatField.DREB)

val BoxScore.assist: Int get() = this(StatField.AST)
