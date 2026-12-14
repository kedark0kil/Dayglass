package com.dayglass.app.data.local.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import com.dayglass.app.data.local.entity.CalendarEventEntity
import kotlinx.coroutines.flow.Flow

@Dao
interface CalendarEventDao {
    @Query(
        """
        SELECT * FROM calendar_events 
        WHERE dateEpochDay = :epochDay 
        ORDER BY CASE WHEN startTimeMinutes IS NULL THEN 1 ELSE 0 END ASC, 
                 startTimeMinutes ASC, 
                 id ASC
        """
    )
    fun observeEventsForDate(epochDay: Long): Flow<List<CalendarEventEntity>>

    @Query(
        """
        SELECT * FROM calendar_events 
        WHERE dateEpochDay BETWEEN :startEpochDay AND :endEpochDay 
        ORDER BY dateEpochDay ASC, 
                 CASE WHEN startTimeMinutes IS NULL THEN 1 ELSE 0 END ASC, 
                 startTimeMinutes ASC
        """
    )
    fun observeEventsInRange(startEpochDay: Long, endEpochDay: Long): Flow<List<CalendarEventEntity>>

    @Query(
        """
        SELECT * FROM calendar_events 
        WHERE dateEpochDay >= :fromEpochDay 
        ORDER BY dateEpochDay ASC,
                 CASE WHEN startTimeMinutes IS NULL THEN 1 ELSE 0 END ASC,
                 startTimeMinutes ASC
        """
    )
    fun observeUpcomingEvents(fromEpochDay: Long): Flow<List<CalendarEventEntity>>

    @Query("SELECT * FROM calendar_events ORDER BY dateEpochDay ASC")
    suspend fun getAllEvents(): List<CalendarEventEntity>

    @Query("SELECT * FROM calendar_events WHERE id = :id")
    suspend fun getEventById(id: Long): CalendarEventEntity?

    @Query("SELECT * FROM calendar_events WHERE title LIKE '%' || :query || '%' OR description LIKE '%' || :query || '%' OR location LIKE '%' || :query || '%'")
    suspend fun searchEvents(query: String): List<CalendarEventEntity>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvent(event: CalendarEventEntity): Long

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertEvents(events: List<CalendarEventEntity>)

    @Update
    suspend fun updateEvent(event: CalendarEventEntity)

    @Delete
    suspend fun deleteEvent(event: CalendarEventEntity)

    @Query("DELETE FROM calendar_events WHERE id = :eventId")
    suspend fun deleteEventById(eventId: Long)

    @Query("DELETE FROM calendar_events")
    suspend fun deleteAllEvents()
}
