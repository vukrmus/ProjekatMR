package com.example.projekatmr.data.models;

import java.io.Serializable;

import androidx.room.Entity;
import androidx.room.PrimaryKey;

@Entity(tableName = "activity_records")
public class ActivityRecord implements Serializable {

    @PrimaryKey(autoGenerate = true)
    private int id;

    private String activityType;

    private String name;

    private String description;

    private long durationMillis;

    private long startTime;

    private long endTime;

    private String routeJson;

    private double distanceMeters;

    private double avgSpeed;

    public ActivityRecord(String activityType, String name, String description,
                          long durationMillis, long startTime, long endTime,
                          String routeJson, double distanceMeters, double avgSpeed) {
        this.activityType = activityType;
        this.name = name;
        this.description = description;
        this.durationMillis = durationMillis;
        this.startTime = startTime;
        this.endTime = endTime;
        this.routeJson = routeJson;
        this.distanceMeters = distanceMeters;
        this.avgSpeed = avgSpeed;
    }

    public int getId() { return id; }
    public void setId(int id) { this.id = id; }

    public String getActivityType() { return activityType; }
    public void setActivityType(String activityType) { this.activityType = activityType; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public long getDurationMillis() { return durationMillis; }
    public void setDurationMillis(long durationMillis) { this.durationMillis = durationMillis; }

    public long getStartTime() { return startTime; }
    public void setStartTime(long startTime) { this.startTime = startTime; }

    public long getEndTime() { return endTime; }
    public void setEndTime(long endTime) { this.endTime = endTime; }

    public String getRouteJson() { return routeJson; }
    public void setRouteJson(String routeJson) { this.routeJson = routeJson; }

    public double getDistanceMeters() { return distanceMeters; }
    public void setDistanceMeters(double distanceMeters) { this.distanceMeters = distanceMeters; }

    public double getAvgSpeed() { return avgSpeed; }
    public void setAvgSpeed(double avgSpeed) { this.avgSpeed = avgSpeed; }
}
