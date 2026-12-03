package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface PlaylistDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(PlaylistEntity playlist);

    @Update
    void update(PlaylistEntity playlist);

    @Delete
    void delete(PlaylistEntity playlist);

    @Query("SELECT * FROM media_playlists WHERE id = :id LIMIT 1")
    PlaylistEntity getByIdSync(long id);

    @Query("SELECT * FROM media_playlists ORDER BY updatedAt DESC")
    LiveData<List<PlaylistEntity>> getAllPlaylistsLiveData();

    @Query("SELECT * FROM media_playlists ORDER BY updatedAt DESC")
    List<PlaylistEntity> getAllPlaylistsSync();

    @Query("DELETE FROM media_playlists WHERE id = :id")
    void deleteById(long id);
}
