package com.example.projekatmr;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.RecyclerView;

import com.example.projekatmr.data.AppDatabase;
import com.example.projekatmr.data.models.ActivityRecord;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.LinearProgressIndicator;
import com.google.android.material.textfield.MaterialAutoCompleteTextView;

import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class HomeFragment extends Fragment {

    private AppDatabase database;
    private ActivityHistoryAdapter adapter;
    private TextView dailyGoalText;
    private LinearProgressIndicator dailyProgress;
    private MaterialAutoCompleteTextView filterType, sortBy;
    private String currentFilter = "Sve";
    private String currentSort = "Datum (novije)";
    private List<ActivityRecord> allRecords = new ArrayList<>();

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_home, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        database = AppDatabase.getInstance(requireContext());

        MaterialButton btnStartWorkout = view.findViewById(R.id.btn_start_workout);
        btnStartWorkout.setOnClickListener(v -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).switchToTracking();
            }
        });

        dailyGoalText = view.findViewById(R.id.daily_goal_text);
        dailyProgress = view.findViewById(R.id.daily_progress);

        RecyclerView recyclerView = view.findViewById(R.id.history_recycler);
        adapter = new ActivityHistoryAdapter(null, record -> {
            if (getActivity() instanceof MainActivity) {
                ((MainActivity) getActivity()).showActivityDetail(record);
            }
        });
        recyclerView.setAdapter(adapter);

        filterType = view.findViewById(R.id.filter_type);
        filterType.setText(getString(R.string.filter_all), false);
        sortBy = view.findViewById(R.id.sort_by);
        sortBy.setText(getString(R.string.sort_date_desc), false);

        String[] sortOptions = {
                getString(R.string.sort_date_desc),
                getString(R.string.sort_date_asc),
                getString(R.string.sort_duration_desc),
                getString(R.string.sort_duration_asc)
        };
        ArrayAdapter<String> sortAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, sortOptions);
        sortBy.setAdapter(sortAdapter);

        filterType.setOnItemClickListener((parent, v, position, id) -> {
            currentFilter = filterType.getText().toString();
            applyFilterAndSort();
        });

        sortBy.setOnItemClickListener((parent, v, position, id) -> {
            currentSort = sortBy.getText().toString();
            applyFilterAndSort();
        });

        loadData();
    }

    private void loadData() {
        new Thread(() -> {
            allRecords = database.activityDao().getAll();
            List<ActivityRecord> todayRecords = database.activityDao().getActivitiesForDay(getTodayStart(), getTodayEnd());
            List<String> types = database.activityDao().getAllActivityTypes();

            if (getActivity() != null) {
                getActivity().runOnUiThread(() -> {
                    updateDailyProgress(todayRecords);
                    setupFilterDropdown(types);
                    applyFilterAndSort();
                });
            }
        }).start();
    }

    private void setupFilterDropdown(List<String> types) {
        List<String> filterOptions = new ArrayList<>();
        filterOptions.add("Sve");
        filterOptions.addAll(types);
        ArrayAdapter<String> filterAdapter = new ArrayAdapter<>(requireContext(),
                android.R.layout.simple_dropdown_item_1line, filterOptions);
        filterType.setAdapter(filterAdapter);
        filterType.setText("Sve", false);
    }

    private void applyFilterAndSort() {
        List<ActivityRecord> filtered = new ArrayList<>();

        for (ActivityRecord r : allRecords) {
            if (currentFilter.equals("Sve") || r.getActivityType().equals(currentFilter)) {
                filtered.add(r);
            }
        }

        String dateDesc = getString(R.string.sort_date_desc);
        String dateAsc = getString(R.string.sort_date_asc);
        String durDesc = getString(R.string.sort_duration_desc);
        String durAsc = getString(R.string.sort_duration_asc);

        if (currentSort.equals(dateDesc)) {
            Collections.sort(filtered, (a, b) -> Long.compare(b.getEndTime(), a.getEndTime()));
        } else if (currentSort.equals(dateAsc)) {
            Collections.sort(filtered, (a, b) -> Long.compare(a.getEndTime(), b.getEndTime()));
        } else if (currentSort.equals(durDesc)) {
            Collections.sort(filtered, (a, b) -> Long.compare(b.getDurationMillis(), a.getDurationMillis()));
        } else if (currentSort.equals(durAsc)) {
            Collections.sort(filtered, (a, b) -> Long.compare(a.getDurationMillis(), b.getDurationMillis()));
        }

        adapter.updateData(filtered);
    }

    private void updateDailyProgress(List<ActivityRecord> todayRecords) {
        SharedPreferences prefs = requireContext().getSharedPreferences("user_settings", 0);
        int goalMinutes = prefs.getInt("daily_goal_minutes", 30);
        long goalMillis = goalMinutes * 60 * 1000L;

        long totalTodayMillis = 0;
        for (ActivityRecord record : todayRecords) {
            totalTodayMillis += record.getDurationMillis();
        }

        int progressPercent = goalMillis > 0 ? (int) (totalTodayMillis * 100 / goalMillis) : 0;
        if (progressPercent > 100) progressPercent = 100;

        dailyProgress.setProgress(progressPercent);

        int hours = (int) (totalTodayMillis / 3600000);
        int mins = (int) ((totalTodayMillis % 3600000) / 60000);
        String elapsedStr = String.format(Locale.getDefault(), "%d:%02d", hours, mins);
        dailyGoalText.setText(elapsedStr + " / " + goalMinutes + " min");
    }

    private long getTodayStart() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 0);
        cal.set(Calendar.MINUTE, 0);
        cal.set(Calendar.SECOND, 0);
        cal.set(Calendar.MILLISECOND, 0);
        return cal.getTimeInMillis();
    }

    private long getTodayEnd() {
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.HOUR_OF_DAY, 23);
        cal.set(Calendar.MINUTE, 59);
        cal.set(Calendar.SECOND, 59);
        cal.set(Calendar.MILLISECOND, 999);
        return cal.getTimeInMillis();
    }

    @Override
    public void onResume() {
        super.onResume();
        loadData();
    }
}
