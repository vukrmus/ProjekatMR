package com.example.projekatmr;

import android.content.Context;

import androidx.annotation.NonNull;
import androidx.work.Worker;
import androidx.work.WorkerParameters;

import com.example.projekatmr.data.AppDatabase;

public class InactivityCheckWorker extends Worker {

    public InactivityCheckWorker(@NonNull Context context, @NonNull WorkerParameters params) {
        super(context, params);
    }

    @NonNull
    @Override
    public Result doWork() {
        AppDatabase db = AppDatabase.getInstance(getApplicationContext());
        Long lastEndTime = db.activityDao().getLastActivityEndTime();

        long now = System.currentTimeMillis();
        long fortyEightHours = 48L * 60 * 60 * 1000;
        boolean inactive = lastEndTime == null || (now - lastEndTime) >= fortyEightHours;

        if (inactive) {
            NotificationHelper.createNotificationChannel(getApplicationContext());
            String title = getApplicationContext().getString(R.string.notif_inactivity_title);
            String body = getApplicationContext().getString(R.string.notif_inactivity_body);
            NotificationHelper.showNotification(getApplicationContext(), title, body);
        }

        return Result.success();
    }
}
