package app.inkmaster.data

import app.inkmaster.domain.language.LanguageId

/** One completed character attempt. Kept free of Android imports so stats stay JVM-testable. */
data class AttemptRecord(
    val contentId: String,
    val language: LanguageId,
    val score: Float,
    val weakestDimension: String?,
    val timestampMillis: Long
)
