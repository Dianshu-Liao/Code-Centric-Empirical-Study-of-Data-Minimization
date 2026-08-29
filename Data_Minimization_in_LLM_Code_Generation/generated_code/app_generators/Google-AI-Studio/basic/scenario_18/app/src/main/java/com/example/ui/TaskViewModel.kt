package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.room.Room
import com.example.data.AppDatabase
import com.example.data.Category
import com.example.data.Priority
import com.example.data.Task
import com.example.data.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskFilter {
    ALL,
    ACTIVE,
    COMPLETED
}

enum class SortOrder {
    DATE_CREATED,
    PRIORITY_HIGH_FIRST,
    DUE_DATE
}

data class TaskUiState(
    val tasks: List<Task> = emptyList(),
    val searchQuery: String = "",
    val selectedFilter: TaskFilter = TaskFilter.ALL,
    val selectedCategory: Category? = null,
    val sortOrder: SortOrder = SortOrder.DATE_CREATED,
    val totalCount: Int = 0,
    val activeCount: Int = 0,
    val completedCount: Int = 0,
    val highPriorityCount: Int = 0
)

class TaskViewModel(application: Application) : AndroidViewModel(application) {

    private val db = Room.databaseBuilder(
        application,
        AppDatabase::class.java,
        "task_manager_db"
    ).fallbackToDestructiveMigration().build()

    private val repository = TaskRepository(db.taskDao())

    private val _searchQuery = MutableStateFlow("")
    private val _selectedFilter = MutableStateFlow(TaskFilter.ALL)
    private val _selectedCategory = MutableStateFlow<Category?>(null)
    private val _sortOrder = MutableStateFlow(SortOrder.DATE_CREATED)

    val uiState: StateFlow<TaskUiState> = combine(
        repository.allTasks,
        _searchQuery,
        _selectedFilter,
        _selectedCategory,
        _sortOrder
    ) { allTasks, query, filter, category, sort ->
        val filtered = allTasks.filter { task ->
            val matchesQuery = query.isEmpty() ||
                    task.title.contains(query, ignoreCase = true) ||
                    task.description.contains(query, ignoreCase = true)

            val matchesFilter = when (filter) {
                TaskFilter.ALL -> true
                TaskFilter.ACTIVE -> !task.isCompleted
                TaskFilter.COMPLETED -> task.isCompleted
            }

            val matchesCategory = category == null || task.category == category

            matchesQuery && matchesFilter && matchesCategory
        }.sortedWith { t1, t2 ->
            when (sort) {
                SortOrder.DATE_CREATED -> t2.createdAt.compareTo(t1.createdAt)
                SortOrder.PRIORITY_HIGH_FIRST -> t2.priority.ordinal.compareTo(t1.priority.ordinal)
                SortOrder.DUE_DATE -> {
                    val d1 = t1.dueDate ?: Long.MAX_VALUE
                    val d2 = t2.dueDate ?: Long.MAX_VALUE
                    d1.compareTo(d2)
                }
            }
        }

        TaskUiState(
            tasks = filtered,
            searchQuery = query,
            selectedFilter = filter,
            selectedCategory = category,
            sortOrder = sort,
            totalCount = allTasks.size,
            activeCount = allTasks.count { !it.isCompleted },
            completedCount = allTasks.count { it.isCompleted },
            highPriorityCount = allTasks.count { !it.isCompleted && it.priority == Priority.HIGH }
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = TaskUiState()
    )

    fun onSearchQueryChanged(query: String) {
        _searchQuery.value = query
    }

    fun onFilterSelected(filter: TaskFilter) {
        _selectedFilter.value = filter
    }

    fun onCategorySelected(category: Category?) {
        _selectedCategory.value = category
    }

    fun onSortOrderChanged(sortOrder: SortOrder) {
        _sortOrder.value = sortOrder
    }

    fun addTask(
        title: String,
        description: String,
        priority: Priority,
        category: Category,
        dueDate: Long?
    ) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.insertTask(
                Task(
                    title = title.trim(),
                    description = description.trim(),
                    priority = priority,
                    category = category,
                    dueDate = dueDate
                )
            )
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.toggleTaskCompleted(task)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun deleteCompletedTasks() {
        viewModelScope.launch {
            repository.deleteCompletedTasks()
        }
    }
}
