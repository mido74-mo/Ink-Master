package app.inkmaster.domain.progress

import app.inkmaster.domain.language.LanguageId

data class CharacterProgress(
    val contentId: String,
    val language: LanguageId,
    val bestScore: Float = 0f,
    val lastScore: Float = 0f,
    val attempts: Int = 0,
    val mastered: Boolean = false,
    val masteryStreak: Int = 0,
    val intervalIndex: Int = 0,
    val dueAtMillis: Long = 0L,
    val lastPracticedMillis: Long = 0L
)

interface ProgressRepository {
    fun get(contentId: String): CharacterProgress?
    fun getAll(language: LanguageId): List<CharacterProgress>
    fun save(progress: CharacterProgress)
    fun reset(language: LanguageId)
}
