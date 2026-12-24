package com.gathin.tvhome;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.widget.Toast;

import java.util.function.IntConsumer;

/**
 * TCL's blue light filter (Settings > Picture), for the "blue_light" action. It goes through the TV's own picture
 * library, com.tcl.tv.display (an optional uses-library in the manifest), as TCL's Settings does, so the firmware's own
 * numbering of its calls is used. On any other TV the library is not there and the filter reads as UNKNOWN.
 */
final class BlueLight {
    static final int OFF = 0;
    static final int ON = 1;
    static final int UNKNOWN = -1;

    private static final String LIBRARY = "com.tcl.tv.pq.";
    /** The main picture; TCL's Settings always uses this one. */
    private static final int WINDOW = 0;

    private BlueLight() { }

    /** Reads the filter off the main thread, then hands its state to {@code done} on it. */
    static void read(IntConsumer done) {
        run(false, done);
    }

    /** Turns the filter on or off, whichever it is not, then hands the new state to {@code done} on the main thread. */
    static void toggle(IntConsumer done) {
        run(true, done);
    }

    /** The same for a remote button, which has no label of its own to show the new state. */
    static void toggle(Context ctx) {
        Context app = ctx.getApplicationContext();
        toggle(state -> Toast.makeText(app, state == UNKNOWN ? R.string.not_available
                : state == ON ? R.string.blue_light_on : R.string.blue_light_off, Toast.LENGTH_SHORT).show());
    }

    private static void run(boolean toggle, IntConsumer done) {
        Handler main = new Handler(Looper.getMainLooper());
        new Thread(() -> {
            int state = change(toggle);
            main.post(() -> done.accept(state));
        }, "blue-light").start();
    }

    private static synchronized int change(boolean toggle) {
        try {
            Class<?> type = Class.forName(LIBRARY + "TvPqManager");
            Object manager = type.getMethod("getInstance").invoke(null);
            int state = (Integer) type.getMethod("getLowBlueRay", int.class).invoke(manager, WINDOW);
            if (state != ON && state != OFF) return UNKNOWN;
            if (!toggle) return state;
            Class<?> how = Class.forName(LIBRARY + "EnTclActType");
            Object save = how.getField("EN_TCL_ACT_EXEC_SAVE").get(null);   // apply it, and keep it after a restart
            type.getMethod("setLowBlueRay", int.class, int.class, how).invoke(manager, WINDOW, state == ON ? OFF : ON, save);
            return (Integer) type.getMethod("getLowBlueRay", int.class).invoke(manager, WINDOW);
        } catch (ReflectiveOperationException | LinkageError | RuntimeException e) {
            return UNKNOWN;
        }
    }
}
