package io.legado.app.data.entities

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.Index
import androidx.room.PrimaryKey

@Entity(
    tableName = "book_ratings",
    indices = [Index(value = ["bookUrl"], unique = true)]
)
data class BookRating(
    @PrimaryKey(autoGenerate = true)
    var id: Long = 0,

    @ColumnInfo(defaultValue = "")
    var bookUrl: String = "",

    @ColumnInfo(defaultValue = "0")
    var rating: Float = 0f,

    @ColumnInfo(defaultValue = "")
    var review: String = "",

    @ColumnInfo(defaultValue = "0")
    var time: Long = System.currentTimeMillis()
)
