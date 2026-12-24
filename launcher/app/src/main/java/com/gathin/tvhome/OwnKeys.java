package com.gathin.tvhome;

import android.content.Context;
import android.view.KeyEvent;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * Remote buttons assigned on the TV (Launcher settings > Remote buttons): keycode -> an app_keys target. Kept in a
 * preference file of its own, so pushing or resetting a theme does not clear them. Home answers them itself while it
 * is in front; a key helper, when one is on, answers them in every app (Config adds them to app_keys).
 */
final class OwnKeys {
    private static final String PREFS = "remote_buttons";
    private static final String KEY = "keys";

    private OwnKeys() { }

    static Map<Integer, String> load(Context ctx) {
        return parse(ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getString(KEY, ""));
    }

    /** Assigns the button, or clears it when target is null. */
    static void put(Context ctx, int keyCode, String target) {
        Map<Integer, String> keys = load(ctx);
        if (target == null) keys.remove(keyCode);
        else keys.put(keyCode, target);
        ctx.getSharedPreferences(PREFS, Context.MODE_PRIVATE).edit().putString(KEY, format(keys)).apply();
    }

    /** One "keycode:target" per line. Lines that do not read, and buttons that may not be assigned, are skipped. */
    static Map<Integer, String> parse(String text) {
        Map<Integer, String> keys = new TreeMap<>();
        for (String line : text.split("\n")) {
            int colon = line.indexOf(':');
            if (colon <= 0 || colon == line.length() - 1) continue;
            try {
                int code = Integer.parseInt(line.substring(0, colon));
                if (assignable(code)) keys.put(code, line.substring(colon + 1));
            } catch (NumberFormatException ignored) {
            }
        }
        return keys;
    }

    static String format(Map<Integer, String> keys) {
        return String.join("\n", entries(keys));
    }

    /** The same assignments as app_keys entries. */
    static List<String> entries(Map<Integer, String> keys) {
        List<String> entries = new ArrayList<>();
        for (Map.Entry<Integer, String> e : keys.entrySet()) entries.add(e.getKey() + ":" + e.getValue());
        return entries;
    }

    /** False for the keys the launcher is driven with, volume and power, and for a button Android has no code for. */
    static boolean assignable(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_UNKNOWN:
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_ESCAPE:
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_NUMPAD_ENTER:
            case KeyEvent.KEYCODE_VOLUME_UP:
            case KeyEvent.KEYCODE_VOLUME_DOWN:
            case KeyEvent.KEYCODE_VOLUME_MUTE:
            case KeyEvent.KEYCODE_POWER:
            case KeyEvent.KEYCODE_SLEEP:
            case KeyEvent.KEYCODE_WAKEUP:
                return false;
            default:
                return keyCode > 0;
        }
    }
}
