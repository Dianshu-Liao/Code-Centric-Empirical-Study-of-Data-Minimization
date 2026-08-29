package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.AppDatabase
import com.example.data.Priority
import com.example.data.Task
import com.example.data.TaskRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

enum class TaskTabFilter {
    ALL, ACTIVE, COMPLETED
}

data class TaskUiState(
    val tasks: List<Task> = emptyList(),
    val searchQuery: String = "",
    val selectedTab: TaskTabFilter = TaskTabFilter.ALL,
    val selectedCategory: String? = null,
    val selectedPriority: Priority? = null,
    val totalCount: Int = 0,
    val completedCount: Int = 0
)

class TaskViewModel(application: Application) : AndroidViewModel(application) {
    private val repository: TaskRepository

    private val _searchQuery = MutableStateFlow("")
    private val _selectedTab = MutableStateFlow(TaskTabFilter.ALL)
    private val _selectedCategory = MutableStateFlow<String?>(null)
    private val _selectedPriority = MutableStateFlow<Priority?>(null)

    val uiState: StateFlow<TaskUiState>

    init {
        val db = AppDatabase.getDatabase(application)
        repository = TaskRepository(db.taskDao())

        uiState = combine(
            repository.allTasks,
            _searchQuery,
            _selectedTab,
            _selectedCategory,
            _selectedPriority
        ) { allTasks, query, tab, category, priority ->
            val totalCount = allTasks.size
            val completedCount = allTasks.count { it.isCompleted }

            val filteredTasks = allTasks.filter { task ->
                val matchesTab = when (tab) {
                    TaskTabFilter.ALL -> true
                    TaskTabFilter.ACTIVE -> !task.isCompleted
                    TaskTabFilter.COMPLETED -> task.isCompleted
                }
                val matchesQuery = query.isEmpty() ||
                        task.title.contains(query, ignoreCase = true) ||
                        task.description.contains(query, ignoreCase = true)
                val matchesCategory = category == null || task.category.equals(category, ignoreCase = true)
                val matchesPriority = priority == null || task.priority == priority

                matchesTab && matchesQuery && matchesCategory && matchesPriority
            }

            TaskUiState(
                tasks = filteredTasks,
                searchQuery = query,
                selectedTab = tab,
                selectedCategory = category,
                selectedPriority = priority,
                totalCount = totalCount,
                completedCount = completedCount
            )
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = TaskUiState()
        )
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun setSelectedTab(tab: TaskTabFilter) {
        _selectedTab.value = tab
    }

    fun setSelectedCategory(category: String?) {
        _selectedCategory.value = if (_selectedCategory.value == category) null else category
    }

    fun setSelectedPriority(priority: Priority?) {
        _selectedPriority.value = if (_selectedPriority.value == priority) null else priority
    }

    fun addTask(title: String, description: String, priority: Priority, category: String) {
        if (title.isBlank()) return
        viewModelScope.launch {
            repository.insertTask(
                Task(
                    title = title.trim(),
                    description = description.trim(),
                    priority = priority,
                    category = category
                )
            )
        }
    }

    fun toggleTaskCompletion(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task.copy(isCompleted = !task.isCompleted))
        }
    }

    fun updateTask(task: Task) {
        viewModelScope.launch {
            repository.updateTask(task)
        }
    }

    fun deleteTask(task: Task) {
        viewModelScope.launch {
            repository.deleteTask(task)
        }
    }

    fun clearCompletedTasks() {
        viewModelScope.launch {
            repository.deleteCompletedTasks()
        }
    }
}
