package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.graphics.drawable.Drawable;
import android.view.View;
import android.view.ViewGroup;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;

/**
 * The row of small buttons under the clock (home_shortcuts, or picked in Launcher settings > Home shortcuts). Each one
 * is an app_keys target: an action word such as blue_light or screensaver, an input, or an app. Without any, no row
 * is made and Home stays as it was. The choice made on the TV has a preference file of its own, like the remote buttons.
 */
final class HomeShortcuts {
    static final int MAX = 5;
    private static final String PREFS = "home_shortcuts";
    private static final String KEY = "targets";

    private HomeShortcuts() { }

    /** The buttons picked on the TV (none at all counts as a choice), or else the theme's. */
    static List<String> load(Context ctx, List<String> theme) {
        SharedPreferences prefs = ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        return clean(prefs.contains(KEY) ? Arrays.asList(prefs.getString(KEY, "").split("\n")) : theme);
    }

    /** Each target once, without blanks, MAX at most. */
    static List<String> clean(List<String> targets) {
        LinkedHashSet<String> kept = new LinkedHashSet<>();
        for (String target : targets) {
            if (target != null && !target.trim().isEmpty() && kept.size() < MAX) kept.add(target.trim());
        }
        return new ArrayList<>(kept);
    }

    /** Adds the row under the header and returns its buttons, in order; empty when there is nothing to show. */
    static List<View> addTo(Activity activity, View header, List<String> targets) {
        List<View> buttons = new ArrayList<>();
        if (targets.isEmpty()) return buttons;
        float density = activity.getResources().getDisplayMetrics().density;
        LinearLayout row = new LinearLayout(activity);
        row.setClipChildren(false);
        row.setClipToPadding(false);
        for (String target : targets) {
            TextView button = (TextView) activity.getLayoutInflater().inflate(R.layout.home_shortcut, row, false);
            button.setId(View.generateViewId());
            button.setText(RemoteButtonsDialog.label(activity, target));
            setIcon(button, target);
            button.setOnClickListener(v -> {
                if (!RemoteKeys.BLUE_LIGHT.equals(target)) {
                    RemoteKeys.launch(activity, target);
                    return;
                }
                BlueLight.toggle(state -> {
                    showBlueLight(button, state);
                    if (state == BlueLight.UNKNOWN) {
                        Toast.makeText(activity, R.string.not_available, Toast.LENGTH_SHORT).show();
                    }
                });
            });
            button.setTag(target);
            if (!buttons.isEmpty()) {
                ((LinearLayout.LayoutParams) button.getLayoutParams()).setMarginStart(Math.round(10 * density));
            }
            row.addView(button);
            buttons.add(button);
        }
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        lp.topMargin = Math.round(20 * density);
        ViewGroup column = (ViewGroup) header.getParent();
        column.addView(row, column.indexOfChild(header) + 1, lp);
        return buttons;
    }

    /** Home is back in front: the filter may have been changed in the TV's settings meanwhile. */
    static void refresh(List<View> buttons) {
        for (View button : buttons) {
            if (RemoteKeys.BLUE_LIGHT.equals(button.getTag())) {
                BlueLight.read(state -> showBlueLight((TextView) button, state));
            }
        }
    }

    private static void showBlueLight(TextView button, int state) {
        button.setText(state == BlueLight.ON ? R.string.blue_light_on
                : state == BlueLight.OFF ? R.string.blue_light_off : R.string.blue_light);
    }

    private static void setIcon(TextView button, String target) {
        int icon;
        switch (target) {
            case RemoteKeys.BLUE_LIGHT: icon = R.drawable.ic_blue_light; break;
            case "screensaver": icon = R.drawable.ic_picture; break;
            case "wifi": icon = R.drawable.ic_wifi; break;
            default: icon = target.startsWith("input") ? R.drawable.ic_input : R.drawable.ic_settings;
        }
        if (target.indexOf(':') < 0 && target.indexOf('/') < 0 && target.indexOf('.') > 0) {
            try {   // an app: its own logo, in its own colours
                Drawable logo = button.getContext().getPackageManager().getApplicationIcon(target);
                int size = Math.round(22 * button.getResources().getDisplayMetrics().density);
                logo.setBounds(0, 0, size, size);
                button.setCompoundDrawablesRelative(logo, null, null, null);
                button.setCompoundDrawableTintList(null);
                return;
            } catch (PackageManager.NameNotFoundException ignored) {
                // gone since it was picked: the plain icon, and a press says it is not available
            }
        }
        button.setCompoundDrawablesRelativeWithIntrinsicBounds(icon, 0, 0, 0);
    }

    /** Launcher settings > Home shortcuts: tick what the row shows. New ones go to its end. */
    static void showPicker(Activity activity, List<String> theme, Runnable changed) {
        List<String> picked = new ArrayList<>(load(activity, theme));
        List<String[]> choices = RemoteButtonsDialog.targets(activity);
        String[] labels = new String[choices.size()];
        boolean[] ticked = new boolean[choices.size()];
        for (int i = 0; i < labels.length; i++) {
            labels[i] = choices.get(i)[0];
            ticked[i] = picked.contains(choices.get(i)[1]);
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.home_shortcuts)
                .setMultiChoiceItems(labels, ticked, (dialog, which, on) -> {
                    String target = choices.get(which)[1];
                    if (!on) {
                        picked.remove(target);
                    } else if (picked.size() < MAX) {
                        picked.add(target);
                    } else {
                        ticked[which] = false;
                        ((AlertDialog) dialog).getListView().setItemChecked(which, false);
                        Toast.makeText(activity, activity.getString(R.string.home_shortcuts_full, MAX), Toast.LENGTH_SHORT).show();
                    }
                })
                .setPositiveButton(R.string.remote_buttons_done, (dialog, which) -> {
                    activity.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit()
                            .putString(KEY, String.join("\n", picked)).apply();
                    changed.run();
                })
                .setNegativeButton(android.R.string.cancel, null)
                .show();
    }
}
