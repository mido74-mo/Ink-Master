package app.inkmaster.data

import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.domain.progress.ProgressArchive
import app.inkmaster.domain.progress.ProgressCodec

data class ImportSummary(
    val imported: Int,
    val skipped: Int,
    val totalInArchive: Int
)

/** Pure export/import helpers so merge rules can be unit tested without Android. */
object ProgressTransfer {
    fun archive(
        items: List<CharacterProgress>,
        exportedAtMillis: Long,
        appVersion: String
    ): ProgressArchive = ProgressArchive(
        exportedAtMillis = exportedAtMillis,
        appVersion = appVersion,
        items = items.sortedBy { it.contentId }
    )

    /**
     * Merge imported records into existing ones. A record only replaces the local
     * record when it was practiced at the same time or later; older archives never
     * roll progress back.
     */
    fun merge(
        existing: List<CharacterProgress>,
        incoming: List<CharacterProgress>
    ): List<CharacterProgress> {
        val result = LinkedHashMap<String, CharacterProgress>()
        existing.forEach { result[it.contentId] = it }
        incoming.forEach { item ->
            val current = result[item.contentId]
            if (current == null || item.lastPracticedMillis >= current.lastPracticedMillis) {
                result[item.contentId] = item
            }
        }
        return result.values.toList()
    }

    fun encode(items: List<CharacterProgress>, exportedAtMillis: Long, appVersion: String): String =
        ProgressCodec.encode(archive(items, exportedAtMillis, appVersion))

    /** Decodes, validates and merges an archive, returning only the records to save. */
    fun decodeAndPlan(
        existing: List<CharacterProgress>,
        json: String
    ): Pair<ImportSummary, List<CharacterProgress>> {
        val archive = ProgressCodec.decode(json)
        val existingById = existing.associateBy { it.contentId }
        val toSave = ArrayList<CharacterProgress>()
        var skipped = 0
        for (item in archive.items) {
            val current = existingById[item.contentId]
            if (current == null || item.lastPracticedMillis >= current.lastPracticedMillis) {
                if (current != item) toSave.add(item)
            } else {
                skipped++
            }
        }
        return ImportSummary(
            imported = toSave.size,
            skipped = skipped,
            totalInArchive = archive.items.size
        ) to toSave
    }
}
