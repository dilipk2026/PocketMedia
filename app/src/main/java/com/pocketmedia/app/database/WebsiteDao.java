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
public interface WebsiteDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(WebsiteEntity website);

    @Update
    void update(WebsiteEntity website);

    @Delete
    void delete(WebsiteEntity website);

    @Query("SELECT * FROM hosted_websites WHERE id = :id LIMIT 1")
    WebsiteEntity getByIdSync(long id);

    @Query("SELECT * FROM hosted_websites WHERE slug = :slug LIMIT 1")
    WebsiteEntity getBySlugSync(String slug);

    @Query("SELECT * FROM hosted_websites ORDER BY updatedAt DESC")
    LiveData<List<WebsiteEntity>> getAllWebsitesLiveData();

    @Query("SELECT * FROM hosted_websites ORDER BY updatedAt DESC")
    List<WebsiteEntity> getAllWebsitesSync();

    @Query("SELECT * FROM hosted_websites WHERE isEnabled = 1 ORDER BY updatedAt DESC")
    List<WebsiteEntity> getEnabledWebsitesSync();

    @Query("DELETE FROM hosted_websites WHERE id = :id")
    void deleteById(long id);
}
