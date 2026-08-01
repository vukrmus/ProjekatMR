package com.example.projekatmr;

import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.EditText;
import android.widget.RadioButton;
import android.widget.RadioGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;

import com.google.android.material.button.MaterialButton;
import com.google.android.material.button.MaterialButtonToggleGroup;

public class SettingsFragment extends Fragment {

    private SharedPreferences prefs;
    private EditText etName, etSurname, etHeight, etWeight, etDailyGoal;
    private RadioGroup radioGender;
    private RadioButton radioMale, radioFemale;
    private MaterialButtonToggleGroup languageToggle, unitToggle;

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_settings, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        prefs = requireContext().getSharedPreferences("user_settings", 0);

        etName = view.findViewById(R.id.et_name);
        etSurname = view.findViewById(R.id.et_surname);
        etHeight = view.findViewById(R.id.et_height);
        etWeight = view.findViewById(R.id.et_weight);
        etDailyGoal = view.findViewById(R.id.et_daily_goal);
        radioGender = view.findViewById(R.id.radio_gender);
        radioMale = view.findViewById(R.id.radio_male);
        radioFemale = view.findViewById(R.id.radio_female);

        languageToggle = view.findViewById(R.id.language_toggle);
        unitToggle = view.findViewById(R.id.unit_toggle);

        loadSettings();

        MaterialButton btnSave = view.findViewById(R.id.btn_save_settings);
        btnSave.setOnClickListener(v -> saveSettings());
    }

    private void loadSettings() {
        etName.setText(prefs.getString("name", ""));
        etSurname.setText(prefs.getString("surname", ""));

        int height = prefs.getInt("height", 0);
        if (height > 0) {
            etHeight.setText(String.valueOf(height));
        }

        float weight = prefs.getFloat("weight", 0);
        if (weight > 0) {
            etWeight.setText(String.valueOf(weight));
        }

        int dailyGoal = prefs.getInt("daily_goal_minutes", 30);
        etDailyGoal.setText(String.valueOf(dailyGoal));

        String gender = prefs.getString("gender", "");
        if (gender.equals("Muško")) {
            radioMale.setChecked(true);
        } else if (gender.equals("Žensko")) {
            radioFemale.setChecked(true);
        }

        String lang = prefs.getString("app_language", "sr");
        languageToggle.check(lang.equals("en") ? R.id.lang_en : R.id.lang_sr);

        String unit = prefs.getString("unit", "km");
        unitToggle.check(unit.equals("mi") ? R.id.unit_mi : R.id.unit_km);
    }

    private void saveSettings() {
        String name = etName.getText().toString().trim();
        String surname = etSurname.getText().toString().trim();
        String heightStr = etHeight.getText().toString().trim();
        String weightStr = etWeight.getText().toString().trim();
        String dailyGoalStr = etDailyGoal.getText().toString().trim();

        int selectedId = radioGender.getCheckedRadioButtonId();
        String gender = "";
        if (selectedId == R.id.radio_male) {
            gender = "Muško";
        } else if (selectedId == R.id.radio_female) {
            gender = "Žensko";
        }

        String langCode = languageToggle.getCheckedButtonId() == R.id.lang_en ? "en" : "sr";

        String unit = unitToggle.getCheckedButtonId() == R.id.unit_mi ? "mi" : "km";

        SharedPreferences.Editor editor = prefs.edit();
        editor.putString("name", name);
        editor.putString("surname", surname);

        int height = 0;
        if (!heightStr.isEmpty()) {
            try {
                height = Integer.parseInt(heightStr);
            } catch (NumberFormatException ignored) {}
        }
        editor.putInt("height", height);

        float weight = 0;
        if (!weightStr.isEmpty()) {
            try {
                weight = Float.parseFloat(weightStr);
            } catch (NumberFormatException ignored) {}
        }
        editor.putFloat("weight", weight);

        int dailyGoal = 30;
        if (!dailyGoalStr.isEmpty()) {
            try {
                dailyGoal = Integer.parseInt(dailyGoalStr);
            } catch (NumberFormatException ignored) {}
        }
        if (dailyGoal <= 0) dailyGoal = 30;
        editor.putInt("daily_goal_minutes", dailyGoal);

        editor.putString("gender", gender);
        editor.putString("unit", unit);

        boolean langChanged = !prefs.getString("app_language", "sr").equals(langCode);
        editor.putString("app_language", langCode);

        if (langChanged) {
            editor.commit();
            Toast.makeText(getContext(), getString(R.string.settings_saved_toast), Toast.LENGTH_SHORT).show();
            if (getActivity() != null) getActivity().recreate();
        } else {
            editor.apply();
            Toast.makeText(getContext(), getString(R.string.settings_saved_toast), Toast.LENGTH_SHORT).show();
        }
    }
}
