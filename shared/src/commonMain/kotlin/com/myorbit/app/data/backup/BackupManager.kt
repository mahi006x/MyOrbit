package com.myorbit.app.data.backup

import com.myorbit.app.db.MyOrbitDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

data class BackupSummary(
    val categoryCount: Int,
    val habitCount: Int,
    val scheduleCount: Int,
    val habitCompletionCount: Int,
    val taskCount: Int,
    val taskCompletionCount: Int,
    val settingCount: Int,
)

/**
 * Pure KMP local backup, atomic restore, and CSV export engine.
 * Zero network, zero sign-in, zero external serialization dependencies.
 */
class BackupManager(
    private val database: MyOrbitDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) {
    suspend fun createBackup(exportedAtMillis: Long): String = withContext(ioDispatcher) {
        val sb = StringBuilder()
        sb.appendLine(MAGIC_HEADER)
        sb.appendLine("EXPORTED_AT\t$exportedAtMillis")

        for (r in database.appMetadataQueries.selectAllMetadata().executeAsList()) {
            sb.appendLine(listOf("META", enc(r.key), enc(r.value_), r.updated_at.toString()).joinToString("\t"))
        }
        for (r in database.categoryQueries.selectAllCategories().executeAsList()) {
            sb.appendLine(
                listOf(
                    "CAT", enc(r.id), enc(r.name), enc(r.icon_key), enc(r.color_hex),
                    r.is_default.toString(), r.sort_order.toString(), r.created_at.toString(), r.updated_at.toString(),
                ).joinToString("\t"),
            )
        }
        val habits = database.habitQueries.selectAllHabits().executeAsList()
        for (r in habits) {
            sb.appendLine(
                listOf(
                    "HABIT", enc(r.id), enc(r.title), enc(r.description), enc(r.category), encOpt(r.category_id),
                    enc(r.priority), enc(r.habit_type), r.is_avoidance.toString(), r.target_value.toString(),
                    encOpt(r.unit), enc(r.color_key), enc(r.icon_key), enc(r.status), r.sort_order.toString(),
                    r.created_at.toString(), r.updated_at.toString(), r.archived_at?.toString() ?: NULL_TOKEN,
                ).joinToString("\t"),
            )
        }
        for (h in habits) {
            for (r in database.habitQueries.selectSchedulesForHabit(h.id).executeAsList()) {
                sb.appendLine(
                    listOf(
                        "HSCHED", enc(r.id), enc(r.habit_id), enc(r.frequency_type), encOpt(r.days_of_week),
                        r.times_per_week?.toString() ?: NULL_TOKEN, encOpt(r.reminder_time),
                        enc(r.start_date), encOpt(r.end_date), r.created_at.toString(), r.updated_at.toString(),
                    ).joinToString("\t"),
                )
            }
            for (r in database.habitQueries.selectCompletionsForHabit(h.id).executeAsList()) {
                sb.appendLine(
                    listOf(
                        "HCOMP", enc(r.id), enc(r.habit_id), enc(r.completed_date), r.value_.toString(),
                        r.is_completed.toString(), encOpt(r.note), r.created_at.toString(), r.updated_at.toString(),
                    ).joinToString("\t"),
                )
            }
        }
        val tasks = database.taskQueries.selectAllTasks().executeAsList()
        for (r in tasks) {
            sb.appendLine(
                listOf(
                    "TASK", enc(r.id), enc(r.title), enc(r.description), enc(r.scheduled_date), encOpt(r.due_time),
                    enc(r.priority), enc(r.category), encOpt(r.category_id), enc(r.recurrence_type),
                    r.is_completed.toString(), r.completed_at?.toString() ?: NULL_TOKEN,
                    r.created_at.toString(), r.updated_at.toString(),
                ).joinToString("\t"),
            )
        }
        for (t in tasks) {
            for (r in database.taskQueries.selectTaskCompletionsForTask(t.id).executeAsList()) {
                sb.appendLine(
                    listOf(
                        "TCOMP", enc(r.id), enc(r.task_id), enc(r.completed_date), r.is_completed.toString(),
                        r.completed_at?.toString() ?: NULL_TOKEN, r.created_at.toString(), r.updated_at.toString(),
                    ).joinToString("\t"),
                )
            }
        }
        sb.toString()
    }

    /**
     * Validates a backup file strictly without modifying the database.
     */
    fun validateBackup(content: String): Result<BackupSummary> = runCatching {
        val lines = content.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotEmpty() }.toList()
        require(lines.isNotEmpty() && lines.first() == MAGIC_HEADER) {
            "Invalid backup header. Expected $MAGIC_HEADER."
        }
        var meta = 0
        var cat = 0
        var habit = 0
        var sched = 0
        var hcomp = 0
        var task = 0
        var tcomp = 0

        for (line in lines.drop(1)) {
            val cols = line.split("\t")
            when (cols.firstOrNull()) {
                "EXPORTED_AT" -> require(cols.size == 2 && cols[1].toLongOrNull() != null) { "Invalid EXPORTED_AT line." }
                "META" -> { require(cols.size == 4 && cols[3].toLongOrNull() != null) { "Invalid META row." }; meta++ }
                "CAT" -> { require(cols.size == 9) { "Invalid CAT row." }; cat++ }
                "HABIT" -> { require(cols.size == 18 && cols[9].toDoubleOrNull() != null) { "Invalid HABIT row." }; habit++ }
                "HSCHED" -> { require(cols.size == 11) { "Invalid HSCHED row." }; sched++ }
                "HCOMP" -> { require(cols.size == 9 && cols[4].toDoubleOrNull() != null) { "Invalid HCOMP row." }; hcomp++ }
                "TASK" -> { require(cols.size == 14) { "Invalid TASK row." }; task++ }
                "TCOMP" -> { require(cols.size == 8) { "Invalid TCOMP row." }; tcomp++ }
                else -> throw IllegalArgumentException("Unknown backup record type: ${cols.firstOrNull()}")
            }
        }
        BackupSummary(cat, habit, sched, hcomp, task, tcomp, meta)
    }

    /**
     * Validates and atomically replaces all database records inside one SQLite transaction.
     * Any validation or SQL failure leaves existing data completely unchanged.
     */
    suspend fun importBackupAtomic(content: String): Result<BackupSummary> = withContext(ioDispatcher) {
        val summary = validateBackup(content).getOrElse { return@withContext Result.failure(it) }
        val lines = content.lineSequence().map { it.trimEnd('\r') }.filter { it.isNotEmpty() }.drop(1).toList()

        try {
            database.transaction {
                for (t in database.taskQueries.selectAllTasks().executeAsList()) {
                    database.taskQueries.deleteTaskById(t.id)
                }
                for (h in database.habitQueries.selectAllHabits().executeAsList()) {
                    database.habitQueries.deleteHabitById(h.id)
                }
                for (c in database.categoryQueries.selectAllCategories().executeAsList()) {
                    database.categoryQueries.deleteCategoryById(c.id)
                }
                for (m in database.appMetadataQueries.selectAllMetadata().executeAsList()) {
                    database.appMetadataQueries.deleteMetadataByKey(m.key)
                }

                for (line in lines) {
                    val c = line.split("\t")
                    when (c[0]) {
                        "META" -> database.appMetadataQueries.upsertMetadata(dec(c[1]), dec(c[2]), c[3].toLong())
                        "CAT" -> database.categoryQueries.insertCategoryOrIgnore(
                            dec(c[1]), dec(c[2]), dec(c[3]), dec(c[4]),
                            c[5].toLong(), c[6].toLong(), c[7].toLong(), c[8].toLong(),
                        )
                        "HABIT" -> database.habitQueries.insertHabit(
                            dec(c[1]), dec(c[2]), dec(c[3]), dec(c[4]), decOpt(c[5]),
                            dec(c[6]), dec(c[7]), c[8].toLong(), c[9].toDouble(), decOpt(c[10]),
                            dec(c[11]), dec(c[12]), dec(c[13]), c[14].toLong(), c[15].toLong(),
                            c[16].toLong(), c[17].takeIf { it != NULL_TOKEN }?.toLong(),
                        )
                        "HSCHED" -> database.habitQueries.upsertSchedule(
                            dec(c[1]), dec(c[2]), dec(c[3]), decOpt(c[4]),
                            c[5].takeIf { it != NULL_TOKEN }?.toLong(), decOpt(c[6]),
                            dec(c[7]), decOpt(c[8]), c[9].toLong(), c[10].toLong(),
                        )
                        "HCOMP" -> database.habitQueries.upsertCompletion(
                            dec(c[1]), dec(c[2]), dec(c[3]), c[4].toDouble(),
                            c[5].toLong(), decOpt(c[6]), c[7].toLong(), c[8].toLong(),
                        )
                        "TASK" -> database.taskQueries.insertTask(
                            dec(c[1]), dec(c[2]), dec(c[3]), dec(c[4]), decOpt(c[5]),
                            dec(c[6]), dec(c[7]), decOpt(c[8]), dec(c[9]), c[10].toLong(),
                            c[11].takeIf { it != NULL_TOKEN }?.toLong(), c[12].toLong(), c[13].toLong(),
                        )
                        "TCOMP" -> database.taskQueries.upsertTaskCompletion(
                            dec(c[1]), dec(c[2]), dec(c[3]), c[4].toLong(),
                            c[5].takeIf { it != NULL_TOKEN }?.toLong(), c[6].toLong(), c[7].toLong(),
                        )
                    }
                }
            }
            Result.success(summary)
        } catch (e: Throwable) {
            Result.failure(e)
        }
    }

    suspend fun exportHabitsCsv(): String = withContext(ioDispatcher) {
        val sb = StringBuilder()
        sb.appendLine("id,title,description,category,priority,type,is_avoidance,target_value,unit,status")
        for (h in database.habitQueries.selectAllHabits().executeAsList()) {
            sb.appendLine(
                listOf(
                    h.id, h.title, h.description, h.category, h.priority, h.habit_type,
                    (h.is_avoidance != 0L).toString(), h.target_value.toString(), h.unit.orEmpty(), h.status,
                ).joinToString(",") { csvCell(it) },
            )
        }
        sb.toString()
    }

    suspend fun exportTasksCsv(): String = withContext(ioDispatcher) {
        val sb = StringBuilder()
        sb.appendLine("id,title,description,scheduled_date,due_time,priority,category,recurrence,is_completed")
        for (t in database.taskQueries.selectAllTasks().executeAsList()) {
            sb.appendLine(
                listOf(
                    t.id, t.title, t.description, t.scheduled_date, t.due_time.orEmpty(),
                    t.priority, t.category, t.recurrence_type, (t.is_completed != 0L).toString(),
                ).joinToString(",") { csvCell(it) },
            )
        }
        sb.toString()
    }

    suspend fun exportCompletionsCsv(): String = withContext(ioDispatcher) {
        val sb = StringBuilder()
        sb.appendLine("kind,item_id,date,value,is_completed,note")
        for (h in database.habitQueries.selectAllHabits().executeAsList()) {
            for (c in database.habitQueries.selectCompletionsForHabit(h.id).executeAsList()) {
                sb.appendLine(
                    listOf("HABIT", c.habit_id, c.completed_date, c.value_.toString(), (c.is_completed != 0L).toString(), c.note.orEmpty())
                        .joinToString(",") { csvCell(it) },
                )
            }
        }
        for (t in database.taskQueries.selectAllTasks().executeAsList()) {
            for (c in database.taskQueries.selectTaskCompletionsForTask(t.id).executeAsList()) {
                sb.appendLine(
                    listOf("TASK", c.task_id, c.completed_date, "1", (c.is_completed != 0L).toString(), "")
                        .joinToString(",") { csvCell(it) },
                )
            }
        }
        sb.toString()
    }

    private fun enc(s: String): String = s.replace("\\", "\\\\").replace("\t", "\\t").replace("\n", "\\n").replace("\r", "\\r")
    private fun encOpt(s: String?): String = if (s == null) NULL_TOKEN else enc(s)
    private fun dec(s: String): String {
        val out = StringBuilder(s.length)
        var i = 0
        while (i < s.length) {
            val ch = s[i]
            if (ch == '\\' && i + 1 < s.length) {
                when (s[i + 1]) {
                    '\\' -> out.append('\\')
                    't' -> out.append('\t')
                    'n' -> out.append('\n')
                    'r' -> out.append('\r')
                    else -> out.append(s[i + 1])
                }
                i += 2
            } else {
                out.append(ch)
                i++
            }
        }
        return out.toString()
    }
    private fun decOpt(s: String): String? = if (s == NULL_TOKEN) null else dec(s)

    private fun csvCell(raw: String): String =
        if (raw.any { it == ',' || it == '"' || it == '\n' || it == '\r' }) {
            "\"${raw.replace("\"", "\"\"")}\""
        } else {
            raw
        }

    companion object {
        const val MAGIC_HEADER = "MYORBIT_BACKUP_V1"
        private const val NULL_TOKEN = "<NULL>"
    }
}
