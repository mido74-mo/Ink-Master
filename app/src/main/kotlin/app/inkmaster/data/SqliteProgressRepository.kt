package app.inkmaster.data

import android.content.ContentValues
import android.content.Context
import android.database.Cursor
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteException
import android.database.sqlite.SQLiteOpenHelper
import app.inkmaster.domain.language.LanguageId
import app.inkmaster.domain.progress.CharacterProgress
import app.inkmaster.domain.progress.ProgressRepository

/** Local SQLite persistence for progress and attempt history. */
class ProgressDatabase(private val context: Context) :
    SQLiteOpenHelper(context, DB_NAME, null, DB_VERSION) {

    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """
            CREATE TABLE progress (
                content_id TEXT PRIMARY KEY NOT NULL,
                language TEXT NOT NULL,
                best_score REAL NOT NULL,
                last_score REAL NOT NULL,
                attempts INTEGER NOT NULL,
                mastered INTEGER NOT NULL,
                mastery_streak INTEGER NOT NULL,
                interval_index INTEGER NOT NULL,
                due_at INTEGER NOT NULL,
                last_practiced INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_progress_language ON progress(language)")
        db.execSQL(
            """
            CREATE TABLE attempts (
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                content_id TEXT NOT NULL,
                language TEXT NOT NULL,
                score REAL NOT NULL,
                weakest_dimension TEXT,
                timestamp INTEGER NOT NULL
            )
            """.trimIndent()
        )
        db.execSQL("CREATE INDEX idx_attempts_language_time ON attempts(language, timestamp)")
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // v1 is the first schema. Content IDs are stable; progress is not tied to content tables.
        if (oldVersion < newVersion) {
            recoverEmpty(db)
        }
    }

    override fun onDowngrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        recoverEmpty(db)
    }

    override fun getWritableDatabase(): SQLiteDatabase = try {
        super.getWritableDatabase()
    } catch (_: SQLiteException) {
        context.deleteDatabase(DB_NAME)
        super.getWritableDatabase()
    }

    override fun getReadableDatabase(): SQLiteDatabase = try {
        super.getReadableDatabase()
    } catch (_: SQLiteException) {
        context.deleteDatabase(DB_NAME)
        super.getReadableDatabase()
    }

    private fun recoverEmpty(db: SQLiteDatabase) {
        db.execSQL("DROP TABLE IF EXISTS progress")
        db.execSQL("DROP TABLE IF EXISTS attempts")
        onCreate(db)
    }

    companion object {
        const val DB_NAME = "ink_progress.db"
        const val DB_VERSION = 1
    }
}

class SqliteProgressRepository(context: Context) : ProgressRepository {
    private val helper = ProgressDatabase(context.applicationContext)
    private val lock = Any()

    override fun get(contentId: String): CharacterProgress? = synchronized(lock) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM progress WHERE content_id = ? LIMIT 1",
            arrayOf(contentId)
        ).use { cursor ->
            if (cursor.moveToFirst()) cursor.toProgress() else null
        }
    }

    override fun getAll(language: LanguageId): List<CharacterProgress> = synchronized(lock) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM progress WHERE language = ? ORDER BY last_practiced DESC",
            arrayOf(language.code)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toProgress())
            }
        }
    }

    fun getAllLanguages(): List<CharacterProgress> = synchronized(lock) {
        helper.readableDatabase.rawQuery(
            "SELECT * FROM progress ORDER BY content_id ASC",
            null
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) add(cursor.toProgress())
            }
        }
    }

    override fun save(progress: CharacterProgress) = synchronized(lock) {
        val values = ContentValues().apply {
            put("content_id", progress.contentId)
            put("language", progress.language.code)
            put("best_score", progress.bestScore)
            put("last_score", progress.lastScore)
            put("attempts", progress.attempts)
            put("mastered", if (progress.mastered) 1 else 0)
            put("mastery_streak", progress.masteryStreak)
            put("interval_index", progress.intervalIndex)
            put("due_at", progress.dueAtMillis)
            put("last_practiced", progress.lastPracticedMillis)
        }
        helper.writableDatabase.insertWithOnConflict(
            "progress", null, values, SQLiteDatabase.CONFLICT_REPLACE
        )
        Unit
    }

    fun recordAttempt(attempt: AttemptRecord) = synchronized(lock) {
        val values = ContentValues().apply {
            put("content_id", attempt.contentId)
            put("language", attempt.language.code)
            put("score", attempt.score)
            put("weakest_dimension", attempt.weakestDimension)
            put("timestamp", attempt.timestampMillis)
        }
        helper.writableDatabase.insertOrThrow("attempts", null, values)
        Unit
    }

    fun attempts(language: LanguageId): List<AttemptRecord> = synchronized(lock) {
        helper.readableDatabase.rawQuery(
            "SELECT content_id, language, score, weakest_dimension, timestamp FROM attempts " +
                "WHERE language = ? ORDER BY timestamp ASC",
            arrayOf(language.code)
        ).use { cursor ->
            buildList {
                while (cursor.moveToNext()) {
                    add(
                        AttemptRecord(
                            contentId = cursor.getString(0),
                            language = LanguageId.fromCode(cursor.getString(1)),
                            score = cursor.getFloat(2),
                            weakestDimension = if (cursor.isNull(3)) null else cursor.getString(3),
                            timestampMillis = cursor.getLong(4)
                        )
                    )
                }
            }
        }
    }

    override fun reset(language: LanguageId) = synchronized(lock) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("progress", "language = ?", arrayOf(language.code))
            db.delete("attempts", "language = ?", arrayOf(language.code))
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Unit
    }

    fun resetAll() = synchronized(lock) {
        val db = helper.writableDatabase
        db.beginTransaction()
        try {
            db.delete("progress", null, null)
            db.delete("attempts", null, null)
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        Unit
    }

    fun close() = synchronized(lock) { helper.close() }

    private fun Cursor.toProgress(): CharacterProgress = CharacterProgress(
        contentId = getString(getColumnIndexOrThrow("content_id")),
        language = LanguageId.fromCode(getString(getColumnIndexOrThrow("language"))),
        bestScore = getFloat(getColumnIndexOrThrow("best_score")),
        lastScore = getFloat(getColumnIndexOrThrow("last_score")),
        attempts = getInt(getColumnIndexOrThrow("attempts")),
        mastered = getInt(getColumnIndexOrThrow("mastered")) != 0,
        masteryStreak = getInt(getColumnIndexOrThrow("mastery_streak")),
        intervalIndex = getInt(getColumnIndexOrThrow("interval_index")),
        dueAtMillis = getLong(getColumnIndexOrThrow("due_at")),
        lastPracticedMillis = getLong(getColumnIndexOrThrow("last_practiced"))
    )
}
