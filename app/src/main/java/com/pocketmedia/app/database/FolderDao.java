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
public interface FolderDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(FolderEntity folder);

    @Update
    void update(FolderEntity folder);

    @Delete
    void delete(FolderEntity folder);

    @Query("SELECT * FROM folders WHERE id = :id LIMIT 1")
    FolderEntity getById(long id);

    @Query("SELECT * FROM folders WHERE treeUri = :treeUri LIMIT 1")
    FolderEntity getByTreeUri(String treeUri);

    @Query("SELECT * FROM folders ORDER BY createdAt DESC")
    LiveData<List<FolderEntity>> getAllFoldersLiveData();

    @Query("SELECT * FROM folders ORDER BY createdAt DESC")
    List<FolderEntity> getAllFoldersSync();

    @Query("SELECT * FROM folders WHERE isEnabled = 1 ORDER BY createdAt DESC")
    List<FolderEntity> getEnabledFoldersSync();

    @Query("SELECT COUNT(*) FROM folders")
    LiveData<Integer> getFolderCount();

    @Query("DELETE FROM folders WHERE id = :id")
    void deleteById(long id);
}
