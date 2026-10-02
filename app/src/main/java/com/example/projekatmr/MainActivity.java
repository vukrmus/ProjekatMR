package com.example.projekatmr;

import android.content.Context;
import android.os.Bundle;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.fragment.app.Fragment;
import androidx.work.ExistingPeriodicWorkPolicy;
import androidx.work.PeriodicWorkRequest;
import androidx.work.WorkManager;

import com.example.projekatmr.data.AppDatabase;
import com.example.projekatmr.data.models.ActivityRecord;
import com.google.android.material.bottomnavigation.BottomNavigationView;

import java.util.concurrent.TimeUnit;

public class MainActivity extends AppCompatActivity {

    private static boolean welcomeShown = false;
    private BottomNavigationView bottomNav;
    private boolean navLocked = false;

    @Override
    protected void attachBaseContext(Context newBase) {
        super.attachBaseContext(LocaleHelper.setLocale(newBase));
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_main);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, 0);
            return insets;
        });

        NotificationHelper.createNotificationChannel(this);

        PeriodicWorkRequest inactivityCheck = new PeriodicWorkRequest.Builder(
                InactivityCheckWorker.class, 12, TimeUnit.HOURS)
                .build();
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
                "inactivity_check",
                ExistingPeriodicWorkPolicy.KEEP,
                inactivityCheck);

        if (savedInstanceState == null) {
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, new HomeFragment())
                    .commit();
        }

        bottomNav = findViewById(R.id.bottom_navigation);
        bottomNav.setOnItemSelectedListener(item -> {
            if (navLocked) {
                return false;
            }
            Fragment selectedFragment;
            int id = item.getItemId();
            if (id == R.id.nav_home) {
                selectedFragment = new HomeFragment();
            } else if (id == R.id.nav_tracking) {
                selectedFragment = new TrackingFragment();
            } else if (id == R.id.nav_stats) {
                selectedFragment = new StatisticsFragment();
            } else if (id == R.id.nav_settings) {
                selectedFragment = new SettingsFragment();
            } else {
                return false;
            }
            getSupportFragmentManager().beginTransaction()
                    .replace(R.id.fragment_container, selectedFragment)
                    .commit();
            return true;
        });
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (!welcomeShown) {
            welcomeShown = true;
            showWelcomeNotification();
        }
    }

    private void showWelcomeNotification() {
        new Thread(() -> {
            AppDatabase db = AppDatabase.getInstance(getApplicationContext());
            Long lastEndTime = db.activityDao().getLastActivityEndTime();
            String body;
            if (lastEndTime != null) {
                long diff = System.currentTimeMillis() - lastEndTime;
                long hours = diff / (60 * 60 * 1000);
                long minutes = (diff % (60 * 60 * 1000)) / (60 * 1000);
                String lastWorkoutStr;
                if (hours > 0) {
                    lastWorkoutStr = hours + "h " + minutes + "min";
                } else {
                    lastWorkoutStr = minutes + "min";
                }
                body = getString(R.string.notif_welcome_body_with_last, lastWorkoutStr);
            } else {
                body = getString(R.string.notif_welcome_body_no_last);
            }
            String title = getString(R.string.notif_welcome_title);
            String finalBody = body;
            runOnUiThread(() -> {
                NotificationHelper.showNotification(this, title, finalBody);
            });
        }).start();
    }

    public void switchToTracking() {
        bottomNav.setSelectedItemId(R.id.nav_tracking);
    }

    public void setBottomNavEnabled(boolean enabled) {
        navLocked = !enabled;
        bottomNav.setEnabled(enabled);
        bottomNav.setItemActiveIndicatorEnabled(enabled);
    }

    public void showActivityDetail(ActivityRecord record) {
        getSupportFragmentManager().beginTransaction()
                .replace(R.id.fragment_container, ActivityDetailFragment.newInstance(record))
                .addToBackStack("detail")
                .commit();
    }
}