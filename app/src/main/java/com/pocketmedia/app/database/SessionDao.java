package com.pocketmedia.app.database;

import androidx.lifecycle.LiveData;
import androidx.room.Dao;
import androidx.room.Insert;
import androidx.room.OnConflictStrategy;
import androidx.room.Query;
import androidx.room.Update;

import java.util.List;

@Dao
public interface SessionDao {
    @Insert(onConflict = OnConflictStrategy.REPLACE)
    long insert(SessionEntity session);

    @Update
    void update(SessionEntity session);

    @Query("SELECT * FROM sessions WHERE tokenHash = :tokenHash AND revoked = 0 AND expiresAt > :now LIMIT 1")
    SessionEntity getValidSessionByTokenHash(String tokenHash, long now);

    @Query("UPDATE sessions SET revoked = 1 WHERE deviceId = :deviceId")
    void revokeAllForDevice(long deviceId);

    @Query("UPDATE sessions SET revoked = 1 WHERE id = :sessionId")
    void revokeSession(long sessionId);

    @Query("SELECT COUNT(*) FROM sessions WHERE revoked = 0 AND expiresAt > :now")
    LiveData<Integer> getActiveSessionCount(long now);

    @Query("SELECT COUNT(*) FROM sessions WHERE revoked = 0 AND expiresAt > :now")
    int getActiveSessionCountSync(long now);

    @Query("DELETE FROM sessions WHERE expiresAt <= :now OR revoked = 1")
    void deleteExpiredOrRevoked(long now);
}
