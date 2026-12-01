package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface WebsiteConfigDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insertOrUpdate(WebsiteConfigEntity config);

    @Update
    void update(WebsiteConfigEntity config);

    @Query("SELECT * FROM website_config WHERE isPublished = 1 ORDER BY version DESC LIMIT 1")
    WebsiteConfigEntity getPublishedConfigSync();

    @Query("SELECT * FROM website_config WHERE isPublished = 1 ORDER BY version DESC LIMIT 1")
    LiveData<WebsiteConfigEntity> getPublishedConfigLiveData();

    @Query("SELECT * FROM website_config ORDER BY version DESC LIMIT :limit")
    List<WebsiteConfigEntity> getAllVersionsSync(int limit);

    @Query("SELECT * FROM website_config WHERE id = :id LIMIT 1")
    WebsiteConfigEntity getConfigByIdSync(long id);
}
