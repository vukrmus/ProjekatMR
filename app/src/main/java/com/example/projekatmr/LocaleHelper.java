package com.example.projekatmr;

import android.content.Context;
import android.content.SharedPreferences;
import android.content.res.Configuration;

import java.util.Locale;

public class LocaleHelper {

    private static final String PREF_LANG = "app_language";

    public static Context setLocale(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("user_settings", 0);
        String lang = prefs.getString(PREF_LANG, "sr");
        return setLocale(context, lang);
    }

    public static Context setLocale(Context context, String lang) {
        Locale locale;
        if (lang.equals("en")) {
            locale = new Locale("en");
        } else {
            locale = new Locale("sr");
        }
        Locale.setDefault(locale);
        Configuration config = new Configuration(context.getResources().getConfiguration());
        config.setLocale(locale);
        return context.createConfigurationContext(config);
    }

    public static void saveLanguage(Context context, String lang) {
        SharedPreferences prefs = context.getSharedPreferences("user_settings", 0);
        prefs.edit().putString(PREF_LANG, lang).apply();
    }
}
