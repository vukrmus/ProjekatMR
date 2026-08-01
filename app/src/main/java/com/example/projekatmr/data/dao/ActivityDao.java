package com.example.projekatmr.data.dao;

import androidx.room.Dao;
import androidx.room.Delete;
import androidx.room.Insert;
import androidx.room.Query;

import com.example.projekatmr.data.models.ActivityRecord;
import com.example.projekatmr.data.models.ActivityTypeCount;
import com.example.projekatmr.data.models.DailyStatEntry;

import java.util.List;

@Dao
public interface ActivityDao {

    @Query("SELECT * FROM activity_records ORDER BY endTime DESC")
    List<ActivityRecord> getAll();

    @Query("SELECT * FROM activity_records WHERE endTime >= :startOfDay AND endTime <= :endOfDay ORDER BY endTime DESC")
    List<ActivityRecord> getActivitiesForDay(long startOfDay, long endOfDay);

    @Query("SELECT DISTINCT activityType FROM activity_records ORDER BY activityType ASC")
    List<String> getAllActivityTypes();

    @Query("SELECT (endTime / 86400000) as dayGroup, SUM(durationMillis) as totalDuration " +
           "FROM activity_records WHERE endTime >= :sinceDate " +
           "GROUP BY dayGroup ORDER BY dayGroup ASC")
    List<DailyStatEntry> getDailyStats(long sinceDate);

    @Query("SELECT activityType, COUNT(*) as count FROM activity_records " +
           "GROUP BY activityType ORDER BY count DESC LIMIT 3")
    List<ActivityTypeCount> getTopActivityTypes();

    @Query("SELECT endTime FROM activity_records ORDER BY endTime DESC LIMIT 1")
    Long getLastActivityEndTime();

    @Insert
    void insert(ActivityRecord record);

    @Delete
    void delete(ActivityRecord record);
}
