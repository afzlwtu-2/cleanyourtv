package com.gathin.tvhome;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.content.pm.ResolveInfo;
import android.media.tv.TvInputInfo;
import android.media.tv.TvInputManager;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;

/** Launcher settings > Remote buttons: the assigned buttons, "press a button", then what it opens. */
final class RemoteButtonsDialog {
    private final Activity activity;
    private final Runnable changed;

    RemoteButtonsDialog(Activity activity, Runnable changed) {
        this.activity = activity;
        this.changed = changed;
    }

    /** Add a button, then every assigned one. */
    void show() {
        List<Integer> codes = new ArrayList<>();
        List<String> labels = new ArrayList<>();
        labels.add(activity.getString(R.string.remote_buttons_add));
        for (Map.Entry<Integer, String> e : OwnKeys.load(activity).entrySet()) {
            codes.add(e.getKey());
            labels.add(activity.getString(R.string.remote_buttons_entry, name(e.getKey()), label(e.getValue())));
        }
        new AlertDialog.Builder(activity)
                .setTitle(R.string.remote_buttons)
                .setItems(labels.toArray(new String[0]), (dialog, which) -> {
                    if (which == 0) capture();
                    else pick(codes.get(which - 1));
                })
                .setNegativeButton(R.string.remote_buttons_done, null)
                .show();
    }

    /** Waits for a button. Arrows, OK, Back, volume and the like keep their normal job, so Cancel stays reachable. */
    private void capture() {
        AlertDialog dialog = new AlertDialog.Builder(activity)
                .setTitle(R.string.remote_buttons_press)
                .setMessage(R.string.remote_buttons_press_hint)
                .setNegativeButton(android.R.string.cancel, (d, which) -> show())
                .create();
        dialog.setOnKeyListener((d, keyCode, event) -> {
            if (!OwnKeys.assignable(keyCode)) return false;
            // On the release: a dialog opened on the press would get the release of the same button.
            if (event.getAction() == KeyEvent.ACTION_UP && !event.isCanceled()) {
                d.dismiss();
                pick(keyCode);
            }
            return true;
        });
        dialog.show();
    }

    private void pick(int keyCode) {
        List<String[]> choices = targets();
        String current = OwnKeys.load(activity).get(keyCode);
        List<String> labels = new ArrayList<>();
        int checked = -1;
        for (int i = 0; i < choices.size(); i++) {
            labels.add(choices.get(i)[0]);
            if (choices.get(i)[1].equals(current)) checked = i;
        }
        AlertDialog.Builder builder = new AlertDialog.Builder(activity)
                .setTitle(activity.getString(R.string.remote_buttons_opens, name(keyCode)))
                .setSingleChoiceItems(labels.toArray(new String[0]), checked, (dialog, which) -> {
                    dialog.dismiss();
                    save(keyCode, choices.get(which)[1]);
                })
                .setNegativeButton(android.R.string.cancel, (dialog, which) -> show());
        if (current != null) {
            builder.setNeutralButton(R.string.remote_buttons_remove, (dialog, which) -> save(keyCode, null));
        }
        builder.show();
    }

    private void save(int keyCode, String target) {
        OwnKeys.put(activity, keyCode, target);
        changed.run();
        show();
    }

    /** {label, app_keys target}: the TV's screens, its HDMI and AV inputs, then the apps by name. */
    private List<String[]> targets() {
        List<String[]> all = new ArrayList<>();
        all.add(new String[]{activity.getString(R.string.remote_buttons_quick),
                activity.getPackageName() + "/" + QuickSettingsActivity.class.getName()});
        all.add(new String[]{activity.getString(R.string.tv_settings), "settings"});
        all.add(new String[]{activity.getString(R.string.remote_buttons_picture),
                "action:" + android.provider.Settings.ACTION_DISPLAY_SETTINGS});
        all.add(new String[]{activity.getString(R.string.quick_network), "wifi"});
        all.add(new String[]{activity.getString(R.string.remote_buttons_inputs), RemoteKeys.INPUTS});
        all.add(new String[]{activity.getString(R.string.remote_buttons_screensaver), "screensaver"});
        all.add(new String[]{activity.getString(R.string.remote_buttons_mute), "mute"});

        TvInputManager inputs = activity.getSystemService(TvInputManager.class);
        List<String[]> ports = new ArrayList<>();
        if (inputs != null) {
            for (TvInputInfo info : inputs.getTvInputList()) {
                // A device plugged into a port is listed as a child of it; the port itself always works.
                if (!info.isPassthroughInput() || info.getParentId() != null) continue;
                ports.add(new String[]{InputNames.tidy(info.loadLabel(activity)), "input:" + info.getId()});
            }
        }
        all.addAll(sorted(ports));

        PackageManager pm = activity.getPackageManager();
        List<String[]> apps = new ArrayList<>();
        Intent tv = new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LEANBACK_LAUNCHER);
        for (ResolveInfo r : pm.queryIntentActivities(tv, 0)) {
            String pkg = r.activityInfo.packageName;
            if (pkg.equals(activity.getPackageName())) continue;
            boolean seen = false;
            for (String[] a : apps) seen |= a[1].equals(pkg);
            if (!seen) apps.add(new String[]{r.loadLabel(pm).toString(), pkg});
        }
        all.addAll(sorted(apps));
        return all;
    }

    private static List<String[]> sorted(List<String[]> rows) {
        Collections.sort(rows, (a, b) -> a[0].compareToIgnoreCase(b[0]));
        return rows;
    }

    /** What a target is called in the list, or the target itself once its app or input is gone. */
    private String label(String target) {
        for (String[] choice : targets()) if (choice[1].equals(target)) return choice[0];
        return target;
    }

    private String name(int keyCode) {
        return activity.getString(R.string.remote_buttons_name, keyCode);
    }
}
