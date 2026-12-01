package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface CustomAlbumDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertAlbum(CustomAlbumEntity album);

    @Update
    void updateAlbum(CustomAlbumEntity album);

    @Query("DELETE FROM custom_albums WHERE id = :albumId")
    void deleteAlbum(long albumId);

    @Query("SELECT * FROM custom_albums ORDER BY createdAt DESC")
    LiveData<List<CustomAlbumEntity>> getAllAlbumsLiveData();

    @Query("SELECT * FROM custom_albums ORDER BY createdAt DESC")
    List<CustomAlbumEntity> getAllAlbumsSync();

    @Query("SELECT * FROM custom_albums WHERE id = :albumId LIMIT 1")
    CustomAlbumEntity getAlbumByIdSync(long albumId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long addMediaToAlbum(AlbumMediaEntity entity);

    @Query("DELETE FROM album_media WHERE albumId = :albumId AND mediaId = :mediaId")
    void removeMediaFromAlbum(long albumId, long mediaId);

    @Query("SELECT mediaId FROM album_media WHERE albumId = :albumId ORDER BY addedAt DESC")
    List<Long> getMediaIdsForAlbumSync(long albumId);
}
