package com.example.exspending.data

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.exspending.data.entity.CategoryEntity
import com.example.exspending.data.entity.TransactionEntity
import com.example.exspending.data.excel.ExcelImportExport
import com.example.exspending.domain.CategoryColors
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.dhatim.fastexcel.Workbook
import org.dhatim.fastexcel.reader.CellType
import org.dhatim.fastexcel.reader.ReadableWorkbook
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream

@RunWith(AndroidJUnit4::class)
class ExspendingRepositoryTest {
    private val context = InstrumentationRegistry.getInstrumentation().targetContext
    private val db = Room.inMemoryDatabaseBuilder(context, ExspendingDatabase::class.java).build()
    private val repository = ExspendingRepository(db)

    @After
    fun close() = db.close()

    private suspend fun categoryId(name: String) =
        repository.getCategories().first { it.name == name }.id

    @Test
    fun ensureSeeded_isRepeatable_andMergesDutchCategories() = runBlocking {
        repository.ensureSeeded()
        val seeded = repository.getCategories()
        repository.ensureSeeded()
        assertEquals(seeded, repository.getCategories())

        val dutchId = repository.upsertCategory(CategoryEntity(name = "Huur", type = "expense"))
        val txId = repository.saveTransaction(
            TransactionEntity(dateTime = "2025-01-01 10:00", amount = 5.0, categoryId = dutchId)
        )
        repository.ensureSeeded()
        assertNull(repository.getCategory(dutchId))
        assertEquals(categoryId("Rent"), repository.getTransaction(txId)?.categoryId)
    }

    @Test
    fun backup_roundTrips_andFailedReplaceKeepsExistingData() = runBlocking {
        repository.ensureSeeded()
        val rent = categoryId("Rent")
        repository.upsertInitialBalance(100.0, "2025-01-01 09:00")
        for (note in listOf("x", null)) {
            repository.saveTransaction(
                TransactionEntity(
                    dateTime = "2025-01-01 10:00", amount = 5.5, categoryId = rent, note = note
                )
            )
        }
        suspend fun snapshot() = repository.getAllCategories() to repository.getAllTransactions()
        val before = snapshot()
        val backup = ByteArrayOutputStream().also { ExcelImportExport(repository).exportBackup(it) }

        ReadableWorkbook(ByteArrayInputStream(backup.toByteArray())).use { workbook ->
            val rows = workbook.findSheet("transactions").get().read().drop(1)
            assertEquals(3, rows.size)
            rows.forEach { assertEquals(CellType.NUMBER, it.getCell(2).type) }
        }

        val badTransaction =
            TransactionEntity(dateTime = "2025-01-01 10:00", amount = 1.0, categoryId = 12345)
        val result = runCatching {
            repository.replaceAllData(emptyList(), listOf(badTransaction), emptyList())
        }
        assertTrue(result.isFailure)
        assertEquals(before, snapshot())

        repository.replaceTransactions(emptyList())
        ExcelImportExport(repository).importBackup(ByteArrayInputStream(backup.toByteArray()))
        assertEquals(before, snapshot())
    }

    @Test
    fun importBackup_acceptsOlderFilesWithTemplateSheets() = runBlocking {
        val backup = ByteArrayOutputStream()
        Workbook(backup, "Exspending", "1.0").use { wb ->
            fun sheet(name: String, vararg rows: List<Any?>) {
                val sheet = wb.newWorksheet(name)
                rows.forEachIndexed { r, row ->
                    row.forEachIndexed { c, value ->
                        when (value) {
                            is Number -> sheet.value(r, c, value)
                            is String -> sheet.value(r, c, value)
                        }
                    }
                }
            }
            sheet(
                "categories",
                listOf("id", "name", "type", "sort_order"),
                listOf(7, "Rent", "expense", 0)
            )
            sheet(
                "transactions",
                listOf("id", "date_time", "amount", "category_id", "note", "is_initial_balance"),
                listOf(3, "2025-01-01 10:00", 12.5, 7, null, 0),
                listOf(4, "2025-01-02 10:00", 1234.56, 7, "was 12.50", 0),
                listOf(5, "2025-01-03 10:00", 750, 7, null, 0),
                listOf(6, "2025-01-04 10:00", 0.1, 7, null, 0)
            )
            sheet("templates", listOf("id", "name"), listOf(1, "Monthly"))
            sheet(
                "template_items",
                listOf("id", "template_id", "sort_order", "category_id", "amount", "note"),
                listOf(1, 1, 0, 7, 12.5, "y")
            )
            sheet("app_meta", listOf("key", "value"))
        }

        ExcelImportExport(repository).importBackup(ByteArrayInputStream(backup.toByteArray()))

        assertEquals(
            listOf(
                TransactionEntity(3, "2025-01-01 10:00", 12.5, 7, null, 0),
                TransactionEntity(4, "2025-01-02 10:00", 1234.56, 7, "was 12.50", 0),
                TransactionEntity(5, "2025-01-03 10:00", 750.0, 7, null, 0),
                TransactionEntity(6, "2025-01-04 10:00", 0.1, 7, null, 0)
            ),
            repository.getAllTransactions()
        )
        // Backups from before colors existed get them on import.
        assertEquals(CategoryEntity(7, "Rent", "expense", 0, colorIndex = 0), repository.getCategory(7))
    }

