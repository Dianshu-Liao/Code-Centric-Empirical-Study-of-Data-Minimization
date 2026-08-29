package com.example.ui

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.DiaryDatabase
import com.example.data.DiaryEntry
import com.example.data.DiaryRepository
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class MoodOption(
    val name: String,
    val emoji: String
)

val AVAILABLE_MOODS = listOf(
    MoodOption("Happy", "😊"),
    MoodOption("Calm", "🌿"),
    MoodOption("Reflective", "💭"),
    MoodOption("Grateful", "🙏"),
    MoodOption("Energetic", "⚡"),
    MoodOption("Anxious", "🌧️")
)

class DiaryViewModel(application: Application) : AndroidViewModel(application) {

    private val repository: DiaryRepository

    val searchQuery = MutableStateFlow("")
    val selectedMoodFilter = MutableStateFlow<String?>(null) // null = All, or "Favorite", or mood name

    private val allEntriesFlow: StateFlow<List<DiaryEntry>>

    val filteredEntries: StateFlow<List<DiaryEntry>>

    // Editor state
    val isEditorOpen = MutableStateFlow(false)
    val editingEntryId = MutableStateFlow<Int?>(null)
    val titleInput = MutableStateFlow("")
    val contentInput = MutableStateFlow("")
    val selectedMood = MutableStateFlow<MoodOption?>(AVAILABLE_MOODS[0])
    val tagsInput = MutableStateFlow("")

    // Stats Dialog
    val isStatsOpen = MutableStateFlow(false)

    init {
        val dao = DiaryDatabase.getDatabase(application).diaryDao()
        repository = DiaryRepository(dao)

        allEntriesFlow = repository.getAllEntries().stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        filteredEntries = combine(allEntriesFlow, searchQuery, selectedMoodFilter) { entries, query, mood ->
            var list = entries

            if (query.isNotBlank()) {
                val q = query.trim().lowercase()
                list = list.filter {
                    it.title.lowercase().contains(q) ||
                    it.content.lowercase().contains(q) ||
                    (it.tags?.lowercase()?.contains(q) == true)
                }
            }

            if (mood != null) {
                list = if (mood == "Favorites") {
                    list.filter { it.isFavorite }
                } else {
                    list.filter { it.moodTag == mood }
                }
            }

            list
        }.stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000),
            initialValue = emptyList()
        )

        // Seed initial sample entry if database is completely empty
        viewModelScope.launch {
            allEntriesFlow.collect { entries ->
                if (entries.isEmpty() && searchQuery.value.isEmpty() && selectedMoodFilter.value == null) {
                    seedInitialData()
                }
            }
        }
    }

    private fun seedInitialData() {
        viewModelScope.launch {
            val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())
            val todayStr = dateFormat.format(Date())

            val sample1 = DiaryEntry(
                title = "Welcome to Daily Diary!",
                content = "This is your personal private space to log thoughts, daily experiences, and track your emotional wellness with mood tags and keywords.",
                dateString = todayStr,
                moodTag = "Grateful",
                moodEmoji = "🙏",
                tags = "Welcome, Journal",
                isFavorite = true
            )

            val sample2 = DiaryEntry(
                title = "Morning Coffee & Quiet Thoughts",
                content = "Started the day early with a hot cup of black tea and spent 20 minutes reading by the sunny window. Feeling refreshed and ready for what lies ahead.",
                dateString = todayStr,
                moodTag = "Calm",
                moodEmoji = "🌿",
                tags = "Morning, Mindfulness",
                isFavorite = false
            )

            repository.insertEntry(sample1)
            repository.insertEntry(sample2)
        }
    }

    fun openNewEditor() {
        editingEntryId.value = null
        titleInput.value = ""
        contentInput.value = ""
        selectedMood.value = AVAILABLE_MOODS[0]
        tagsInput.value = ""
        isEditorOpen.value = true
    }

    fun openEditEditor(entry: DiaryEntry) {
        editingEntryId.value = entry.id
        titleInput.value = entry.title
        contentInput.value = entry.content
        selectedMood.value = AVAILABLE_MOODS.find { it.name == entry.moodTag } ?: AVAILABLE_MOODS[0]
        tagsInput.value = entry.tags ?: ""
        isEditorOpen.value = true
    }

    fun closeEditor() {
        isEditorOpen.value = false
    }

    fun saveEntry() {
        val title = titleInput.value.ifBlank { "Untitled Entry" }
        val content = contentInput.value
        val mood = selectedMood.value
        val tags = tagsInput.value.trim().ifEmpty { null }

        viewModelScope.launch {
            val currentId = editingEntryId.value
            val dateFormat = SimpleDateFormat("MMM d, yyyy", Locale.getDefault())

            if (currentId != null) {
                val existing = repository.getEntryById(currentId)
                if (existing != null) {
                    val updated = existing.copy(
                        title = title,
                        content = content,
                        moodTag = mood?.name,
                        moodEmoji = mood?.emoji,
                        tags = tags
                    )
                    repository.updateEntry(updated)
                }
            } else {
                val newEntry = DiaryEntry(
                    title = title,
                    content = content,
                    timestamp = System.currentTimeMillis(),
                    dateString = dateFormat.format(Date()),
                    moodTag = mood?.name,
                    moodEmoji = mood?.emoji,
                    tags = tags,
                    isFavorite = false
                )
                repository.insertEntry(newEntry)
            }
            closeEditor()
        }
    }

    fun toggleFavorite(entry: DiaryEntry) {
        viewModelScope.launch {
            repository.updateEntry(entry.copy(isFavorite = !entry.isFavorite))
        }
    }

    fun deleteEntry(entry: DiaryEntry) {
        viewModelScope.launch {
            repository.deleteEntry(entry)
        }
    }

    fun setMoodFilter(mood: String?) {
        if (selectedMoodFilter.value == mood) {
            selectedMoodFilter.value = null
        } else {
            selectedMoodFilter.value = mood
        }
    }

    fun clearSearch() {
        searchQuery.value = ""
    }
}
