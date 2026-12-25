package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "saved_strips")
data class SavedStripEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0L,
    val createdAt: Long = System.currentTimeMillis(),
    val layoutId: String,
    val frameThemeId: String,
    val filterId: String,
    val caption: String,
    val subtitle: String,
    val stripImagePath: String,
    val gifPath: String? = null,
    val framePathsCsv: String,
    val dateStampEnabled: Boolean = true
) {
    val framePaths: List<String>
        get() = framePathsCsv.split("|").filter { it.isNotBlank() }
}
