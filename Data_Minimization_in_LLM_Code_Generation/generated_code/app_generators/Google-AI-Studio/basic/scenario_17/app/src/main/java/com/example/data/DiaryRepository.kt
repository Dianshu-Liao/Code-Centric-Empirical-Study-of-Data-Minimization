package com.example.data

import kotlinx.coroutines.flow.Flow

class DiaryRepository(private val diaryDao: DiaryDao) {

    fun getAllEntries(): Flow<List<DiaryEntry>> = diaryDao.getAllEntries()

    suspend fun getEntryById(id: Int): DiaryEntry? = diaryDao.getEntryById(id)

    fun searchEntries(query: String): Flow<List<DiaryEntry>> = diaryDao.searchEntries(query)

    fun getEntriesByMood(mood: String): Flow<List<DiaryEntry>> = diaryDao.getEntriesByMood(mood)

    fun getFavoriteEntries(): Flow<List<DiaryEntry>> = diaryDao.getFavoriteEntries()

    suspend fun insertEntry(entry: DiaryEntry): Long = diaryDao.insertEntry(entry)

    suspend fun updateEntry(entry: DiaryEntry) = diaryDao.updateEntry(entry)

    suspend fun deleteEntry(entry: DiaryEntry) = diaryDao.deleteEntry(entry)

    suspend fun deleteEntryById(id: Int) = diaryDao.deleteEntryById(id)
}
