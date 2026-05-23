package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.legado.app.data.entities.VideoSource
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoSourceDao {

    @Query("SELECT * FROM video_sources WHERE enabled = 1 ORDER BY customOrder")
    fun flowEnabled(): Flow<List<VideoSource>>

    @Query("SELECT * FROM video_sources ORDER BY customOrder")
    fun flowAll(): Flow<List<VideoSource>>

    @Query("SELECT * FROM video_sources")
    fun getAll(): List<VideoSource>

    @Query("SELECT * FROM video_sources WHERE videoSourceUrl = :url")
    fun getByUrl(url: String): VideoSource?

    @Query("SELECT * FROM video_sources WHERE videoSourceName LIKE '%' || :name || '%'")
    fun searchByName(name: String): List<VideoSource>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(vararg source: VideoSource)

    @Update
    fun update(vararg source: VideoSource)

    @Delete
    fun delete(vararg source: VideoSource)
}
