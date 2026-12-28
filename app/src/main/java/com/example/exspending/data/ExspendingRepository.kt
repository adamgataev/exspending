package com.example.exspending.data

import androidx.room.withTransaction
import com.example.exspending.data.entity.AppMetaEntity
import com.example.exspending.data.entity.CategoryEntity
import com.example.exspending.data.entity.TransactionEntity
import com.example.exspending.domain.CategoryColors
import com.example.exspending.domain.CategoryType
import com.example.exspending.domain.SpecialCategories
import com.example.exspending.ui.transactions.TransactionListItem
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOn
import kotlinx.coroutines.flow.map

/**
 * Single entry point for local data. UI observes Flows; mutations recalculate via queries.
 */
class ExspendingRepository(
    private val db: ExspendingDatabase
) {
    private val categoryDao = db.categoryDao()
    private val transactionDao = db.transactionDao()
    private val appMetaDao = db.appMetaDao()

    suspend fun ensureSeeded(): Unit = db.withTransaction {
        if (categoryDao.count() == 0) {
            categoryDao.insertAll(CategorySeed.defaults())
        }
        // Migrate older installs: Beleggingen / Investments are expenses, not transfers.
        categoryDao.updateTypeByName("Beleggingen", CategoryType.EXPENSE.storageValue)
        categoryDao.updateTypeByName("Investments", CategoryType.EXPENSE.storageValue)
        // Rename legacy Dutch opening-balance category.
        if (categoryDao.getByName(SpecialCategories.OPENING_BALANCE) == null) {
            categoryDao.renameByName(
                SpecialCategories.OPENING_BALANCE_LEGACY,
                SpecialCategories.OPENING_BALANCE
            )
        }
        migrateDutchCategoriesToEnglish()
        assignMissingColors()
    }

    /** Covers new categories, upgraded installs and backups from before colors existed. */
    private suspend fun assignMissingColors() {
        CategoryColors.assignMissing(categoryDao.getAll()).forEach { categoryDao.update(it) }
    }

    /** Merge or rename former Dutch default categories into English names. */
    private suspend fun migrateDutchCategoriesToEnglish() {
        val existingNames = categoryDao.getAll().mapTo(HashSet()) { it.name }
        for ((dutch, english) in CategorySeed.dutchToEnglish) {
            if (dutch !in existingNames) continue
            val dutchCat = categoryDao.getByName(dutch) ?: continue
            val englishCat = categoryDao.getByName(english)
            if (englishCat == null) {
                categoryDao.renameByName(dutch, english)
            } else if (dutchCat.id != englishCat.id) {
                deleteCategoryRemapping(dutchCat.id, englishCat.id)
            }
        }
    }

    suspend fun hasNonInitialTransactions(): Boolean = transactionDao.countNonInitial() > 0

    fun observeCategories(): Flow<List<CategoryEntity>> = categoryDao.observeAll()

    suspend fun getCategories(): List<CategoryEntity> = categoryDao.getAll()

    suspend fun getCategory(id: Long): CategoryEntity? = categoryDao.getById(id)

    suspend fun getCategoriesByType(type: CategoryType): List<CategoryEntity> =
        categoryDao.getByType(type.storageValue)

    suspend fun upsertCategory(category: CategoryEntity): Long = db.withTransaction {
        val id = if (category.id == 0L) categoryDao.insert(category) else {
            categoryDao.update(category)
            category.id
        }
        assignMissingColors()
        id
    }

    /** Does nothing when another category already has this color. */
    suspend fun setCategoryColor(id: Long, colorIndex: Int): Unit = db.withTransaction {
        val taken = categoryDao.getAll().any { it.id != id && it.colorIndex == colorIndex }
        if (!taken) categoryDao.updateColor(id, colorIndex)
    }

    suspend fun categoryUsageCount(categoryId: Long): Int =
        transactionDao.countByCategory(categoryId)

    /**
     * Remaps linked transactions, then deletes the old category.
     */
    suspend fun deleteCategoryRemapping(oldId: Long, newId: Long) {
        require(oldId != newId) { "Replacement category must differ" }
        db.withTransaction {
            transactionDao.remapCategory(oldId, newId)
            categoryDao.getById(oldId)?.let { categoryDao.delete(it) }
        }
    }

    suspend fun deleteCategoryIfUnused(categoryId: Long): Boolean {
        if (categoryUsageCount(categoryId) > 0) return false
        categoryDao.getById(categoryId)?.let { categoryDao.delete(it) }
        return true
    }

    fun observeTransactionListItems(): Flow<List<TransactionListItem>> =
        transactionDao.observeWithCategoryDesc()
            .map(TransactionListMapper::map)
            .flowOn(Dispatchers.Default)

    suspend fun getTransaction(id: Long): TransactionEntity? = transactionDao.getById(id)

    suspend fun saveTransaction(entity: TransactionEntity): Long =
        if (entity.id == 0L) transactionDao.insert(entity) else {
            transactionDao.update(entity)
            entity.id
        }

    suspend fun deleteTransaction(id: Long) {
        transactionDao.getById(id)?.let { transactionDao.delete(it) }
    }

    suspend fun upsertInitialBalance(amount: Double, dateTime: String) {
        val existing = transactionDao.getInitialBalance()
        val category = ensureInitialBalanceCategory()
        if (existing == null) {
            transactionDao.insert(
                TransactionEntity(
                    dateTime = dateTime,
                    amount = amount,
                    categoryId = category.id,
                    note = SpecialCategories.OPENING_BALANCE,
                    isInitialBalance = 1
                )
            )
        } else {
            transactionDao.update(
                existing.copy(
                    amount = amount,
                    dateTime = dateTime,
                    categoryId = category.id,
                    note = SpecialCategories.OPENING_BALANCE
                )
            )
        }
    }

    private suspend fun ensureInitialBalanceCategory(): CategoryEntity {
        categoryDao.getByName(SpecialCategories.OPENING_BALANCE)?.let { return it }
        categoryDao.getByName(SpecialCategories.OPENING_BALANCE_LEGACY)?.let { return it }
        val id = categoryDao.insert(
            CategoryEntity(
                name = SpecialCategories.OPENING_BALANCE,
                type = CategoryType.INCOME.storageValue,
                sortOrder = -1
            )
        )
        return categoryDao.getById(id)!!
    }

    // region Excel / bulk access

    suspend fun getAllCategories() = categoryDao.getAll()
    suspend fun getAllTransactions() = transactionDao.getAllAsc()
    suspend fun getAllAppMeta() = appMetaDao.getAll()

    /** Replaces everything in one transaction: observers update once, and a failure rolls back. */
    suspend fun replaceAllData(
        categories: List<CategoryEntity>,
        transactions: List<TransactionEntity>,
        meta: List<AppMetaEntity>
    ) = db.withTransaction {
        // Order matters for FK constraints.
        transactionDao.deleteAll()
        categoryDao.deleteAll()

        if (categories.isNotEmpty()) categoryDao.insertAll(categories)
        if (transactions.isNotEmpty()) transactionDao.insertAll(transactions)
        appMetaDao.deleteAll()
        if (meta.isNotEmpty()) appMetaDao.upsertAll(meta)
    }

    /** Clears only transactions, then inserts [transactions] (categories kept). */
    suspend fun replaceTransactions(transactions: List<TransactionEntity>) = db.withTransaction {
        transactionDao.deleteAll()
        if (transactions.isNotEmpty()) {
            transactionDao.insertAll(transactions)
        }
    }

    suspend fun findOrCreateCategory(name: String, type: CategoryType): CategoryEntity {
        categoryDao.getByName(name)?.let { return it }
        val id = upsertCategory(
            CategoryEntity(
                name = name,
                type = type.storageValue,
                sortOrder = categoryDao.count()
            )
        )
        return categoryDao.getById(id)!!
    }

    // endregion
}
