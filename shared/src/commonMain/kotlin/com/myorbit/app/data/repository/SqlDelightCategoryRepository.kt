package com.myorbit.app.data.repository

import app.cash.sqldelight.coroutines.asFlow
import app.cash.sqldelight.coroutines.mapToList
import com.myorbit.app.data.model.CategoryItem
import com.myorbit.app.data.model.DefaultCategories
import com.myorbit.app.db.Category
import com.myorbit.app.db.MyOrbitDatabase
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext

class SqlDelightCategoryRepository(
    private val database: MyOrbitDatabase,
    private val ioDispatcher: CoroutineDispatcher = Dispatchers.IO,
) : CategoryRepository {

    private val queries = database.categoryQueries

    override fun observeAllCategories(): Flow<List<CategoryItem>> =
        queries.selectAllCategories()
            .asFlow()
            .mapToList(ioDispatcher)
            .map { rows -> rows.map { it.toDomain() } }

    override suspend fun ensureDefaultCategoriesSeeded(timestamp: Long): Unit =
        withContext(ioDispatcher) {
            database.transaction {
                for (defaultCategory in DefaultCategories.entries) {
                    queries.insertCategoryOrIgnore(
                        id = defaultCategory.id,
                        name = defaultCategory.name,
                        icon_key = defaultCategory.iconKey,
                        color_hex = defaultCategory.colorHex,
                        is_default = 1L,
                        sort_order = defaultCategory.sortOrder.toLong(),
                        created_at = timestamp,
                        updated_at = timestamp,
                    )
                }
            }
        }

    override suspend fun getCategoryById(id: String): CategoryItem? = withContext(ioDispatcher) {
        queries.selectCategoryById(id).executeAsOneOrNull()?.toDomain()
    }

    override suspend fun createCategory(category: CategoryItem): Unit = withContext(ioDispatcher) {
        val cleanName = category.name.trim()
        require(category.id.isNotBlank()) { "Category id must not be blank." }
        require(cleanName.isNotEmpty()) { "Category name is required." }

        val existing = queries.selectAllCategories().executeAsList()
        require(existing.none { it.name.equals(cleanName, ignoreCase = true) }) {
            "A category named '$cleanName' already exists."
        }

        val nextSortOrder = existing.count { it.is_default == 0L }
        queries.insertCategory(
            id = category.id,
            name = cleanName,
            icon_key = category.iconKey,
            color_hex = category.colorHex,
            is_default = 0L,
            sort_order = nextSortOrder.toLong(),
            created_at = category.createdAt,
            updated_at = category.updatedAt,
        )
    }

    override suspend fun updateCategory(category: CategoryItem): Unit = withContext(ioDispatcher) {
        val cleanName = category.name.trim()
        require(cleanName.isNotEmpty()) { "Category name is required." }

        val target = queries.selectCategoryById(category.id).executeAsOneOrNull()
            ?: throw IllegalArgumentException("Category '${category.id}' not found.")

        val all = queries.selectAllCategories().executeAsList()
        require(all.none { it.id != target.id && it.name.equals(cleanName, ignoreCase = true) }) {
            "A category named '$cleanName' already exists."
        }

        queries.updateCategory(
            name = cleanName,
            icon_key = category.iconKey,
            color_hex = category.colorHex,
            updated_at = category.updatedAt,
            id = target.id,
        )
    }

    override suspend fun deleteCustomCategory(id: String): Unit = withContext(ioDispatcher) {
        val now = 0L
        database.transaction {
            val target = queries.selectCategoryById(id).executeAsOneOrNull()
            if (target != null && target.is_default == 0L) {
                database.habitQueries.reassignHabitCategory(
                    category_id = "default-other",
                    category = "Other",
                    updated_at = now,
                    category_id_ = id,
                )
                database.taskQueries.reassignTaskCategory(
                    category_id = "default-other",
                    category = "Other",
                    updated_at = now,
                    category_id_ = id,
                )
                queries.deleteCategoryById(id)
            }
        }
    }

    private fun Category.toDomain(): CategoryItem = CategoryItem(
        id = id,
        name = name,
        iconKey = icon_key,
        colorHex = color_hex,
        isDefault = is_default != 0L,
        sortOrder = sort_order.toInt(),
        createdAt = created_at,
        updatedAt = updated_at,
    )
}
