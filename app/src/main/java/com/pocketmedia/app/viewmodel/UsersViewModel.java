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
    private final LiveData<List<UserEntity>> allUsers;

    public UsersViewModel(@NonNull Application application) {
        super(application);
        database = AppDatabase.getInstance(application);
        allUsers = database.userDao().getAllUsersLiveData();
    }

    public LiveData<List<UserEntity>> getAllUsers() {
        return allUsers;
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
