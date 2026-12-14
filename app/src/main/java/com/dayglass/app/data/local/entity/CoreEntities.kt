package com.dayglass.app.data.local.entity

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(tableName = "goals")
data class GoalEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val category: String = "PERSONAL",
    val status: String = "ACTIVE",
    val priority: String = "MEDIUM",
    val startDateEpochDay: Long,
    val targetDateEpochDay: Long? = null,
    val progressPercent: Int = 0,
    val isManualProgress: Boolean = false,
    val notes: String = "",
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null
)

@Entity(
    tableName = "milestones",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.CASCADE
        )
    ],
    indices = [Index("goalId")]
)
data class MilestoneEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val goalId: Long,
    val title: String,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val completedAtMillis: Long? = null
)

@Entity(
    tableName = "tasks",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("goalId"), Index("scheduledDateEpochDay")]
)
data class TaskEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val scheduledDateEpochDay: Long,
    val scheduledTimeMinutes: Int? = null, // Minutes from midnight (0..1439), null = anytime
    val priority: String = "MEDIUM",
    val goalId: Long? = null,
    val isCompleted: Boolean = false,
    val sortOrder: Int = 0,
    val createdAtMillis: Long,
    val completedAtMillis: Long? = null
)

@Entity(
    tableName = "calendar_events",
    foreignKeys = [
        ForeignKey(
            entity = GoalEntity::class,
            parentColumns = ["id"],
            childColumns = ["goalId"],
            onDelete = ForeignKey.SET_NULL
        )
    ],
    indices = [Index("goalId"), Index("dateEpochDay")]
)
data class CalendarEventEntity(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val title: String,
    val description: String = "",
    val dateEpochDay: Long,
    val startTimeMinutes: Int? = null,
    val endTimeMinutes: Int? = null,
    val category: String = "PERSONAL",
    val priority: String = "MEDIUM",
    val location: String = "",
    val goalId: Long? = null,
    val createdAtMillis: Long
)
