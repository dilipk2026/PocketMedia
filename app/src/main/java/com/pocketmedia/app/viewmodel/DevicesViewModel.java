package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.DeviceEntity;

import java.util.List;

public class DevicesViewModel extends AndroidViewModel {

    private final AppDatabase database;
    private final LiveData<List<DeviceEntity>> allDevices;

    public DevicesViewModel(@NonNull Application application) {
        super(application);
        database = AppDatabase.getInstance(application);
        allDevices = database.deviceDao().getAllDevicesLiveData();
    }

    public LiveData<List<DeviceEntity>> getAllDevices() {
        return allDevices;
    }

    public void deleteDevice(long deviceId) {
        AppDatabase.databaseWriteExecutor.execute(() -> database.deviceDao().deleteById(deviceId));
    }

    public void updateDeviceLabel(DeviceEntity device, String newLabel) {
        device.deviceLabel = newLabel;
        AppDatabase.databaseWriteExecutor.execute(() -> database.deviceDao().update(device));
    }
}
