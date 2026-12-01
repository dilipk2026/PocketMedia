package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.MediaEntity;

import java.util.List;

public class MediaViewModel extends AndroidViewModel {

    private final AppDatabase database;

    public MediaViewModel(@NonNull Application application) {
        super(application);
        database = AppDatabase.getInstance(application);
    }

    public LiveData<List<MediaEntity>> getAllMedia() {
        return database.mediaDao().getAllMediaLiveData();
    }

    public LiveData<List<MediaEntity>> getPhotos() {
        return database.mediaDao().getMediaByTypeLiveData("IMAGE");
    }

    public LiveData<List<MediaEntity>> getVideos() {
        return database.mediaDao().getMediaByTypeLiveData("VIDEO");
    }
}
