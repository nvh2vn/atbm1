package vn.edu.lumagallery.data.local

import android.content.Context
import androidx.room.Dao
import androidx.room.Database
import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.Index
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import androidx.room.Room
import androidx.room.RoomDatabase
import kotlinx.coroutines.flow.Flow

/** Album ảo: chỉ lưu liên kết tới `_id` của MediaStore, không nhân bản file. */
@Entity(tableName = "albums")
data class AlbumEntity(
    @androidx.room.PrimaryKey(autoGenerate = true) val id: Long = 0,
    val name: String,
    val createdAt: Long,
)

@Entity(
    tableName = "album_items",
    primaryKeys = ["albumId", "mediaId"],
    foreignKeys = [ForeignKey(entity = AlbumEntity::class, parentColumns = ["id"], childColumns = ["albumId"], onDelete = ForeignKey.CASCADE)],
    indices = [Index("mediaId")],
)
data class AlbumItemEntity(val albumId: Long, val mediaId: Long, val addedAt: Long)

@Dao
interface AlbumDao {
    @Query("SELECT * FROM albums ORDER BY createdAt DESC")
    fun observeAlbums(): Flow<List<AlbumEntity>>

    @Query("SELECT * FROM album_items")
    fun observeAllItems(): Flow<List<AlbumItemEntity>>

    @Insert
    suspend fun insertAlbum(album: AlbumEntity): Long

    @Query("UPDATE albums SET name = :name WHERE id = :id")
    suspend fun rename(id: Long, name: String)

    @Query("DELETE FROM albums WHERE id = :id")
    suspend fun delete(id: Long)

    @Insert(onConflict = OnConflictStrategy.IGNORE)
    suspend fun addItems(items: List<AlbumItemEntity>)

    @Query("DELETE FROM album_items WHERE albumId = :albumId AND mediaId IN (:mediaIds)")
    suspend fun removeItems(albumId: Long, mediaIds: List<Long>)

    @Query("SELECT mediaId FROM album_items WHERE albumId = :albumId ORDER BY addedAt DESC")
    fun observeMediaIds(albumId: Long): Flow<List<Long>>

    @Query("SELECT a.* FROM albums a JOIN album_items i ON i.albumId = a.id WHERE i.mediaId = :mediaId ORDER BY a.name")
    suspend fun albumsOfMedia(mediaId: Long): List<AlbumEntity>
}

@Database(entities = [AlbumEntity::class, AlbumItemEntity::class], version = 1, exportSchema = false)
abstract class AlbumDatabase : RoomDatabase() {
    abstract fun dao(): AlbumDao

    companion object {
        fun create(context: Context): AlbumDatabase =
            Room.databaseBuilder(context, AlbumDatabase::class.java, "luma-albums.db").build()
    }
}
