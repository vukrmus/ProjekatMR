package com.example.projekatmr;

import android.content.Context;
import android.content.SharedPreferences;

import java.util.Locale;

public class UnitUtils {

    public static final double KM_TO_MI = 0.621371;

    public static String getUnit(Context context) {
        SharedPreferences prefs = context.getSharedPreferences("user_settings", 0);
        return prefs.getString("unit", "km");
    }

    public static double toDisplayDistance(double km, String unit) {
        if (unit.equals("mi")) return km * KM_TO_MI;
        return km;
    }

    public static double toDisplaySpeed(double kmh, String unit) {
        if (unit.equals("mi")) return kmh * KM_TO_MI;
        return kmh;
    }

    public static String formatDistance(double km, String unit) {
        double val = toDisplayDistance(km, unit);
        return String.format(Locale.getDefault(), "%.1f %s", val, unit);
    }

    public static String formatSpeed(double kmh, String unit) {
        double val = toDisplaySpeed(kmh, unit);
        if (unit.equals("mi")) return String.format(Locale.getDefault(), "%.1f mph", val);
        return String.format(Locale.getDefault(), "%.1f km/h", val);
    }

    public static String formatPace(double kmh, String unit) {
        if (kmh <= 0) return "--:--";
        double paceMinutesPerUnit;
        if (unit.equals("mi")) {
            paceMinutesPerUnit = 60.0 / (kmh * KM_TO_MI);
        } else {
            paceMinutesPerUnit = 60.0 / kmh;
        }
        int min = (int) paceMinutesPerUnit;
        int sec = (int) ((paceMinutesPerUnit - min) * 60);
        if (unit.equals("mi")) return String.format(Locale.getDefault(), "%d:%02d /mi", min, sec);
        return String.format(Locale.getDefault(), "%d:%02d /km", min, sec);
    }
}
