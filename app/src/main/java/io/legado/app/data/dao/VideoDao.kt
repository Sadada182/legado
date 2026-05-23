package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.legado.app.data.entities.Video
import kotlinx.coroutines.flow.Flow

@Dao
interface VideoDao {

    @Query("SELECT * FROM videos ORDER BY lastWatchTime DESC")
    fun flowAll(): Flow<List<Video>>

    @Query("SELECT * FROM videos ORDER BY lastWatchTime DESC")
    fun getAll(): List<Video>

    @Query("SELECT * FROM videos WHERE name LIKE '%' || :key || '%' ORDER BY lastWatchTime DESC")
    fun search(key: String): List<Video>

    @Query("SELECT * FROM videos WHERE kind LIKE '%' || :kind || '%' ORDER BY lastWatchTime DESC")
    fun getByKind(kind: String): List<Video>

    @Query("SELECT * FROM videos WHERE id = :id")
    fun getById(id: Long): Video?

    @Query("SELECT * FROM videos WHERE name = :name AND infoUrl = :infoUrl")
    fun getByNameAndUrl(name: String, infoUrl: String): Video?

    @Query("SELECT * FROM videos ORDER BY rating DESC LIMIT :limit")
    fun getTopRated(limit: Int = 20): List<Video>

    @Query("SELECT * FROM videos WHERE lastWatchTime > 0 ORDER BY lastWatchTime DESC LIMIT :limit")
    fun getRecentWatched(limit: Int = 20): List<Video>

    @Query("UPDATE videos SET rating = :rating WHERE id = :id")
    fun upRating(id: Long, rating: Float)

    @Query("UPDATE videos SET durEpisodeIndex = :episode, durEpisodeName = :name, durEpisodePos = :pos WHERE id = :id")
    fun upProgress(id: Long, episode: Int, name: String, pos: Long)

    @Query("select exists(select 1 from videos where name = :name AND videoSourceUrl = :sourceUrl)")
    fun has(name: String, sourceUrl: String): Boolean

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(vararg video: Video)

    @Update
    fun update(vararg video: Video)

    @Delete
    fun delete(vararg video: Video)
}
