package com.pocketmedia.app.viewmodel;

import android.app.Application;

import androidx.annotation.NonNull;
import androidx.lifecycle.AndroidViewModel;
import androidx.lifecycle.LiveData;

import com.pocketmedia.app.database.AppDatabase;
import com.pocketmedia.app.database.UserEntity;
import com.pocketmedia.app.security.AuthManager;

import java.util.List;

public class UsersViewModel extends AndroidViewModel {

    private final AppDatabase database;

    public UsersViewModel(@NonNull Application application) {
        super(application);
        database = AppDatabase.getInstance(application);
    }

    public LiveData<List<UserEntity>> getAllUsers() {
        return database.userDao().getAllUsersLiveData();
    }

    public void blockUser(long userId) {
        AuthManager.blockUser(getApplication(), userId);
    }

    public void unblockUser(long userId) {
        AuthManager.unblockUser(getApplication(), userId);
    }

    public void updateUserRole(UserEntity user, String role) {
        user.role = role;
        user.updatedAt = System.currentTimeMillis();
        AppDatabase.databaseWriteExecutor.execute(() -> database.userDao().update(user));
    }
}