    @Test
    fun colors_areUnique_andChosenOnesSurviveRestartAndBackup() = runBlocking {
        repository.ensureSeeded()
        val seeded = repository.getCategories()
        assertEquals(seeded.size, seeded.mapNotNull { it.colorIndex }.toSet().size)

        repository.setCategoryColor(categoryId("Rent"), 19)
        val custom = CategoryColors.custom(0xABCDEF)
        repository.setCategoryColor(categoryId("Salary"), custom)
        val chosen = repository.getCategories()
        assertEquals(custom, chosen.first { it.name == "Salary" }.colorIndex)
        assertEquals(19, chosen.first { it.name == "Rent" }.colorIndex)
        repository.setCategoryColor(categoryId("Health"), 19)
        repository.ensureSeeded()
        assertEquals(chosen, repository.getCategories())

        val backup = ByteArrayOutputStream().also { ExcelImportExport(repository).exportBackup(it) }
        repository.setCategoryColor(categoryId("Rent"), 18)
        repository.setCategoryColor(categoryId("Salary"), 20)
        ExcelImportExport(repository).importBackup(ByteArrayInputStream(backup.toByteArray()))
        assertEquals(chosen, repository.getCategories())
    }

    /** No destructive fallback here, so a wrong migration fails instead of wiping data. */
    @Test
    fun migrationFrom2_dropsTemplates_addsColors_andKeepsTransactions() {
        val name = "migration-test.db"
        context.deleteDatabase(name)
        context.openOrCreateDatabase(name, 0, null).use { old ->
            listOf(
                "CREATE TABLE categories (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "name TEXT NOT NULL, type TEXT NOT NULL, sort_order INTEGER NOT NULL)",
                "CREATE TABLE transactions (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "date_time TEXT NOT NULL, amount REAL NOT NULL, category_id INTEGER NOT NULL, " +
                    "note TEXT, is_initial_balance INTEGER NOT NULL, FOREIGN KEY(category_id) " +
                    "REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE RESTRICT)",
                "CREATE INDEX index_transactions_category_id ON transactions (category_id)",
                "CREATE INDEX index_transactions_date_time ON transactions (date_time)",
                "CREATE TABLE templates (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, name TEXT NOT NULL)",
                "CREATE TABLE template_items (id INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL, " +
                    "template_id INTEGER NOT NULL, sort_order INTEGER NOT NULL, " +
                    "category_id INTEGER NOT NULL, amount REAL NOT NULL, note TEXT, " +
                    "FOREIGN KEY(template_id) REFERENCES templates(id) ON UPDATE NO ACTION ON DELETE CASCADE, " +
                    "FOREIGN KEY(category_id) REFERENCES categories(id) ON UPDATE NO ACTION ON DELETE RESTRICT)",
                "CREATE TABLE app_meta (`key` TEXT NOT NULL, value TEXT NOT NULL, PRIMARY KEY(`key`))",
                "INSERT INTO categories VALUES (7, 'Rent', 'expense', 0)",
                "INSERT INTO transactions VALUES (3, '2025-01-01 10:00', 12.5, 7, NULL, 0)",
                "INSERT INTO templates VALUES (1, 'Monthly')",
                "INSERT INTO template_items VALUES (1, 1, 0, 7, 12.5, NULL)"
            ).forEach(old::execSQL)
            old.version = 2
        }

        val migrated = Room.databaseBuilder(context, ExspendingDatabase::class.java, name)
            .addMigrations(*ExspendingDatabase.MIGRATIONS)
            .build()
        try {
            runBlocking {
                val upgraded = ExspendingRepository(migrated)
                upgraded.ensureSeeded()
                val item = upgraded.observeTransactionListItems().first().single()
                assertEquals(3L, item.id)
                assertEquals(0, item.categoryColorIndex)
                assertEquals("Rent", item.categoryName)
                assertEquals(-12.5, item.runningBalance, 0.0)
            }
            migrated.openHelper.readableDatabase
                .query("SELECT name FROM sqlite_master WHERE name LIKE 'template%'")
                .use { assertEquals(0, it.count) }
        } finally {
            migrated.close()
            context.deleteDatabase(name)
        }
    }
}
