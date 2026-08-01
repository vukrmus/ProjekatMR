package com.example.projekatmr;

import android.Manifest;
import android.app.AlertDialog;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.core.content.ContextCompat;
import androidx.fragment.app.Fragment;

import com.example.projekatmr.data.AppDatabase;
import com.example.projekatmr.data.models.ActivityRecord;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationCallback;
import com.google.android.gms.location.LocationRequest;
import com.google.android.gms.location.LocationResult;
import com.google.android.gms.location.LocationServices;
import com.google.android.material.card.MaterialCardView;
import com.google.android.material.snackbar.Snackbar;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TrackingFragment extends Fragment {

    private static final int PERMISSION_REQUEST_CODE = 100;

    private enum State { IDLE, RUNNING, PAUSED }

    private State currentState = State.IDLE;
    private boolean hasGps = false;

    private MaterialAutoCompleteTextView activityDropdown;
    private TextView timerDisplay, statusText;
    private TextView distanceText, speedText, paceText;
    private TextView distanceUnit, speedUnit, paceUnit;
    private Button btnStart, btnPause, btnStop, btnResume;
    private View pausedButtons;

    private Handler timerHandler = new Handler();
    private long startTime = 0;
    private long elapsedPaused = 0;

    private FusedLocationProviderClient fusedLocationClient;
    private LocationCallback locationCallback;

    private List<RoutePoint> routePoints = new ArrayList<>();
    private double totalDistance = 0;
    private Location lastLocation = null;
    private double currentSpeed = 0;

    private AppDatabase database;

    private MaterialCardView mapCard;
    private MapView trackingMap;
    private Polyline routePolyline;
    private Marker currentLocationMarker;

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        org.osmdroid.config.Configuration.getInstance().load(
                getActivity().getApplicationContext(),
                PreferenceManager.getDefaultSharedPreferences(getActivity().getApplicationContext()));
        org.osmdroid.config.Configuration.getInstance().setUserAgentValue("Zdrava/1.0");
    }

    private static class RoutePoint {
        double lat, lng;
        long time;
        RoutePoint(double lat, double lng, long time) {
            this.lat = lat; this.lng = lng; this.time = time;
        }
    }

    private Runnable timerRunnable = new Runnable() {
        @Override
        public void run() {
            long elapsed = elapsedPaused + (System.currentTimeMillis() - startTime);
            updateTimerDisplay(elapsed);
            updateStats();
            timerHandler.postDelayed(this, 500);
        }
    };

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_tracking, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        database = AppDatabase.getInstance(requireContext());
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(requireContext());

        activityDropdown = view.findViewById(R.id.activity_dropdown);
        timerDisplay = view.findViewById(R.id.timer_display);
        distanceText = view.findViewById(R.id.distance_text);
        speedText = view.findViewById(R.id.speed_text);
        paceText = view.findViewById(R.id.pace_text);
        distanceUnit = view.findViewById(R.id.distance_unit);
        speedUnit = view.findViewById(R.id.speed_unit);
        paceUnit = view.findViewById(R.id.pace_unit);
        statusText = view.findViewById(R.id.status_text);
        btnStart = view.findViewById(R.id.btn_start);
        btnPause = view.findViewById(R.id.btn_pause);
        btnStop = view.findViewById(R.id.btn_stop);
        btnResume = view.findViewById(R.id.btn_resume);
        pausedButtons = view.findViewById(R.id.paused_buttons);

        String[] activities = getResources().getStringArray(R.array.activities);
        ArrayAdapter<String> adapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, activities);
        activityDropdown.setAdapter(adapter);
        activityDropdown.setText(activities[0], false);

        btnStart.setOnClickListener(v -> handleStart());
        btnPause.setOnClickListener(v -> pauseWorkout());
        btnResume.setOnClickListener(v -> resumeWorkout());
        btnStop.setOnClickListener(v -> stopWorkout());

        mapCard = view.findViewById(R.id.map_card);
        trackingMap = view.findViewById(R.id.tracking_map);
        trackingMap.setTileSource(org.osmdroid.tileprovider.tilesource.TileSourceFactory.MAPNIK);
        trackingMap.setUseDataConnection(true);
        trackingMap.setMultiTouchControls(true);
        trackingMap.getController().setZoom(17.0);
        trackingMap.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        });
        trackingMap.setOnTouchListener((v, event) -> {
            if (event.getAction() == android.view.MotionEvent.ACTION_DOWN) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        });

        routePolyline = new Polyline();
        routePolyline.setColor(Color.parseColor("#00E676"));
        routePolyline.setWidth(8f);
        routePolyline.setVisible(false);
        trackingMap.getOverlayManager().add(routePolyline);

        checkGpsPermission();
    }

    private void checkGpsPermission() {
        hasGps = ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void handleStart() {
        if (!hasGps) {
            requestPermissions(new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, PERMISSION_REQUEST_CODE);
        }
        startWorkout();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == PERMISSION_REQUEST_CODE) {
            hasGps = grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED;
            if (hasGps && currentState == State.RUNNING) {
                startGpsUpdates();
            }
        }
    }

    private void startWorkout() {
        currentState = State.RUNNING;
        startTime = System.currentTimeMillis();
        elapsedPaused = 0;
        totalDistance = 0;
        currentSpeed = 0;
        routePoints.clear();
        lastLocation = null;

        activityDropdown.setEnabled(false);
        timerHandler.postDelayed(timerRunnable, 0);

        if (hasGps) {
            startGpsUpdates();
        } else {
            showMap();
        }

        updateUI();
        statusText.setText(getString(R.string.tracking_in_progress));
    }

    private void startGpsUpdates() {
        LocationRequest locationRequest = LocationRequest.create()
                .setInterval(2000)
                .setFastestInterval(1000)
                .setPriority(LocationRequest.PRIORITY_HIGH_ACCURACY);

        locationCallback = new LocationCallback() {
            @Override
            public void onLocationResult(LocationResult locationResult) {
                for (Location location : locationResult.getLocations()) {
                    onNewLocation(location);
                }
            }
        };

        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.requestLocationUpdates(locationRequest, locationCallback, Looper.getMainLooper());
            mapCard.setVisibility(View.VISIBLE);
        }
    }

    private void showMap() {
        mapCard.setVisibility(View.VISIBLE);
        try {
            trackingMap.onResume();
        } catch (Exception ignored) {}

        if (ContextCompat.checkSelfPermission(requireContext(),
                Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            fusedLocationClient.getLastLocation()
                    .addOnSuccessListener(location -> {
                        if (location != null && routePoints.isEmpty()) {
                            GeoPoint pt = new GeoPoint(location.getLatitude(), location.getLongitude());
                            trackingMap.getController().setCenter(pt);
                            trackingMap.invalidate();
                        }
                    })
                    .addOnFailureListener(e -> showSnackbar("GPS: " + e.getMessage()));
        }
    }

    private void showSnackbar(String message) {
        View v = getView();
        if (v != null) {
            Snackbar.make(v, message, Snackbar.LENGTH_LONG).show();
        }
    }

    private void hideMap() {
        mapCard.setVisibility(View.GONE);
        routePolyline.setPoints(new ArrayList<>());
        routePolyline.setVisible(false);
        if (currentLocationMarker != null) {
            trackingMap.getOverlays().remove(currentLocationMarker);
            currentLocationMarker = null;
        }
    }

    private void updateMapLocation(Location location) {
        if (trackingMap == null) return;

        GeoPoint point = new GeoPoint(location.getLatitude(), location.getLongitude());

        List<GeoPoint> pts = new ArrayList<>(routePolyline.getActualPoints());
        pts.add(point);
        routePolyline.setPoints(pts);
        routePolyline.setVisible(true);

        if (currentLocationMarker == null) {
            currentLocationMarker = new Marker(trackingMap);
            currentLocationMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            try {
                android.graphics.drawable.Drawable icon = getResources().getDrawable(
                        org.osmdroid.library.R.drawable.marker_default, null);
                if (icon != null) {
                    icon.setTint(Color.parseColor("#00E676"));
                    currentLocationMarker.setIcon(icon);
                }
            } catch (Exception ignored) {}
            trackingMap.getOverlays().add(currentLocationMarker);
        }
        currentLocationMarker.setPosition(point);

        if (routePoints.size() <= 2) {
            trackingMap.getController().setCenter(point);
        }
        trackingMap.invalidate();
    }

    private void onNewLocation(Location location) {
        routePoints.add(new RoutePoint(location.getLatitude(), location.getLongitude(), System.currentTimeMillis()));

        currentSpeed = location.hasSpeed() ? location.getSpeed() : 0;

        if (lastLocation != null) {
            totalDistance += location.distanceTo(lastLocation);
        }
        lastLocation = location;
        updateMapLocation(location);
    }

    private void pauseWorkout() {
        currentState = State.PAUSED;
        elapsedPaused += System.currentTimeMillis() - startTime;
        timerHandler.removeCallbacks(timerRunnable);

        if (locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }

        updateUI();
        statusText.setText(getString(R.string.tracking_paused));
    }

    private void resumeWorkout() {
        currentState = State.RUNNING;
        startTime = System.currentTimeMillis();

        timerHandler.postDelayed(timerRunnable, 0);

        if (hasGps && locationCallback != null) {
            startGpsUpdates();
        }

        updateUI();
        statusText.setText(getString(R.string.tracking_in_progress));
    }

    private void stopWorkout() {
        currentState = State.IDLE;
        timerHandler.removeCallbacks(timerRunnable);

        if (locationCallback != null) {
            fusedLocationClient.removeLocationUpdates(locationCallback);
        }

        showSaveDialog(elapsedPaused);
    }

    private void showSaveDialog(long totalElapsed) {
        AlertDialog.Builder builder = new AlertDialog.Builder(requireContext());
        View dialogView = getLayoutInflater().inflate(R.layout.dialog_save_activity, null);
        EditText nameInput = dialogView.findViewById(R.id.dialog_name);
        EditText descInput = dialogView.findViewById(R.id.dialog_description);

        builder.setView(dialogView)
                .setTitle(getString(R.string.save_title))
                .setPositiveButton(getString(R.string.save_button), (dialog, which) -> {
                    String name = nameInput.getText().toString().trim();
                    String description = descInput.getText().toString().trim();
                    String activityType = activityDropdown.getText().toString();

                    String routeJson = routePoints.isEmpty() ? null : routeToJson(routePoints);
                    double avgSpeedMps = routePoints.size() > 1 && totalElapsed > 0
                            ? totalDistance / (totalElapsed / 1000.0) : 0;

                    long now = System.currentTimeMillis();
                    ActivityRecord record = new ActivityRecord(
                            activityType,
                            name.isEmpty() ? null : name,
                            description.isEmpty() ? null : description,
                            totalElapsed,
                            now - totalElapsed,
                            now,
                            routeJson,
                            totalDistance,
                            avgSpeedMps
                    );

                    new Thread(() -> database.activityDao().insert(record)).start();
                    resetUI();
                })
                .setNegativeButton(getString(R.string.discard_button), (dialog, which) -> resetUI())
                .setCancelable(false);

        builder.create().show();
    }

    private String routeToJson(List<RoutePoint> points) {
        try {
            JSONArray arr = new JSONArray();
            for (RoutePoint p : points) {
                JSONObject obj = new JSONObject();
                obj.put("lat", p.lat);
                obj.put("lng", p.lng);
                obj.put("time", p.time);
                arr.put(obj);
            }
            return arr.toString();
        } catch (Exception e) {
            return null;
        }
    }

    private void resetUI() {
        currentState = State.IDLE;
        elapsedPaused = 0;
        startTime = 0;
        totalDistance = 0;
        currentSpeed = 0;
        routePoints.clear();
        lastLocation = null;

        activityDropdown.setEnabled(true);
        updateTimerDisplay(0);
        distanceText.setText("0.0");
        speedText.setText("0.0");
        paceText.setText("--:--");
        updateUI();
        statusText.setText("Spremno");
        hideMap();
    }

    private void updateStats() {
        String unit = UnitUtils.getUnit(requireContext());
        double distanceKm = totalDistance / 1000;
        double speedKmh = currentSpeed * 3.6;

        distanceText.setText(String.format(Locale.getDefault(), "%.1f", UnitUtils.toDisplayDistance(distanceKm, unit)));

        speedText.setText(String.format(Locale.getDefault(), "%.1f", UnitUtils.toDisplaySpeed(speedKmh, unit)));

        if (currentSpeed > 0) {
            double paceMinutesPerUnit;
            if (unit.equals("mi")) {
                paceMinutesPerUnit = 60.0 / (currentSpeed * 3.6 * UnitUtils.KM_TO_MI);
            } else {
                paceMinutesPerUnit = 60.0 / (currentSpeed * 3.6);
            }
            int paceMin = (int) paceMinutesPerUnit;
            int paceSec = (int) ((paceMinutesPerUnit - paceMin) * 60);
            paceText.setText(String.format(Locale.getDefault(), "%d:%02d", paceMin, paceSec));
        } else {
            paceText.setText("--:--");
        }

        distanceUnit.setText(unit);
        speedUnit.setText(unit.equals("mi") ? "mph" : "km/h");
        paceUnit.setText(unit.equals("mi") ? "/mi" : "/km");
    }

    private void updateUI() {
        btnStart.setVisibility(currentState == State.IDLE ? View.VISIBLE : View.GONE);
        btnPause.setVisibility(currentState == State.RUNNING ? View.VISIBLE : View.GONE);
        pausedButtons.setVisibility(currentState == State.PAUSED ? View.VISIBLE : View.GONE);
    }

    private void updateTimerDisplay(long millis) {
        int hours = (int) (millis / 3600000);
        int minutes = (int) ((millis % 3600000) / 60000);
        int seconds = (int) ((millis % 60000) / 1000);
        timerDisplay.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds));
    }

    @Override
    public void onResume() {
        super.onResume();
        if (trackingMap != null) {
            trackingMap.onResume();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (trackingMap != null) {
            trackingMap.onPause();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        timerHandler.removeCallbacks(timerRunnable);
        if (locationCallback != null) {
            try {
                fusedLocationClient.removeLocationUpdates(locationCallback);
            } catch (Exception ignored) {}
        }
        if (trackingMap != null) {
            trackingMap.onDetach();
        }
    }
}
