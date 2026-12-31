package com.myorbit.app.ui.categories

import com.myorbit.app.data.model.CategoryItem
import com.myorbit.app.data.model.CategoryVisuals
import com.myorbit.app.data.model.Habit
import com.myorbit.app.data.model.TaskItem
import com.myorbit.app.data.repository.CategoryRepository
import com.myorbit.app.data.repository.HabitRepository
import com.myorbit.app.data.repository.TaskRepository
import com.myorbit.app.ui.habits.model.HabitMessageType
import com.myorbit.app.ui.habits.model.HabitUiMessage
import com.myorbit.app.util.currentTimeMillis
import com.myorbit.app.util.generateId
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class CategoryWithEntries(
    val category: CategoryItem,
    val habits: List<Habit>,
    val tasks: List<TaskItem>,
) {
    val id: String get() = category.id
    val name: String get() = category.name
    val entryCount: Int get() = habits.size + tasks.size
}

data class CategoryFormState(
    val isVisible: Boolean = false,
    val isSaving: Boolean = false,
    val editingCategoryId: String? = null,
    val name: String = "",
    val iconKey: String = CategoryVisuals.iconOptions.first().first,
    val colorHex: String = CategoryVisuals.colorOptions[2], // #E91E63
    val nameError: String? = null,
    val submitError: String? = null,
) {
    val isEditing: Boolean get() = editingCategoryId != null
}

data class CategoriesUiState(
    val isLoading: Boolean = true,
    val customCategories: List<CategoryWithEntries> = emptyList(),
    val defaultCategories: List<CategoryWithEntries> = emptyList(),
    val selectedCategoryId: String? = null,
    val formState: CategoryFormState = CategoryFormState(),
    val showInfoDialog: Boolean = false,
    val errorMessage: String? = null,
    val message: HabitUiMessage? = null,
) {
    val selectedCategory: CategoryWithEntries?
        get() = selectedCategoryId?.let { id ->
            customCategories.firstOrNull { it.id == id }
                ?: defaultCategories.firstOrNull { it.id == id }
        }
}

