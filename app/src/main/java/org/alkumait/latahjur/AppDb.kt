package org.alkumait.latahjur

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import android.database.sqlite.SQLiteOpenHelper
import java.security.MessageDigest

data class ReaderRow(
    val id: Long,
    val name: String,
    val phone: String,
    val active: Boolean,
    val email: String = ""
)

data class AssignmentRow(
    val id: Long,
    val date: String,
    val pageOne: Int,
    val readerOneId: Long,
    val readerOneName: String,
    val pageTwo: Int,
    val readerTwoId: Long,
    val readerTwoName: String,
    val doneOne: Boolean,
    val doneTwo: Boolean
)

data class AppStats(
    val assignments: Int,
    val completedPages: Int,
    val totalPages: Int,
    val activeReaders: Int
)

data class RamadanDayRow(
    val dayNumber: Int,
    val weekday: String,
    val reader1Name: String,
    val reader1Pages: String,
    val reader2Name: String,
    val reader2Pages: String,
    val reader3Name: String,
    val reader3Pages: String,
    val reader4Name: String,
    val reader4Pages: String
)

class AppDb(context: Context) : SQLiteOpenHelper(context, "la_tahjur.db", null, 3) {
    override fun onCreate(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE readers(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                name TEXT NOT NULL COLLATE NOCASE UNIQUE,
                email TEXT NOT NULL DEFAULT '',
                phone TEXT NOT NULL DEFAULT '',
                pin_hash TEXT NOT NULL,
                active INTEGER NOT NULL DEFAULT 1,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""".trimIndent()
        )
        db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_readers_email ON readers(email) WHERE email <> ''")
        db.execSQL(
            """CREATE TABLE khatmas(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                title TEXT NOT NULL,
                start_date TEXT NOT NULL DEFAULT '',
                end_date TEXT NOT NULL DEFAULT '',
                start_page INTEGER NOT NULL DEFAULT 1,
                end_page INTEGER NOT NULL DEFAULT 604,
                status TEXT NOT NULL DEFAULT 'active'
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE assignments(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                khatma_id INTEGER NOT NULL DEFAULT 1,
                reading_date TEXT NOT NULL,
                page_one INTEGER NOT NULL,
                reader_one_id INTEGER NOT NULL,
                page_two INTEGER NOT NULL,
                reader_two_id INTEGER NOT NULL,
                done_one INTEGER NOT NULL DEFAULT 0,
                done_two INTEGER NOT NULL DEFAULT 0,
                done_one_at TEXT,
                done_two_at TEXT,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE app_settings(
                setting_key TEXT PRIMARY KEY,
                setting_value TEXT NOT NULL
            )""".trimIndent()
        )
        db.execSQL(
            """CREATE TABLE audit_log(
                id INTEGER PRIMARY KEY AUTOINCREMENT,
                action TEXT NOT NULL,
                details TEXT NOT NULL,
                created_at TEXT NOT NULL DEFAULT CURRENT_TIMESTAMP
            )""".trimIndent()
        )
        db.execSQL("INSERT INTO khatmas(title, start_page, end_page) VALUES('الختمة الأولى', 1, 604)")
        createRamadanDaysTable(db)
    }

    override fun onUpgrade(db: SQLiteDatabase, oldVersion: Int, newVersion: Int) {
        // Additive migration: keep all existing readers and reading assignments.
        if (oldVersion < 2) {
            db.execSQL("ALTER TABLE readers ADD COLUMN email TEXT NOT NULL DEFAULT ''")
            db.execSQL("CREATE UNIQUE INDEX IF NOT EXISTS idx_readers_email ON readers(email) WHERE email <> ''")
        }
        if (oldVersion < 3) createRamadanDaysTable(db)
    }


    private fun createRamadanDaysTable(db: SQLiteDatabase) {
        db.execSQL(
            """CREATE TABLE IF NOT EXISTS ramadan_days(
                day_no INTEGER PRIMARY KEY,
                weekday TEXT NOT NULL DEFAULT '',
                reader1_name TEXT NOT NULL DEFAULT '',
                reader1_pages TEXT NOT NULL DEFAULT '',
                reader2_name TEXT NOT NULL DEFAULT '',
                reader2_pages TEXT NOT NULL DEFAULT '',
                reader3_name TEXT NOT NULL DEFAULT '',
                reader3_pages TEXT NOT NULL DEFAULT '',
                reader4_name TEXT NOT NULL DEFAULT '',
                reader4_pages TEXT NOT NULL DEFAULT ''
            )""".trimIndent()
        )
        for (day in 1..29) {
            val values = ContentValues().apply { put("day_no", day) }
            db.insertWithOnConflict("ramadan_days", null, values, SQLiteDatabase.CONFLICT_IGNORE)
        }
    }

    fun getRamadanDays(): List<RamadanDayRow> {
        val result = mutableListOf<RamadanDayRow>()
        readableDatabase.rawQuery(
            "SELECT day_no,weekday,reader1_name,reader1_pages,reader2_name,reader2_pages,reader3_name,reader3_pages,reader4_name,reader4_pages FROM ramadan_days ORDER BY day_no",
            null
        ).use { c ->
            while (c.moveToNext()) {
                result += RamadanDayRow(
                    c.getInt(0), c.getString(1),
                    c.getString(2), c.getString(3),
                    c.getString(4), c.getString(5),
                    c.getString(6), c.getString(7),
                    c.getString(8), c.getString(9)
                )
            }
        }
        return result
    }

    fun updateRamadanField(dayNumber: Int, field: String, value: String) {
        require(dayNumber in 1..29) { "رقم اليوم يجب أن يكون بين ١ و٢٩" }
        val allowedFields = setOf(
            "weekday",
            "reader1_name", "reader1_pages",
            "reader2_name", "reader2_pages",
            "reader3_name", "reader3_pages",
            "reader4_name", "reader4_pages"
        )
        require(field in allowedFields) { "حقل غير صالح" }
        val values = ContentValues().apply { put(field, value.take(120)) }
        writableDatabase.update("ramadan_days", values, "day_no=?", arrayOf(dayNumber.toString()))
    }

    private fun hashPin(pin: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(pin.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }

    fun hasAdminPin(): Boolean {
        readableDatabase.rawQuery(
            "SELECT setting_value FROM app_settings WHERE setting_key='admin_pin_hash'",
            null
        ).use { return it.moveToFirst() }
    }

    fun setAdminPin(pin: String) {
        require(pin.length >= 4) { "يجب أن يتكون الرمز من أربعة أرقام على الأقل" }
        val values = ContentValues().apply {
            put("setting_key", "admin_pin_hash")
            put("setting_value", hashPin(pin))
        }
        writableDatabase.insertWithOnConflict("app_settings", null, values, SQLiteDatabase.CONFLICT_REPLACE)
        log("إعداد المسؤول", "تم إنشاء رمز دخول المسؤول")
    }

    fun verifyAdminPin(pin: String): Boolean {
        readableDatabase.rawQuery(
            "SELECT setting_value FROM app_settings WHERE setting_key='admin_pin_hash'",
            null
        ).use { cursor ->
            return cursor.moveToFirst() && cursor.getString(0) == hashPin(pin)
        }
    }

    private fun normalizedArabicTripleName(rawName: String): String {
        val clean = rawName.trim().replace(Regex("\\s+"), " ")
        val arabicWord = Regex("[\\u0621-\\u064A\\u064B-\\u065F\\u0670\\u0640]+")
        val parts = clean.split(" ")
        require(parts.size == 3 && parts.all { arabicWord.matches(it) }) {
            "اكتب الاسم الثلاثي من ثلاث كلمات باللغة العربية فقط، مثل: محمد حسين علي"
        }
        return clean
    }

    private fun normalizedEmail(rawEmail: String): String {
        val clean = rawEmail.trim().lowercase(java.util.Locale.ROOT)
        require(Regex("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$").matches(clean)) {
            "أدخل بريداً إلكترونياً صحيحاً"
        }
        return clean
    }

    private fun validateReaderPin(pin: String) {
        require(pin.length in 4..8 && pin.all(Char::isDigit)) {
            "رمز الدخول يجب أن يتكون من 4 إلى 8 أرقام"
        }
    }

    fun addReader(email: String, name: String, phone: String, pin: String) {
        val cleanName = normalizedArabicTripleName(name)
        val cleanEmail = normalizedEmail(email)
        validateReaderPin(pin)
        val values = ContentValues().apply {
            put("name", cleanName)
            put("email", cleanEmail)
            put("phone", phone.trim())
            put("pin_hash", hashPin(pin))
            put("active", 1)
        }
        val result = writableDatabase.insert("readers", null, values)
        if (result == -1L) throw IllegalArgumentException("البريد الإلكتروني أو الاسم مسجل مسبقاً")
        log("إضافة قارئ", cleanName)
    }

    fun registerReader(email: String, name: String, pin: String): Long {
        val cleanName = normalizedArabicTripleName(name)
        val cleanEmail = normalizedEmail(email)
        validateReaderPin(pin)

        readableDatabase.rawQuery(
            "SELECT id FROM readers WHERE email=? COLLATE NOCASE",
            arrayOf(cleanEmail)
        ).use { if (it.moveToFirst()) throw IllegalArgumentException("هذا البريد الإلكتروني مسجل مسبقاً") }

        var legacyId: Long? = null
        var legacyEmail = ""
        var legacyActive = false
        readableDatabase.rawQuery(
            "SELECT id,email,active FROM readers WHERE name=? COLLATE NOCASE",
            arrayOf(cleanName)
        ).use { c ->
            if (c.moveToFirst()) {
                legacyId = c.getLong(0)
                legacyEmail = c.getString(1)
                legacyActive = c.getInt(2) == 1
            }
        }
        if (legacyId != null) {
            require(legacyEmail.isBlank()) { "هذا الاسم مسجل بحساب آخر؛ تواصل مع المسؤول" }
            require(legacyActive) { "هذا الحساب موقوف من المسؤول؛ راجعه لإعادة تفعيله" }
            val values = ContentValues().apply {
                put("email", cleanEmail)
                put("pin_hash", hashPin(pin))
            }
            writableDatabase.update("readers", values, "id=?", arrayOf(legacyId.toString()))
            log("تفعيل حساب قارئ", cleanName)
            return legacyId!!
        }

        val values = ContentValues().apply {
            put("name", cleanName)
            put("email", cleanEmail)
            put("phone", "")
            put("pin_hash", hashPin(pin))
            put("active", 1)
        }
        val id = writableDatabase.insert("readers", null, values)
        if (id == -1L) throw IllegalArgumentException("تعذر إنشاء الحساب؛ تحقق من البريد والاسم")
        log("تسجيل قارئ جديد", cleanName)
        return id
    }

    fun getReaders(activeOnly: Boolean = false): List<ReaderRow> {
        val result = mutableListOf<ReaderRow>()
        val where = if (activeOnly) " WHERE active=1" else ""
        readableDatabase.rawQuery(
            "SELECT id,name,phone,active,email FROM readers$where ORDER BY name COLLATE NOCASE",
            null
        ).use { c ->
            while (c.moveToNext()) {
                result += ReaderRow(c.getLong(0), c.getString(1), c.getString(2), c.getInt(3) == 1, c.getString(4))
            }
        }
        return result
    }

    fun authenticateReader(email: String, pin: String): ReaderRow? {
        val cleanEmail = email.trim().lowercase(java.util.Locale.ROOT)
        readableDatabase.rawQuery(
            "SELECT id,name,phone,active,pin_hash,email FROM readers WHERE email=? COLLATE NOCASE",
            arrayOf(cleanEmail)
        ).use { c ->
            if (!c.moveToFirst()) return null
            if (c.getInt(3) != 1 || c.getString(4) != hashPin(pin)) return null
            return ReaderRow(c.getLong(0), c.getString(1), c.getString(2), true, c.getString(5))
        }
    }

    fun setReaderActive(readerId: Long, active: Boolean) {
        val values = ContentValues().apply { put("active", if (active) 1 else 0) }
        writableDatabase.update("readers", values, "id=?", arrayOf(readerId.toString()))
        log(if (active) "تفعيل قارئ" else "إيقاف قارئ", readerId.toString())
    }

    fun addAssignment(date: String, pageOne: Int, readerOneId: Long, pageTwo: Int, readerTwoId: Long) {
        require(date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "اكتب التاريخ بصيغة YYYY-MM-DD" }
        require(pageOne in 1..604 && pageTwo in 1..604) { "رقم الصفحة يجب أن يكون بين 1 و604" }
        require(pageOne != pageTwo) { "لا يمكن تكليف القارئين بالصفحة نفسها" }
        require(readerOneId != readerTwoId) { "اختر قارئين مختلفين لهذا اليوم" }
        val db = writableDatabase
        db.rawQuery(
            "SELECT id FROM assignments WHERE page_one IN (?,?) OR page_two IN (?,?)",
            arrayOf(pageOne.toString(), pageTwo.toString(), pageOne.toString(), pageTwo.toString())
        ).use { if (it.moveToFirst()) throw IllegalArgumentException("إحدى الصفحتين موزعة مسبقاً في هذه الختمة") }
        val values = ContentValues().apply {
            put("khatma_id", 1)
            put("reading_date", date)
            put("page_one", pageOne)
            put("reader_one_id", readerOneId)
            put("page_two", pageTwo)
            put("reader_two_id", readerTwoId)
        }
        val id = db.insert("assignments", null, values)
        if (id == -1L) throw IllegalStateException("تعذر حفظ التكليف")
        log("إضافة تكليف", "$date: $pageOne و$pageTwo")
    }

    fun updateAssignment(
        assignmentId: Long,
        date: String,
        pageOne: Int,
        readerOneId: Long,
        pageTwo: Int,
        readerTwoId: Long
    ) {
        require(date.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "اكتب التاريخ بصيغة YYYY-MM-DD" }
        require(pageOne in 1..604 && pageTwo in 1..604) { "رقم الصفحة يجب أن يكون بين 1 و604" }
        require(pageOne != pageTwo && readerOneId != readerTwoId) { "اختر صفحتين وقارئين مختلفين" }
        writableDatabase.rawQuery(
            "SELECT id FROM assignments WHERE (page_one IN (?,?) OR page_two IN (?,?)) AND id<>?",
            arrayOf(pageOne.toString(), pageTwo.toString(), pageOne.toString(), pageTwo.toString(), assignmentId.toString())
        ).use { if (it.moveToFirst()) throw IllegalArgumentException("إحدى الصفحتين مستخدمة في تكليف آخر") }
        val values = ContentValues().apply {
            put("reading_date", date)
            put("page_one", pageOne)
            put("reader_one_id", readerOneId)
            put("page_two", pageTwo)
            put("reader_two_id", readerTwoId)
        }
        writableDatabase.update("assignments", values, "id=?", arrayOf(assignmentId.toString()))
        log("تعديل تكليف", "$date: $pageOne و$pageTwo")
    }

    fun addAutoAssignments(startDate: String, startPage: Int, endPage: Int, readers: List<ReaderRow>): Int {
        require(startDate.matches(Regex("\\d{4}-\\d{2}-\\d{2}"))) { "اكتب التاريخ بصيغة YYYY-MM-DD" }
        require(startPage in 1..604 && endPage in startPage..604) { "نطاق الصفحات غير صحيح" }
        require((endPage - startPage + 1) % 2 == 0) { "يجب أن يكون عدد الصفحات زوجياً لتوزيع صفحتين يومياً" }
        require(readers.size >= 2) { "يلزم قارئان نشطان على الأقل" }
        val parser = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).apply { isLenient = false }
        val firstDate = parser.parse(startDate) ?: throw IllegalArgumentException("التاريخ غير صحيح")
        val calendar = java.util.Calendar.getInstance().apply { time = firstDate }
        val db = writableDatabase
        var page = startPage
        var dayIndex = 0
        var days = 0
        db.beginTransaction()
        try {
            while (page <= endPage) {
                val nextPage = page + 1
                db.rawQuery(
                    "SELECT id FROM assignments WHERE page_one IN (?,?) OR page_two IN (?,?)",
                    arrayOf(page.toString(), nextPage.toString(), page.toString(), nextPage.toString())
                ).use { if (it.moveToFirst()) throw IllegalArgumentException("الصفحة " + page + " أو " + nextPage + " موزعة مسبقاً") }
                val firstReader = readers[(dayIndex * 2) % readers.size]
                val secondReader = readers[(dayIndex * 2 + 1) % readers.size]
                val values = ContentValues().apply {
                    put("khatma_id", 1)
                    put("reading_date", parser.format(calendar.time))
                    put("page_one", page)
                    put("reader_one_id", firstReader.id)
                    put("page_two", nextPage)
                    put("reader_two_id", secondReader.id)
                }
                if (db.insert("assignments", null, values) == -1L) throw IllegalStateException("تعذر حفظ التوزيع")
                calendar.add(java.util.Calendar.DAY_OF_MONTH, 1)
                page += 2
                dayIndex++
                days++
            }
            db.setTransactionSuccessful()
        } finally {
            db.endTransaction()
        }
        log("توزيع تلقائي", "من الصفحة " + startPage + " إلى " + endPage + " خلال " + days + " يوماً")
        return days
    }

    fun getAssignments(readerId: Long? = null): List<AssignmentRow> {
        val result = mutableListOf<AssignmentRow>()
        val filter = if (readerId == null) "" else "WHERE a.reader_one_id=? OR a.reader_two_id=?"
        val args = if (readerId == null) null else arrayOf(readerId.toString(), readerId.toString())
        val sql = """
            SELECT a.id,a.reading_date,a.page_one,a.reader_one_id,r1.name,
                   a.page_two,a.reader_two_id,r2.name,a.done_one,a.done_two
            FROM assignments a
            JOIN readers r1 ON r1.id=a.reader_one_id
            JOIN readers r2 ON r2.id=a.reader_two_id
            $filter
            ORDER BY a.reading_date DESC,a.id DESC
        """.trimIndent()
        readableDatabase.rawQuery(sql, args).use { c ->
            while (c.moveToNext()) {
                result += AssignmentRow(
                    c.getLong(0), c.getString(1), c.getInt(2), c.getLong(3), c.getString(4),
                    c.getInt(5), c.getLong(6), c.getString(7), c.getInt(8) == 1, c.getInt(9) == 1
                )
            }
        }
        return result
    }

    fun markDone(assignmentId: Long, slot: Int) {
        require(slot == 1 || slot == 2)
        val column = if (slot == 1) "done_one" else "done_two"
        val timeColumn = if (slot == 1) "done_one_at" else "done_two_at"
        writableDatabase.execSQL(
            "UPDATE assignments SET $column=1,$timeColumn=CURRENT_TIMESTAMP WHERE id=?",
            arrayOf(assignmentId)
        )
        log("تأكيد قراءة", "التكليف $assignmentId، الصفحة رقم $slot")
    }

    fun getStats(): AppStats {
        var assignmentCount = 0
        var complete = 0
        var total = 0
        readableDatabase.rawQuery(
            "SELECT COUNT(*),COALESCE(SUM(done_one+done_two),0),COALESCE(COUNT(*)*2,0) FROM assignments",
            null
        ).use { if (it.moveToFirst()) {
            assignmentCount = it.getInt(0)
            complete = it.getInt(1)
            total = it.getInt(2)
        } }
        val readers = getReaders(activeOnly = true).size
        return AppStats(assignmentCount, complete, total, readers)
    }

    fun clearAllDataForTestingOnly() {
        // Intentionally not exposed in the app UI.
    }

    private fun log(action: String, details: String) {
        val values = ContentValues().apply {
            put("action", action)
            put("details", details)
        }
        writableDatabase.insert("audit_log", null, values)
    }
}
