package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.MediaEntity;

import java.util.List;

public class MediaViewModel extends AndroidViewModel {

    private final LiveData<List<MediaEntity>> allMedia;
    private final LiveData<List<MediaEntity>> photos;
    private final LiveData<List<MediaEntity>> videos;

    public MediaViewModel(@NonNull Application application) {
        super(application);
        AppDatabase database = AppDatabase.getInstance(application);
        allMedia = database.mediaDao().getAllMediaLiveData();
        photos = database.mediaDao().getMediaByTypeLiveData("IMAGE");
        videos = database.mediaDao().getMediaByTypeLiveData("VIDEO");
    }

    public LiveData<List<MediaEntity>> getAllMedia() {
        return allMedia;
    }

    public LiveData<List<MediaEntity>> getPhotos() {
        return photos;
    }

    public LiveData<List<MediaEntity>> getVideos() {
        return videos;
    }
}
