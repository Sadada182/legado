package io.legado.app.data.dao

import androidx.room.Dao
import androidx.room.Delete
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Update
import io.legado.app.data.entities.BookRating

@Dao
interface BookRatingDao {

    @Query("SELECT * FROM book_ratings WHERE bookUrl = :bookUrl")
    fun getByBookUrl(bookUrl: String): BookRating?

    @Query("SELECT * FROM book_ratings ORDER BY time DESC")
    fun getAll(): List<BookRating>

    @Query("SELECT AVG(rating) FROM book_ratings WHERE rating > 0")
    fun getAverageAll(): Float?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    fun insert(vararg rating: BookRating)

    @Update
    fun update(vararg rating: BookRating)

    @Delete
    fun delete(vararg rating: BookRating)
}
