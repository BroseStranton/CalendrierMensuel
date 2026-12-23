/*
 * Copyright 2013 Google Inc.
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.tobiaskuban.android.monthcalendarwidgetfoss;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.Resources;
import android.graphics.Color;
import android.os.Bundle;
import android.text.format.DateFormat;
import android.util.TypedValue;
import android.view.View;
import android.widget.RemoteViews;

import java.text.DateFormatSymbols;
import java.util.Calendar;

public class MonthCalendarWidget extends AppWidgetProvider {
    private static final String ACTION_PREVIOUS_MONTH
            = "com.tobiaskuban.android.monthcalendarwidgetfoss.action.PREVIOUS_MONTH";
    private static final String ACTION_NEXT_MONTH
            = "com.tobiaskuban.android.monthcalendarwidgetfoss.action.NEXT_MONTH";
    private static final String ACTION_RESET_MONTH
            = "com.tobiaskuban.android.monthcalendarwidgetfoss.action.RESET_MONTH";

    private static final String PREFS_NAME = "calendrier_mensuel";
    private static final String PREF_MONTH = "month";
    private static final String PREF_YEAR = "year";
    private static final String PREF_SET_AT = "set_at";

    // Parametres (voir SettingsActivity)
    static final String PREF_BG_ENABLED = "bg_enabled";            // defaut : oui
    static final String PREF_BG_TRANSPARENCY = "bg_transparency";  // defaut : 60 (%)
    static final String PREF_WEEKEND_COLORS = "weekend_colors";    // defaut : oui
    static final String PREF_WEEKEND_MODEL = "weekend_model";      // defaut : 1
    // Modeles de coloration des weekends
    static final int MODEL_DARK = 1;    // fonds sombres
    static final int MODEL_BRIGHT = 2;  // fonds vifs
    static final int MODEL_TEXT = 3;    // texte colore, sans fond
    static final String PREF_HEADER_LINE = "header_line";          // defaut : non
    static final int DEFAULT_TRANSPARENCY = 60;
    static final int MAX_TRANSPARENCY = 90;

    // Couleurs des colonnes du week-end : modele 1
    static final int SATURDAY_IN_MONTH = 0xFF2C3640;
    private static final int SATURDAY_OTHER_MONTH = 0xFF091523;
    static final int SUNDAY_IN_MONTH = 0xFF432726;
    private static final int SUNDAY_OTHER_MONTH = 0xFF240807;
    // Couleurs des modeles 2 (fond) et 3 (texte)
    static final int SATURDAY_BRIGHT = 0xFF427AFF;
    static final int SUNDAY_BRIGHT = 0xFFFF3033;

    // Taille normale du chiffre d'un jour (sp, voir styles.xml)
    private static final float DAY_TEXT_SIZE_SP = 18f;
    // Hauteur (dp) occupee par la barre du mois et la ligne des jours de la semaine
    private static final float HEADER_HEIGHT_DP = 16f + 32f;
    // Hauteur (dp) supposee du widget si Android ne la communique pas
    private static final float DEFAULT_WIDGET_HEIGHT_DP = 140f;

    @Override
    public void onUpdate(Context context, AppWidgetManager appWidgetManager, int[] appWidgetIds) {
        super.onUpdate(context, appWidgetManager, appWidgetIds);

        for (int appWidgetId : appWidgetIds) {
            drawWidget(context, appWidgetId);
        }
    }

    @Override
    public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);

        String action = intent.getAction();

        if (ACTION_PREVIOUS_MONTH.equals(action)) {
            changeMonth(context, -1);
        } else if (ACTION_NEXT_MONTH.equals(action)) {
            changeMonth(context, 1);
        } else if (ACTION_RESET_MONTH.equals(action)) {
            prefs(context).edit()
                    .remove(PREF_MONTH)
                    .remove(PREF_YEAR)
                    .remove(PREF_SET_AT)
                    .apply();
            redrawWidgets(context);
        } else if (Intent.ACTION_DATE_CHANGED.equals(action)
                || Intent.ACTION_TIME_CHANGED.equals(action)
                || Intent.ACTION_TIMEZONE_CHANGED.equals(action)) {
            // Changement de jour, d'heure ou de fuseau : on redessine
            // pour que la case "aujourd'hui" soit toujours correcte.
            redrawWidgets(context);
        }
    }

    static SharedPreferences prefs(Context context) {
        return context.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE);
    }

    /** Cree le PendingIntent qui envoie {@code action} a ce widget. */
    private static PendingIntent actionIntent(Context context, String action) {
        int flags = PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE;
        return PendingIntent.getBroadcast(context, 0,
                new Intent(context, MonthCalendarWidget.class).setAction(action),
                flags);
    }

    /**
     * Recule (delta negatif) ou avance (delta positif) le mois affiche
     * de {@code delta} mois, puis redessine tous les widgets.
     */
    private void changeMonth(Context context, int delta) {
        SharedPreferences sp = prefs(context);
        Calendar cal = Calendar.getInstance();
        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.MONTH, sp.getInt(PREF_MONTH, cal.get(Calendar.MONTH)));
        cal.set(Calendar.YEAR, sp.getInt(PREF_YEAR, cal.get(Calendar.YEAR)));
        cal.add(Calendar.MONTH, delta);
        sp.edit()
                .putInt(PREF_MONTH, cal.get(Calendar.MONTH))
                .putInt(PREF_YEAR, cal.get(Calendar.YEAR))
                .putLong(PREF_SET_AT, System.currentTimeMillis())
                .apply();
        redrawWidgets(context);
    }

    private void redrawWidgets(Context context) {
        refreshAll(context);
    }

    /** Redessine tous les widgets (appele aussi par la page de parametres). */
    static void refreshAll(Context context) {
        int[] appWidgetIds = AppWidgetManager.getInstance(context).getAppWidgetIds(
                new ComponentName(context, MonthCalendarWidget.class));
        for (int appWidgetId : appWidgetIds) {
            drawWidget(context, appWidgetId);
        }
    }

    /**
     * Retourne la taille (en dp) a appliquer aux chiffres des jours pour qu'ils
     * ne se chevauchent pas, ou -1 si la taille normale (styles.xml) convient.
     */
    private static float computeDayTextSizeDp(Resources res, Bundle options, int numWeeks) {
        // En portrait, la hauteur du widget est OPTION_APPWIDGET_MAX_HEIGHT
        float heightDp = 0;
        if (options != null) {
            heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MAX_HEIGHT);
            if (heightDp <= 0) {
                heightDp = options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_HEIGHT);
            }
        }
        if (heightDp <= 0) {
            heightDp = DEFAULT_WIDGET_HEIGHT_DP;
        }

        float rowDp = (heightDp - HEADER_HEIGHT_DP) / numWeeks;
        // Un chiffre mesure environ 0,72 fois sa taille : 1,1 x la hauteur de
        // ligne laisse un espace d'environ 20 % entre deux lignes.
        float maxSizeDp = Math.max(9f, rowDp * 1.1f);
        float normalSizeDp = DAY_TEXT_SIZE_SP * res.getConfiguration().fontScale;
        return maxSizeDp < normalSizeDp ? maxSizeDp : -1;
    }

    @Override
    public void onAppWidgetOptionsChanged(Context context, AppWidgetManager appWidgetManager,
            int appWidgetId, Bundle newOptions) {
        super.onAppWidgetOptionsChanged(context, appWidgetManager, appWidgetId, newOptions);
        drawWidget(context, appWidgetId);
    }

    /** Transparence enregistree (0 a 90 %, par pas de 5 %). */
    static int readTransparency(SharedPreferences sp) {
        int t = sp.getInt(PREF_BG_TRANSPARENCY, DEFAULT_TRANSPARENCY);
        t = Math.max(0, Math.min(MAX_TRANSPARENCY, t));
        return t - t % 5;
    }

    private static void drawWidget(Context context, int appWidgetId) {
        AppWidgetManager appWidgetManager = AppWidgetManager.getInstance(context);
        Resources res = context.getResources();
        Bundle widgetOptions = appWidgetManager.getAppWidgetOptions(appWidgetId);
        boolean shortMonthName = widgetOptions != null
                && widgetOptions.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH)
                        <= res.getInteger(R.integer.max_width_short_month_label_dp);

        SharedPreferences sp = prefs(context);
        RemoteViews rv = new RemoteViews(context.getPackageName(), R.layout.widget);

        // Arriere-plan noir : desactive = totalement transparent, sinon
        // l'opacite vaut (100 - transparence) %.
        int backgroundColor = Color.TRANSPARENT;
        if (sp.getBoolean(PREF_BG_ENABLED, true)) {
            int alpha = Math.round(255 * (100 - readTransparency(sp)) / 100f);
            backgroundColor = Color.argb(alpha, 0, 0, 0);
        }
        rv.setInt(R.id.widget_root, "setBackgroundColor", backgroundColor);
        // Trait blanc entre les jours et les dates
        rv.setViewVisibility(R.id.header_line,
                sp.getBoolean(PREF_HEADER_LINE, false) ? View.VISIBLE : View.GONE);
        boolean weekendColors = sp.getBoolean(PREF_WEEKEND_COLORS, true);
        int weekendModel = sp.getInt(PREF_WEEKEND_MODEL, MODEL_DARK);

        Calendar cal = Calendar.getInstance();
        int today = cal.get(Calendar.DAY_OF_YEAR);
        int todayYear = cal.get(Calendar.YEAR);
        int todayMonth = cal.get(Calendar.MONTH);

        int storedMonth = sp.getInt(PREF_MONTH, todayMonth);
        int storedYear = sp.getInt(PREF_YEAR, todayYear);
        long setAt = sp.getLong(PREF_SET_AT, System.currentTimeMillis());

        // Mois de la derniere ecriture et mois courant, en index absolu (an * 12 + mois)
        Calendar setCal = Calendar.getInstance();
        setCal.setTimeInMillis(setAt);
        int setYM = setCal.get(Calendar.YEAR) * 12 + setCal.get(Calendar.MONTH);
        int nowYM = todayYear * 12 + todayMonth;

        // Reinitialiser uniquement si le mois stocke est anterieur au mois reel
        // ET que la derniere ecriture des prefs date d'avant ce mois-ci
        // (changement de mois). Une navigation en arriere faite ce mois-ci
        // (ecriture du mois courant) est preservee.
        if (storedYear * 12 + storedMonth < nowYM && setYM < nowYM) {
            storedMonth = todayMonth;
            storedYear = todayYear;
            sp.edit()
                    .putInt(PREF_MONTH, storedMonth)
                    .putInt(PREF_YEAR, storedYear)
                    .putLong(PREF_SET_AT, System.currentTimeMillis())
                    .apply();
        }

        cal.set(Calendar.DAY_OF_MONTH, 1);
        cal.set(Calendar.MONTH, storedMonth);
        cal.set(Calendar.YEAR, storedYear);
        int thisMonth = cal.get(Calendar.MONTH);

        rv.setTextViewText(R.id.month_label, DateFormat.format(
                shortMonthName ? "MMM yy" : "MMMM yyyy", cal));

        int monthStartDayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
        // N'afficher que les semaines contenant au moins un jour du mois
        int numWeeks = ((monthStartDayOfWeek + 5) % 7
                + cal.getActualMaximum(Calendar.DAY_OF_MONTH) + 6) / 7;
        // Se replacer sur le lundi qui precede (ou est) le premier jour du mois
        cal.add(Calendar.DAY_OF_MONTH, -((monthStartDayOfWeek + 5) % 7));

        rv.removeAllViews(R.id.calendar);

        // Reduire la taille des chiffres si les lignes sont trop serrees
        // (6 semaines dans un widget peu haut) pour eviter le chevauchement.
        float dayTextSizeDp = computeDayTextSizeDp(res, widgetOptions, numWeeks);

        // Ligne d'en-tete : lundi a dimanche
        RemoteViews headerRowRv = new RemoteViews(context.getPackageName(),
                R.layout.row_header);
        String[] weekdayLabels = DateFormatSymbols.getInstance().getShortWeekdays();
        int[] week = { Calendar.MONDAY, Calendar.TUESDAY, Calendar.WEDNESDAY,
                      Calendar.THURSDAY, Calendar.FRIDAY, Calendar.SATURDAY, Calendar.SUNDAY };
        for (int day : week) {
            RemoteViews dayRv = new RemoteViews(context.getPackageName(), R.layout.cell_header);
            dayRv.setTextViewText(android.R.id.text1, weekdayLabels[day]);
            if (weekendColors && (day == Calendar.SATURDAY || day == Calendar.SUNDAY)) {
                boolean saturday = day == Calendar.SATURDAY;
                int brightColor = saturday ? SATURDAY_BRIGHT : SUNDAY_BRIGHT;
                if (weekendModel == MODEL_TEXT) {
                    dayRv.setTextColor(android.R.id.text1, brightColor);
                } else {
                    int darkColor = saturday ? SATURDAY_IN_MONTH : SUNDAY_IN_MONTH;
                    dayRv.setInt(android.R.id.text1, "setBackgroundColor",
                            weekendModel == MODEL_BRIGHT ? brightColor : darkColor);
                }
            }
            headerRowRv.addView(R.id.row_container, dayRv);
        }
        rv.addView(R.id.calendar, headerRowRv);

        for (int weekIndex = 0; weekIndex < numWeeks; weekIndex++) {
            RemoteViews rowRv = new RemoteViews(context.getPackageName(), R.layout.row_week);
            for (int day = 0; day < 7; day++) {
                boolean inMonth = cal.get(Calendar.MONTH) == thisMonth;
                boolean isToday = inMonth
                        && cal.get(Calendar.YEAR) == todayYear
                        && cal.get(Calendar.DAY_OF_YEAR) == today;

                int cellLayoutResId = R.layout.cell_day;
                if (isToday) {
                    cellLayoutResId = R.layout.cell_today;
                } else if (inMonth) {
                    cellLayoutResId = R.layout.cell_day_this_month;
                }
                RemoteViews cellRv = new RemoteViews(context.getPackageName(), cellLayoutResId);
                // Les jours du mois precedent / suivant ne sont pas affiches :
                // la case reste vide.
                cellRv.setTextViewText(android.R.id.text1,
                        inMonth ? Integer.toString(cal.get(Calendar.DAY_OF_MONTH)) : "");

                // Colorer le week-end. La case d'aujourd'hui reste inchangee, ainsi
                // que les cases vides de la derniere ligne.
                int dayOfWeek = cal.get(Calendar.DAY_OF_WEEK);
                boolean saturday = dayOfWeek == Calendar.SATURDAY;
                boolean weekend = saturday || dayOfWeek == Calendar.SUNDAY;
                boolean emptyLastRowCell = !inMonth && weekIndex == numWeeks - 1;
                if (weekendColors && weekend && !isToday && !emptyLastRowCell) {
                    int brightColor = saturday ? SATURDAY_BRIGHT : SUNDAY_BRIGHT;
                    if (weekendModel == MODEL_TEXT) {
                        cellRv.setTextColor(android.R.id.text1, brightColor);
                    } else if (weekendModel == MODEL_BRIGHT) {
                        // Les cases vides restent sans fond
                        if (inMonth) {
                            cellRv.setInt(android.R.id.text1, "setBackgroundColor", brightColor);
                        }
                    } else {
                        int darkColor;
                        if (inMonth) {
                            darkColor = saturday ? SATURDAY_IN_MONTH : SUNDAY_IN_MONTH;
                        } else {
                            darkColor = saturday ? SATURDAY_OTHER_MONTH : SUNDAY_OTHER_MONTH;
                        }
                        cellRv.setInt(android.R.id.text1, "setBackgroundColor", darkColor);
                    }
                }
                if (dayTextSizeDp > 0) {
                    cellRv.setTextViewTextSize(android.R.id.text1,
                            TypedValue.COMPLEX_UNIT_DIP, dayTextSizeDp);
                }
                rowRv.addView(R.id.row_container, cellRv);
                cal.add(Calendar.DAY_OF_MONTH, 1);
            }
            rv.addView(R.id.calendar, rowRv);
        }

        rv.setOnClickPendingIntent(R.id.prev_month_button,
                actionIntent(context, ACTION_PREVIOUS_MONTH));
        rv.setOnClickPendingIntent(R.id.next_month_button,
                actionIntent(context, ACTION_NEXT_MONTH));
        rv.setOnClickPendingIntent(R.id.month_label,
                actionIntent(context, ACTION_RESET_MONTH));
        rv.setOnClickPendingIntent(R.id.settings_button, PendingIntent.getActivity(context, 1,
                new Intent(context, SettingsActivity.class),
                PendingIntent.FLAG_UPDATE_CURRENT | PendingIntent.FLAG_IMMUTABLE));

        appWidgetManager.updateAppWidget(appWidgetId, rv);
    }
}
