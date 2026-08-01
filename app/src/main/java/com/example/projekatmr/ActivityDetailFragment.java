package com.example.projekatmr;

import android.content.Context;
import android.graphics.Color;
import android.os.Bundle;
import android.preference.PreferenceManager;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.projekatmr.data.models.ActivityRecord;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONArray;
import org.json.JSONObject;
import org.osmdroid.config.Configuration;
import org.osmdroid.tileprovider.tilesource.TileSourceFactory;
import org.osmdroid.util.GeoPoint;
import org.osmdroid.views.MapView;
import org.osmdroid.views.overlay.Marker;
import org.osmdroid.views.overlay.Polyline;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.List;
import java.util.Locale;

public class ActivityDetailFragment extends Fragment {

    private static final String ARG_RECORD = "record";

    public static ActivityDetailFragment newInstance(ActivityRecord record) {
        ActivityDetailFragment fragment = new ActivityDetailFragment();
        Bundle args = new Bundle();
        args.putSerializable(ARG_RECORD, record);
        fragment.setArguments(args);
        return fragment;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Context appCtx = getActivity().getApplicationContext();
        Configuration.getInstance().load(appCtx,
                PreferenceManager.getDefaultSharedPreferences(appCtx));
        Configuration.getInstance().setUserAgentValue("Zdrava/1.0");
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_activity_detail, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ActivityRecord record = (ActivityRecord) getArguments().getSerializable(ARG_RECORD);

        ImageButton btnBack = view.findViewById(R.id.btn_back);
        btnBack.setOnClickListener(v -> getParentFragmentManager().popBackStack());

        TextView typeText = view.findViewById(R.id.detail_activity_type);
        TextView nameText = view.findViewById(R.id.detail_activity_name);
        TextView durationText = view.findViewById(R.id.detail_duration);
        TextView distanceText = view.findViewById(R.id.detail_distance);
        TextView avgSpeedText = view.findViewById(R.id.detail_avg_speed);
        TextView avgPaceText = view.findViewById(R.id.detail_avg_pace);
        TextView statsDistanceUnit = view.findViewById(R.id.stats_distance_unit);
        TextView statsSpeedUnit = view.findViewById(R.id.stats_speed_unit);
        TextView statsPaceUnit = view.findViewById(R.id.stats_pace_unit);
        TextView startText = view.findViewById(R.id.detail_start_time);
        TextView endText = view.findViewById(R.id.detail_end_time);
        TextView descText = view.findViewById(R.id.detail_description);
        View descCard = view.findViewById(R.id.description_card);
        View statsCard = view.findViewById(R.id.stats_card);
        View mapCard = view.findViewById(R.id.map_card);
        MapView mapView = view.findViewById(R.id.route_map);
        mapView.setOnTouchListener((v, event) -> {
            if (event.getActionMasked() == MotionEvent.ACTION_MOVE) {
                v.getParent().requestDisallowInterceptTouchEvent(true);
            }
            return false;
        });

        typeText.setText(record.getActivityType());

        String name = record.getName();
        if (name != null && !name.isEmpty()) {
            nameText.setText(name);
        } else {
            nameText.setVisibility(View.GONE);
        }

        long millis = record.getDurationMillis();
        int hours = (int) (millis / 3600000);
        int minutes = (int) ((millis % 3600000) / 60000);
        int seconds = (int) ((millis % 60000) / 1000);
        durationText.setText(String.format(Locale.getDefault(), "%02d:%02d:%02d", hours, minutes, seconds));

        SimpleDateFormat sdf = new SimpleDateFormat("d.M.yyyy. HH:mm", Locale.getDefault());
        startText.setText(sdf.format(new Date(record.getStartTime())));
        endText.setText(sdf.format(new Date(record.getEndTime())));

        String description = record.getDescription();
        if (description != null && !description.isEmpty()) {
            descText.setText(description);
        } else {
            descCard.setVisibility(View.GONE);
        }

        double distanceKm = record.getDistanceMeters() / 1000.0;
        double avgSpeedKmh = record.getAvgSpeed() * 3.6;
        String unit = UnitUtils.getUnit(requireContext());

        if (distanceKm > 0) {
            distanceText.setText(String.format(Locale.getDefault(), "%.1f", UnitUtils.toDisplayDistance(distanceKm, unit)));
            avgSpeedText.setText(String.format(Locale.getDefault(), "%.1f", UnitUtils.toDisplaySpeed(avgSpeedKmh, unit)));

            if (avgSpeedKmh > 0) {
                double paceMinutesPerUnit;
                if (unit.equals("mi")) {
                    paceMinutesPerUnit = 60.0 / (avgSpeedKmh * UnitUtils.KM_TO_MI);
                } else {
                    paceMinutesPerUnit = 60.0 / avgSpeedKmh;
                }
                int paceMin = (int) paceMinutesPerUnit;
                int paceSec = (int) ((paceMinutesPerUnit - paceMin) * 60);
                avgPaceText.setText(String.format(Locale.getDefault(), "%d:%02d", paceMin, paceSec));
            } else {
                avgPaceText.setText("--:--");
            }

            statsDistanceUnit.setText(unit);
            statsSpeedUnit.setText(unit.equals("mi") ? "mph" : "km/h");
            statsPaceUnit.setText(unit.equals("mi") ? "min/mi" : "min/km");
        } else {
            statsCard.setVisibility(View.GONE);
        }

        String routeJson = record.getRouteJson();
        if (routeJson != null && !routeJson.isEmpty()) {
            mapView.setTileSource(TileSourceFactory.MAPNIK);
            mapView.setMultiTouchControls(true);
            android.app.Activity act = getActivity();
            new Thread(() -> loadRoute(mapView, routeJson, act)).start();
        } else {
            mapCard.setVisibility(View.GONE);
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (getView() != null) {
            MapView mv = getView().findViewById(R.id.route_map);
            if (mv != null) try { mv.onResume(); } catch (Exception ignored) {}
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (getView() != null) {
            MapView mv = getView().findViewById(R.id.route_map);
            if (mv != null) try { mv.onPause(); } catch (Exception ignored) {}
        }
    }

    private void loadRoute(MapView mapView, String routeJson, android.app.Activity activity) {
        if (activity == null) return;
        try {
            JSONArray arr = new JSONArray(routeJson);
            List<GeoPoint> geoPoints = new ArrayList<>();
            double minLat = 90, maxLat = -90, minLng = 180, maxLng = -180;

            for (int i = 0; i < arr.length(); i++) {
                JSONObject obj = arr.getJSONObject(i);
                double lat = obj.getDouble("lat");
                double lng = obj.getDouble("lng");
                geoPoints.add(new GeoPoint(lat, lng));
                if (lat < minLat) minLat = lat;
                if (lat > maxLat) maxLat = lat;
                if (lng < minLng) minLng = lng;
                if (lng > maxLng) maxLng = lng;
            }

            if (geoPoints.isEmpty()) {
                activity.runOnUiThread(() -> mapView.setVisibility(View.GONE));
                return;
            }

            org.osmdroid.util.BoundingBox boundingBox = new org.osmdroid.util.BoundingBox(
                    maxLat, maxLng, minLat, minLng
            );

            activity.runOnUiThread(() -> renderRoute(mapView, geoPoints, boundingBox));
        } catch (Exception e) {
            activity.runOnUiThread(() -> {
                mapView.setVisibility(View.GONE);
                showSnackbar("Map error: " + e.getMessage());
            });
        }
    }

    private void renderRoute(MapView mapView, List<GeoPoint> geoPoints,
                             org.osmdroid.util.BoundingBox boundingBox) {
        try {
            Polyline line = new Polyline();
            line.setPoints(geoPoints);
            android.graphics.Paint paint = line.getOutlinePaint();
            paint.setColor(Color.parseColor("#00E676"));
            paint.setAntiAlias(true);
            paint.setStrokeWidth(8);
            paint.setStyle(android.graphics.Paint.Style.STROKE);
            paint.setStrokeCap(android.graphics.Paint.Cap.ROUND);
            paint.setStrokeJoin(android.graphics.Paint.Join.ROUND);
            mapView.getOverlayManager().add(line);

            GeoPoint first = geoPoints.get(0);
            GeoPoint last = geoPoints.get(geoPoints.size() - 1);

            Marker startMarker = new Marker(mapView);
            startMarker.setPosition(first);
            startMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            startMarker.setTitle("Start");
            try {
                android.graphics.drawable.Drawable icon = getResources().getDrawable(
                        org.osmdroid.library.R.drawable.marker_default, null);
                if (icon != null) {
                    icon.setTint(Color.parseColor("#00E676"));
                    startMarker.setIcon(icon);
                }
            } catch (Exception ignored) {}
            mapView.getOverlayManager().add(startMarker);

            Marker endMarker = new Marker(mapView);
            endMarker.setPosition(last);
            endMarker.setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_CENTER);
            endMarker.setTitle("Kraj");
            try {
                android.graphics.drawable.Drawable icon = getResources().getDrawable(
                        org.osmdroid.library.R.drawable.marker_default, null);
                if (icon != null) {
                    icon.setTint(Color.parseColor("#FF0000"));
                    endMarker.setIcon(icon);
                }
            } catch (Exception ignored) {}
            mapView.getOverlayManager().add(endMarker);

            mapView.zoomToBoundingBox(boundingBox, true, 80);
            mapView.invalidate();
        } catch (Exception e) {
            mapView.setVisibility(View.GONE);
            showSnackbar("Map error: " + e.getMessage());
        }
    }

    private void showSnackbar(String message) {
        View v = getView();
        if (v != null) {
            Snackbar.make(v, message, Snackbar.LENGTH_LONG).show();
        }
    }
}
