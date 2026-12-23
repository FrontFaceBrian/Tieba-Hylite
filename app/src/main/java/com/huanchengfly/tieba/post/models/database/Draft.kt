package com.huanchengfly.tieba.post.models.database

import androidx.compose.runtime.Immutable

import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "draft",
    indices = [Index(value = ["hash"], unique = true)]
)
@Immutable
data class Draft(
    @PrimaryKey(autoGenerate = true) val id: Int = 0,
    val hash: String,
    val content: String,
)
