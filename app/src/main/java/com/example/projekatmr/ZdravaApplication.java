package com.example.projekatmr;

import android.app.Application;

import org.osmdroid.config.Configuration;

public class ZdravaApplication extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        android.content.SharedPreferences prefs =
                getSharedPreferences("osmdroid_config", MODE_PRIVATE);
        Configuration.getInstance().load(this, prefs);
        Configuration.getInstance().setUserAgentValue(
                "Zdrava/1.0 (+https://zdrava.app; contact: zdrava.app@example.com)");
        Configuration.getInstance().save(this, prefs);
    }
}
