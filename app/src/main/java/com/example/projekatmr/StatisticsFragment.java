package com.example.projekatmr;

import android.content.SharedPreferences;
import android.content.res.TypedArray;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.GridLayout;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.example.projekatmr.data.AppDatabase;
import com.example.projekatmr.data.models.ActivityTypeCount;
import com.example.projekatmr.data.models.DailyStatEntry;
import com.github.mikephil.charting.charts.BarChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.BarData;
import com.github.mikephil.charting.data.BarDataSet;
import com.github.mikephil.charting.data.BarEntry;
import com.github.mikephil.charting.components.AxisBase;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.formatter.ValueFormatter;

import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Date;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class StatisticsFragment extends Fragment {

    private BarChart dailyBarChart;
    private BarChart topTypesBarChart;
    private TextView tvNoData;
    private GridLayout grid28Days;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_statistics, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        dailyBarChart = view.findViewById(R.id.daily_bar_chart);
        topTypesBarChart = view.findViewById(R.id.top_types_bar_chart);
        tvNoData = view.findViewById(R.id.tv_no_data);
        grid28Days = view.findViewById(R.id.grid_28_days);

        loadData();
    }

    private void loadData() {
        new Thread(() -> {
            AppDatabase db = AppDatabase.getInstance(requireContext());

            SharedPreferences prefs = requireContext().getSharedPreferences("user_settings", 0);
            int dailyGoalMinutes = prefs.getInt("daily_goal_minutes", 30);
            long dailyGoalMillis = dailyGoalMinutes * 60000L;

            Calendar cal = Calendar.getInstance(java.util.TimeZone.getTimeZone("UTC"));
            cal.set(Calendar.HOUR_OF_DAY, 0);
            cal.set(Calendar.MINUTE, 0);
            cal.set(Calendar.SECOND, 0);
            cal.set(Calendar.MILLISECOND, 0);

            long todayUtcMidnight = cal.getTimeInMillis();
            long sevenDaysAgo = todayUtcMidnight - 6L * 24 * 60 * 60 * 1000;

            long twentyEightDaysAgo = todayUtcMidnight - 27L * 24 * 60 * 60 * 1000;

            List<DailyStatEntry> dailyStats = db.activityDao().getDailyStats(sevenDaysAgo);
            List<ActivityTypeCount> topTypes = db.activityDao().getTopActivityTypes();
            List<DailyStatEntry> all28Stats = db.activityDao().getDailyStats(twentyEightDaysAgo);

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    boolean hasDailyData = dailyStats != null && !dailyStats.isEmpty();
                    boolean hasTypeData = topTypes != null && !topTypes.isEmpty();

                    if (hasDailyData) {
                        setupDailyChart(dailyStats, todayUtcMidnight);
                    }
                    if (hasTypeData) {
                        setupTopTypesChart(topTypes);
                    }
                    if (!hasDailyData && !hasTypeData) {
                        tvNoData.setVisibility(View.VISIBLE);
                        dailyBarChart.setVisibility(View.GONE);
                        topTypesBarChart.setVisibility(View.GONE);
                    }

                    setup28DayGrid(all28Stats, dailyGoalMillis, todayUtcMidnight);
                });
            }
        }).start();
    }

    private void setupDailyChart(List<DailyStatEntry> stats, long todayUtcMidnight) {
        SimpleDateFormat dayFormat = new SimpleDateFormat("EEE", Locale.getDefault());

        Map<Long, Long> dayMap = new HashMap<>();
        for (DailyStatEntry entry : stats) {
            dayMap.put(entry.dayGroup, entry.totalDuration);
        }

        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        long todayGroup = todayUtcMidnight / 86400000;
        long startGroup = todayGroup - 6;

        for (int i = 0; i < 7; i++) {
            long currentGroup = startGroup + i;
            long duration = dayMap.containsKey(currentGroup) ? dayMap.get(currentGroup) : 0;
            float minutes = duration / 60000f;
            entries.add(new BarEntry(i, minutes));

            Date date = new Date(currentGroup * 86400000);
            String label = dayFormat.format(date);
            labels.add(label);
        }

        int primaryColor = getThemedPrimaryColor();
        BarDataSet dataSet = new BarDataSet(entries, getString(R.string.stats_daily_chart));
        dataSet.setColor(primaryColor);
        dataSet.setValueTextSize(10f);
        dataSet.setValueTextColor(getThemedTextColor());
        dataSet.setDrawValues(true);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.6f);

        dailyBarChart.setData(data);
        dailyBarChart.setFitBars(true);
        dailyBarChart.setDrawGridBackground(false);
        dailyBarChart.getDescription().setEnabled(false);
        dailyBarChart.getLegend().setEnabled(false);
        dailyBarChart.setTouchEnabled(false);
        dailyBarChart.setPinchZoom(false);
        dailyBarChart.setScaleEnabled(false);
        dailyBarChart.setDoubleTapToZoomEnabled(false);
        dailyBarChart.animateY(500);

        XAxis xAxis = dailyBarChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(true);
        xAxis.setTypeface(Typeface.DEFAULT_BOLD);
        xAxis.setTextSize(11f);
        xAxis.setTextColor(getThemedTextColor());

        YAxis leftAxis = dailyBarChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setGridColor(Color.LTGRAY);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setTextColor(getThemedTextColor());
        leftAxis.setValueFormatter(new ValueFormatter() {
            @Override
            public String getAxisLabel(float value, AxisBase axis) {
                return String.format(Locale.US, "%.0f", value);
            }
        });
        leftAxis.setDrawAxisLine(false);

        dailyBarChart.getAxisRight().setEnabled(false);

        dailyBarChart.invalidate();
    }

    private void setupTopTypesChart(List<ActivityTypeCount> types) {
        List<BarEntry> entries = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        int primaryColor = getThemedPrimaryColor();

        for (int i = 0; i < types.size(); i++) {
            ActivityTypeCount tc = types.get(i);
            entries.add(new BarEntry(i, tc.count));
            labels.add(tc.activityType);
        }

        BarDataSet dataSet = new BarDataSet(entries, getString(R.string.stats_top_types));
        dataSet.setColor(primaryColor);
        dataSet.setValueTextSize(12f);
        dataSet.setValueTextColor(getThemedTextColor());
        dataSet.setDrawValues(true);

        BarData data = new BarData(dataSet);
        data.setBarWidth(0.6f);

        topTypesBarChart.setData(data);
        topTypesBarChart.setFitBars(true);
        topTypesBarChart.setDrawGridBackground(false);
        topTypesBarChart.getDescription().setEnabled(false);
        topTypesBarChart.getLegend().setEnabled(false);
        topTypesBarChart.setTouchEnabled(false);
        topTypesBarChart.setPinchZoom(false);
        topTypesBarChart.setScaleEnabled(false);
        topTypesBarChart.setDoubleTapToZoomEnabled(false);
        topTypesBarChart.animateY(500);

        XAxis xAxis = topTypesBarChart.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setGranularity(1f);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(true);
        xAxis.setTypeface(Typeface.DEFAULT_BOLD);
        xAxis.setTextSize(11f);
        xAxis.setTextColor(getThemedTextColor());

        YAxis leftAxis = topTypesBarChart.getAxisLeft();
        leftAxis.setDrawGridLines(true);
        leftAxis.setGridColor(Color.LTGRAY);
        leftAxis.setAxisMinimum(0f);
        leftAxis.setTextColor(getThemedTextColor());
        leftAxis.setDrawAxisLine(false);

        topTypesBarChart.getAxisRight().setEnabled(false);

        topTypesBarChart.invalidate();
    }

    private int getThemedPrimaryColor() {
        if (getActivity() != null) {
            int[] attrs = {android.R.attr.colorPrimary};
            TypedArray ta = getActivity().obtainStyledAttributes(attrs);
            int color = ta.getColor(0, Color.parseColor("#8BC34A"));
            ta.recycle();
            return color;
        }
        return Color.parseColor("#8BC34A");
    }

    private int getThemedTextColor() {
        if (getActivity() != null) {
            int[] attrs = {android.R.attr.textColorPrimary};
            TypedArray ta = getActivity().obtainStyledAttributes(attrs);
            int color = ta.getColor(0, Color.BLACK);
            ta.recycle();
            return color;
        }
        return Color.BLACK;
    }

    private void setup28DayGrid(List<DailyStatEntry> stats, long dailyGoalMillis, long todayUtcMidnight) {
        Map<Long, Long> dayMap = new HashMap<>();
        for (DailyStatEntry entry : stats) {
            dayMap.put(entry.dayGroup, entry.totalDuration);
        }

        int screenWidth = getResources().getDisplayMetrics().widthPixels;
        float density = getResources().getDisplayMetrics().density;
        int outerPadding = (int) (16 * density + 0.5f);
        int innerPadding = (int) (16 * density + 0.5f);
        int margin = (int) (2 * density + 0.5f);
        int totalPadding = 2 * (outerPadding + innerPadding);
        int availableWidth = screenWidth - totalPadding - 14 * margin;
        int cellSize = availableWidth / 7;

        long gridStartGroup = todayUtcMidnight - 27L * 24 * 60 * 60 * 1000;

        for (int i = 0; i < 28; i++) {
            long dayGroup = gridStartGroup / 86400000 + i;

            int row = i / 7;
            int col = i % 7;

            long duration = dayMap.containsKey(dayGroup) ? dayMap.get(dayGroup) : 0;

            int bgColor;
            if (duration == 0) {
                bgColor = Color.parseColor("#F44336");
            } else if (duration < dailyGoalMillis) {
                bgColor = Color.parseColor("#FFC107");
            } else {
                bgColor = Color.parseColor("#4CAF50");
            }

            View cell = new View(requireContext());
            cell.setBackgroundColor(bgColor);

            GridLayout.LayoutParams params = new GridLayout.LayoutParams();
            params.rowSpec = GridLayout.spec(row);
            params.columnSpec = GridLayout.spec(col);
            params.width = cellSize;
            params.height = cellSize;
            params.setMargins(margin, margin, margin, margin);
            cell.setLayoutParams(params);

            grid28Days.addView(cell);
        }
    }
}
