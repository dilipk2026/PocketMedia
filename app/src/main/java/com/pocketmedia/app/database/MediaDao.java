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
public interface MediaDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(MediaEntity media);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertAll(List<MediaEntity> mediaList);

    @Update
    void update(MediaEntity media);

    @Delete
    void delete(MediaEntity media);

    @Query("DELETE FROM media WHERE folderId = :folderId")
    void deleteByFolderId(long folderId);

    @Query("SELECT * FROM media WHERE id = :id LIMIT 1")
    MediaEntity getById(long id);

    @Query("SELECT * FROM media WHERE documentUri = :documentUri LIMIT 1")
    MediaEntity getByDocumentUri(String documentUri);

    @Query("SELECT * FROM media ORDER BY modifiedAt DESC")
    LiveData<List<MediaEntity>> getAllMediaLiveData();

    @Query("SELECT * FROM media ORDER BY modifiedAt DESC")
    List<MediaEntity> getAllMediaSync();

    @Query("SELECT * FROM media WHERE mediaType = :mediaType ORDER BY modifiedAt DESC")
    LiveData<List<MediaEntity>> getMediaByTypeLiveData(String mediaType);

    @Query("SELECT * FROM media WHERE folderId = :folderId ORDER BY modifiedAt DESC LIMIT :limit OFFSET :offset")
    List<MediaEntity> getMediaByFolderSync(long folderId, int limit, int offset);

    @Query("SELECT * FROM media WHERE mediaType = :mediaType ORDER BY modifiedAt DESC LIMIT :limit OFFSET :offset")
    List<MediaEntity> getMediaByTypeSync(String mediaType, int limit, int offset);

    @Query("SELECT * FROM media WHERE mediaType = :mediaType AND folderId IN (:folderIds) ORDER BY modifiedAt DESC LIMIT :limit OFFSET :offset")
    List<MediaEntity> getMediaByTypeAndFoldersSync(String mediaType, List<Long> folderIds, int limit, int offset);

    @Query("SELECT * FROM media WHERE displayName LIKE '%' || :query || '%' ORDER BY modifiedAt DESC LIMIT :limit OFFSET :offset")
    List<MediaEntity> searchMediaSync(String query, int limit, int offset);

    @Query("SELECT COUNT(*) FROM media WHERE mediaType = 'IMAGE'")
    LiveData<Integer> getImageCountLiveData();

    @Query("SELECT COUNT(*) FROM media WHERE mediaType = 'VIDEO'")
    LiveData<Integer> getVideoCountLiveData();
    
    @Query("SELECT COUNT(*) FROM media WHERE mediaType = 'AUDIO'")
    LiveData<Integer> getAudioCountLiveData();

    @Query("SELECT COUNT(*) FROM media")
    LiveData<Integer> getTotalMediaCountLiveData();

    @Query("SELECT SUM(size) FROM media")
    LiveData<Long> getTotalStorageSizeBytesLiveData();

    @Query("SELECT COUNT(*) FROM media WHERE mediaType = 'IMAGE'")
    int getImageCountSync();

    @Query("SELECT COUNT(*) FROM media WHERE mediaType = 'VIDEO'")
    int getVideoCountSync();
}
