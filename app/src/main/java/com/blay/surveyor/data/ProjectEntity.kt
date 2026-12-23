package com.blay.surveyor.data

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "projects")
data class ProjectEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val location: String = "",
    val projectType: String = "GENERAL_SURVEY",
    val coordinateSystem: String = "LOCAL",
    val createdAt: Long = System.currentTimeMillis()
)
