package com.tobiaskuban.android.monthcalendarwidgetfoss;

import android.app.Activity;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.view.View;
import android.widget.CompoundButton;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Page de parametres du widget : arriere-plan (activation + transparence)
 * et coloration des weekends. Chaque changement est enregistre tout de suite
 * et le widget est redessine.
 */
public class SettingsActivity extends Activity {
    private static final int STEP = 5;

    private Switch switchBackground;
    private View transparencyRow;
    private SeekBar seekTransparency;
    private TextView transparencyValue;
    private Switch switchWeekend;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        switchBackground = (Switch) findViewById(R.id.switch_background);
        transparencyRow = findViewById(R.id.transparency_row);
        seekTransparency = (SeekBar) findViewById(R.id.seek_transparency);
        transparencyValue = (TextView) findViewById(R.id.transparency_value);
        switchWeekend = (Switch) findViewById(R.id.switch_weekend);

        // Le slider va de 0 a 90 % par pas de 5 % : 19 positions (0 a 18)
        seekTransparency.setMax(MonthCalendarWidget.MAX_TRANSPARENCY / STEP);

        final SharedPreferences sp = MonthCalendarWidget.prefs(this);

        boolean backgroundOn = sp.getBoolean(MonthCalendarWidget.PREF_BG_ENABLED, true);
        int transparency = MonthCalendarWidget.readTransparency(sp);

        switchBackground.setChecked(backgroundOn);
        seekTransparency.setProgress(transparency / STEP);
        transparencyValue.setText(transparency + " %");
        switchWeekend.setChecked(sp.getBoolean(MonthCalendarWidget.PREF_WEEKEND_COLORS, true));
        updateSliderEnabled(backgroundOn);

        switchBackground.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                sp.edit().putBoolean(MonthCalendarWidget.PREF_BG_ENABLED, checked).apply();
                updateSliderEnabled(checked);
                MonthCalendarWidget.refreshAll(SettingsActivity.this);
            }
        });

        switchWeekend.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                sp.edit().putBoolean(MonthCalendarWidget.PREF_WEEKEND_COLORS, checked).apply();
                MonthCalendarWidget.refreshAll(SettingsActivity.this);
            }
        });

        seekTransparency.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                int value = progress * STEP;
                transparencyValue.setText(value + " %");
                sp.edit().putInt(MonthCalendarWidget.PREF_BG_TRANSPARENCY, value).apply();
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                // On ne redessine le widget qu'au relachement du doigt
                MonthCalendarWidget.refreshAll(SettingsActivity.this);
            }
        });
    }

    @Override
    protected void onPause() {
        super.onPause();
        // Securite : le widget reflete toujours les derniers reglages
        MonthCalendarWidget.refreshAll(this);
    }

    /** Grise le slider (et son libelle) quand l'arriere-plan est desactive. */
    private void updateSliderEnabled(boolean enabled) {
        seekTransparency.setEnabled(enabled);
        transparencyRow.setAlpha(enabled ? 1f : 0.4f);
    }
}