class CategoryViewModel(
    private val categoryRepository: CategoryRepository,
    private val habitRepository: HabitRepository,
    private val taskRepository: TaskRepository,
    coroutineScope: CoroutineScope? = null,
    dispatcher: CoroutineDispatcher = Dispatchers.Main.immediate,
    private val nowMillisProvider: () -> Long = { currentTimeMillis() },
    private val idProvider: () -> String = { generateId() },
) {
    private val ownsScope: Boolean = coroutineScope == null
    private val scope: CoroutineScope = coroutineScope ?: CoroutineScope(SupervisorJob() + dispatcher)

    private val _uiState = MutableStateFlow(CategoriesUiState())
    val uiState: StateFlow<CategoriesUiState> = _uiState.asStateFlow()

    private var observeJob: Job? = null
    private var nextMessageId = 1L

    init {
        startObserving()
    }

    fun selectCategory(categoryId: String) {
        _uiState.update { it.copy(selectedCategoryId = categoryId) }
    }

    fun closeCategoryDetail() {
        _uiState.update { it.copy(selectedCategoryId = null) }
    }

    fun openInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = true) }
    }

    fun dismissInfoDialog() {
        _uiState.update { it.copy(showInfoDialog = false) }
    }

    fun dismissMessage() {
        _uiState.update { it.copy(message = null) }
    }

    fun openNewCategoryDialog() {
        _uiState.update { it.copy(formState = CategoryFormState(isVisible = true)) }
    }

    fun openEditCategoryDialog(category: CategoryItem) {
        if (category.isDefault) return
        _uiState.update {
            it.copy(
                formState = CategoryFormState(
                    isVisible = true,
                    editingCategoryId = category.id,
                    name = category.name,
                    iconKey = category.iconKey,
                    colorHex = category.colorHex,
                ),
            )
        }
    }

    fun dismissFormDialog() {
        if (_uiState.value.formState.isSaving) return
        _uiState.update { it.copy(formState = CategoryFormState()) }
    }

    fun updateFormName(value: String) {
        _uiState.update { current ->
            val form = current.formState
            if (!form.isVisible || form.isSaving) current
            else current.copy(formState = form.copy(name = value, nameError = null, submitError = null))
        }
    }

    fun updateFormIcon(iconKey: String) {
        _uiState.update { current ->
            val form = current.formState
            if (!form.isVisible || form.isSaving) current
            else current.copy(formState = form.copy(iconKey = iconKey, submitError = null))
        }
    }

    fun updateFormColor(colorHex: String) {
        _uiState.update { current ->
            val form = current.formState
            if (!form.isVisible || form.isSaving) current
            else current.copy(formState = form.copy(colorHex = colorHex, submitError = null))
        }
    }

    fun saveForm() {
        val form = _uiState.value.formState
        if (!form.isVisible || form.isSaving) return

        val cleanName = form.name.trim()
        if (cleanName.isEmpty()) {
            _uiState.update {
                it.copy(formState = form.copy(nameError = "Category name is required."))
            }
            return
        }

        val allExisting = (_uiState.value.customCategories + _uiState.value.defaultCategories).map { it.category }
        val isDuplicate = allExisting.any {
            it.id != form.editingCategoryId && it.name.equals(cleanName, ignoreCase = true)
        }
        if (isDuplicate) {
            _uiState.update {
                it.copy(formState = form.copy(nameError = "A category named '$cleanName' already exists."))
            }
            return
        }

        _uiState.update { it.copy(formState = form.copy(isSaving = true, submitError = null)) }

        scope.launch {
            try {
                val now = nowMillisProvider()
                val editingId = form.editingCategoryId
                if (editingId == null) {
                    categoryRepository.createCategory(
                        CategoryItem(
                            id = "custom-${idProvider()}",
                            name = cleanName,
                            iconKey = form.iconKey,
                            colorHex = form.colorHex,
                            isDefault = false,
                            createdAt = now,
                            updatedAt = now,
                        ),
                    )
                    _uiState.update { it.copy(formState = CategoryFormState()) }
                    emitMessage("Category created.", HabitMessageType.SUCCESS)
                } else {
                    val existing = categoryRepository.getCategoryById(editingId)
                        ?: throw IllegalStateException("Category no longer exists.")
                    categoryRepository.updateCategory(
                        existing.copy(
                            name = cleanName,
                            iconKey = form.iconKey,
                            colorHex = form.colorHex,
                            updatedAt = now,
                        ),
                    )
                    _uiState.update { it.copy(formState = CategoryFormState()) }
                    emitMessage("Category updated.", HabitMessageType.SUCCESS)
                }
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(
                        formState = it.formState.copy(
                            isSaving = false,
                            submitError = error.message ?: "Failed to save category.",
                        ),
                    )
                }
            }
        }
    }

    fun deleteCategory(category: CategoryItem) {
        if (category.isDefault) return
        scope.launch {
            try {
                categoryRepository.deleteCustomCategory(category.id)
                _uiState.update { current ->
                    current.copy(
                        selectedCategoryId = if (current.selectedCategoryId == category.id) null else current.selectedCategoryId,
                        formState = if (current.formState.editingCategoryId == category.id) CategoryFormState() else current.formState,
                    )
                }
                emitMessage("Category deleted.", HabitMessageType.SUCCESS)
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                emitMessage(error.message ?: "Failed to delete category.", HabitMessageType.ERROR)
            }
        }
    }

    fun clear() {
        observeJob?.cancel()
        observeJob = null
        if (ownsScope) {
            scope.cancel()
        }
    }

    private fun startObserving() {
        observeJob?.cancel()
        observeJob = scope.launch {
            try {
                categoryRepository.ensureDefaultCategoriesSeeded(nowMillisProvider())
            } catch (error: CancellationException) {
                throw error
            } catch (error: Throwable) {
                _uiState.update {
                    it.copy(isLoading = false, errorMessage = error.message ?: "Failed to initialize categories.")
                }
                return@launch
            }

            combine(
                categoryRepository.observeAllCategories(),
                habitRepository.observeAllHabits(),
                taskRepository.observeAllTasks(),
            ) { categories, habits, tasks ->
                val enriched = categories.map { category ->
                    val matchingHabits = habits.filter { habitMatchesCategory(it, category) }
                    val matchingTasks = tasks.filter { taskMatchesCategory(it, category) }
                    CategoryWithEntries(
                        category = category,
                        habits = matchingHabits,
                        tasks = matchingTasks,
                    )
                }
                enriched.partition { !it.category.isDefault }
            }
                .catch { error ->
                    if (error is CancellationException) throw error
                    _uiState.update {
                        it.copy(isLoading = false, errorMessage = error.message ?: "Failed to load categories.")
                    }
                }
                .collect { (custom, defaults) ->
                    _uiState.update { current ->
                        current.copy(
                            isLoading = false,
                            customCategories = custom,
                            defaultCategories = defaults,
                            errorMessage = null,
                        )
                    }
                }
        }
    }

    private fun habitMatchesCategory(habit: Habit, category: CategoryItem): Boolean {
        val habitCatId = habit.categoryId?.takeIf { it.isNotBlank() }
        if (habitCatId != null) {
            return habitCatId == category.id
        }
        val catName = category.name.trim()
        val habitCat = habit.category.trim()
        if (habitCat.equals(catName, ignoreCase = true)) return true
        // Default "Other" collects legacy habits saved under generic "General".
        if (category.id == "default-other" && habitCat.equals("General", ignoreCase = true)) return true
        return false
    }

    private fun taskMatchesCategory(task: TaskItem, category: CategoryItem): Boolean {
        val taskCatId = task.categoryId?.takeIf { it.isNotBlank() }
        if (taskCatId != null) {
            return taskCatId == category.id
        }
        val catName = category.name.trim()
        val taskCat = task.category.trim()
        if (taskCat.equals(catName, ignoreCase = true)) return true
        // Default "Other" collects legacy tasks saved under generic "General".
        if (category.id == "default-other" && taskCat.equals("General", ignoreCase = true)) return true
        return false
    }

    private fun emitMessage(text: String, type: HabitMessageType) {
        _uiState.update { current ->
            current.copy(message = HabitUiMessage(id = nextMessageId++, text = text, type = type))
        }
    }
}
