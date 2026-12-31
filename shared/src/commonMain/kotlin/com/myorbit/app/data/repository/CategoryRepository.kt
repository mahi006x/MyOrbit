package com.myorbit.app.data.repository

import com.myorbit.app.data.model.CategoryItem
import kotlinx.coroutines.flow.Flow

interface CategoryRepository {
    fun observeAllCategories(): Flow<List<CategoryItem>>

    /**
     * Seeds built-in default categories idempotently using stable IDs.
     */
    suspend fun ensureDefaultCategoriesSeeded(timestamp: Long)

    suspend fun getCategoryById(id: String): CategoryItem?

    suspend fun createCategory(category: CategoryItem)

    suspend fun updateCategory(category: CategoryItem)

    /**
     * Deletes a custom category. Default built-in categories cannot be deleted.
     */
    suspend fun deleteCustomCategory(id: String)
}
