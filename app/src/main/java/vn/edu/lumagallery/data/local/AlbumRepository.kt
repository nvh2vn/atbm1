package vn.edu.lumagallery.data.local

import kotlinx.coroutines.flow.Flow

/** Thao tác album ảo. Xóa album không xóa ảnh. */
class AlbumRepository(private val dao: AlbumDao) {
    fun observeAlbums(): Flow<List<AlbumEntity>> = dao.observeAlbums()
    fun observeAllItems(): Flow<List<AlbumItemEntity>> = dao.observeAllItems()
    fun observeMediaIds(albumId: Long): Flow<List<Long>> = dao.observeMediaIds(albumId)

    suspend fun create(name: String): Long = dao.insertAlbum(AlbumEntity(name = name.trim().ifEmpty { "Album mới" }, createdAt = System.currentTimeMillis()))
    suspend fun rename(id: Long, name: String) = dao.rename(id, name.trim())
    suspend fun delete(id: Long) = dao.delete(id)

    suspend fun addMedia(albumId: Long, mediaIds: Collection<Long>) {
        val now = System.currentTimeMillis()
        dao.addItems(mediaIds.map { AlbumItemEntity(albumId, it, now) })
    }

    suspend fun removeMedia(albumId: Long, mediaIds: Collection<Long>) = dao.removeItems(albumId, mediaIds.toList())
    suspend fun albumsOf(mediaId: Long): List<AlbumEntity> = dao.albumsOfMedia(mediaId)
}
