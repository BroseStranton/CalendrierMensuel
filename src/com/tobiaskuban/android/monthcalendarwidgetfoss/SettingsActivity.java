package com.tobiaskuban.android.monthcalendarwidgetfoss;

import android.app.Activity;
import android.content.SharedPreferences;
import android.graphics.PorterDuff;
import android.os.Bundle;
import android.view.View;
import android.widget.CheckBox;
import android.widget.CompoundButton;
import android.widget.RadioButton;
import android.widget.SeekBar;
import android.widget.TextView;

/**
 * Page de parametres du widget : arriere-plan (activation + transparence)
 * et coloration des weekends (activation + modele), trait sous les jours. Chaque changement est enregistre tout de suite
 * et le widget est redessine.
 */
public class SettingsActivity extends Activity {
    private static final int STEP = 5;

    private CheckBox checkBackground;
    private View transparencyRow;
    private SeekBar seekTransparency;
    private TextView transparencyValue;
    private CheckBox checkWeekend;
    private CheckBox checkHeaderLine;
    private View weekendModels;
    // Dans l'ordre : modeles 1, 2 et 3
    private final RadioButton[] radioModels = new RadioButton[3];

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_settings);

        checkBackground = (CheckBox) findViewById(R.id.check_background);
        transparencyRow = findViewById(R.id.transparency_row);
        seekTransparency = (SeekBar) findViewById(R.id.seek_transparency);
        transparencyValue = (TextView) findViewById(R.id.transparency_value);
        checkWeekend = (CheckBox) findViewById(R.id.check_weekend);

        checkHeaderLine = (CheckBox) findViewById(R.id.check_header_line);

        // Le slider va de 0 a 90 % par pas de 5 % : 19 positions (0 a 18)
        seekTransparency.setMax(MonthCalendarWidget.MAX_TRANSPARENCY / STEP);

        final SharedPreferences sp = MonthCalendarWidget.prefs(this);

        boolean backgroundOn = sp.getBoolean(MonthCalendarWidget.PREF_BG_ENABLED, true);
        int transparency = MonthCalendarWidget.readTransparency(sp);

        checkBackground.setChecked(backgroundOn);
        seekTransparency.setProgress(transparency / STEP);
        transparencyValue.setText(transparency + " %");
        checkWeekend.setChecked(sp.getBoolean(MonthCalendarWidget.PREF_WEEKEND_COLORS, true));
        checkHeaderLine.setChecked(sp.getBoolean(MonthCalendarWidget.PREF_HEADER_LINE, false));
        updateSliderEnabled(backgroundOn);

        setUpModels(sp);

        checkBackground.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                sp.edit().putBoolean(MonthCalendarWidget.PREF_BG_ENABLED, checked).apply();
                updateSliderEnabled(checked);
                MonthCalendarWidget.refreshAll(SettingsActivity.this);
            }
        });

        checkWeekend.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                sp.edit().putBoolean(MonthCalendarWidget.PREF_WEEKEND_COLORS, checked).apply();
                updateModelsEnabled(checked);
                MonthCalendarWidget.refreshAll(SettingsActivity.this);
            }
        });

        checkHeaderLine.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(CompoundButton button, boolean checked) {
                sp.edit().putBoolean(MonthCalendarWidget.PREF_HEADER_LINE, checked).apply();
                MonthCalendarWidget.refreshAll(SettingsActivity.this);
            }
        });

        findViewById(R.id.button_close).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });

        // Reinitialiser : valeurs par defaut (les ecouteurs enregistrent et redessinent)
        findViewById(R.id.button_reset).setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                checkBackground.setChecked(true);
                checkWeekend.setChecked(true);
                checkHeaderLine.setChecked(false);
                selectModel(sp, MonthCalendarWidget.MODEL_DARK);
                seekTransparency.setProgress(MonthCalendarWidget.DEFAULT_TRANSPARENCY / STEP);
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

    /** Prepare les trois lignes de choix du modele de coloration. */
    private void setUpModels(final SharedPreferences sp) {
        weekendModels = findViewById(R.id.weekend_models);
        int[] rows = { R.id.row_model_1, R.id.row_model_2, R.id.row_model_3 };
        int[] radios = { R.id.radio_model_1, R.id.radio_model_2, R.id.radio_model_3 };
        for (int i = 0; i < radios.length; i++) {
            final int model = i + 1;
            radioModels[i] = (RadioButton) findViewById(radios[i]);
            findViewById(rows[i]).setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    // La ligne reste cliquable meme grisee : on ignore alors le clic
                    if (checkWeekend.isChecked()) {
                        selectModel(sp, model);
                        MonthCalendarWidget.refreshAll(SettingsActivity.this);
                    }
                }
            });
        }

        // Apercus : memes couleurs que celles du widget
        colorDot(R.id.dot_saturday_1, MonthCalendarWidget.SATURDAY_IN_MONTH);
        colorDot(R.id.dot_sunday_1, MonthCalendarWidget.SUNDAY_IN_MONTH);
        colorDot(R.id.dot_saturday_2, MonthCalendarWidget.SATURDAY_BRIGHT);
        colorDot(R.id.dot_sunday_2, MonthCalendarWidget.SUNDAY_BRIGHT);
        ((TextView) findViewById(R.id.text_saturday))
                .setTextColor(MonthCalendarWidget.SATURDAY_BRIGHT);
        ((TextView) findViewById(R.id.text_sunday))
                .setTextColor(MonthCalendarWidget.SUNDAY_BRIGHT);

        showSelectedModel(sp.getInt(MonthCalendarWidget.PREF_WEEKEND_MODEL,
                MonthCalendarWidget.MODEL_DARK));
        updateModelsEnabled(checkWeekend.isChecked());
    }

    private void colorDot(int viewId, int color) {
        findViewById(viewId).getBackground().mutate()
                .setColorFilter(color, PorterDuff.Mode.SRC_IN);
    }

    private void selectModel(SharedPreferences sp, int model) {
        sp.edit().putInt(MonthCalendarWidget.PREF_WEEKEND_MODEL, model).apply();
        showSelectedModel(model);
    }

    private void showSelectedModel(int model) {
        for (int i = 0; i < radioModels.length; i++) {
            radioModels[i].setChecked(i + 1 == model);
        }
    }

    /** Grise les modeles quand la coloration des weekends est desactivee. */
    private void updateModelsEnabled(boolean enabled) {
        for (RadioButton radio : radioModels) {
            radio.setEnabled(enabled);
        }
        weekendModels.setAlpha(enabled ? 1f : 0.4f);
    }

    /** Grise le slider (et son libelle) quand l'arriere-plan est desactive. */
    private void updateSliderEnabled(boolean enabled) {
        seekTransparency.setEnabled(enabled);
        transparencyRow.setAlpha(enabled ? 1f : 0.4f);
    }
}
