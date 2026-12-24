package com.gathin.tvhome;

import org.junit.Test;

import java.util.Arrays;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class OwnKeysTest {
    @Test public void savedButtonsReadBackTheSame() {
        String text = "83:com.gathin.tvhome/com.gathin.tvhome.QuickSettingsActivity\n190:com.google.android.youtube.tv\n"
                + "4062:input:com.tcl.tvinput/.TvPassThroughService/HW15";
        Map<Integer, String> keys = OwnKeys.parse(text);
        assertEquals(3, keys.size());
        assertEquals("input:com.tcl.tvinput/.TvPassThroughService/HW15", keys.get(4062));
        assertEquals(text, OwnKeys.format(keys));
        assertEquals(keys, RemoteKeys.parseAppKeys(OwnKeys.entries(keys), name -> 0));
    }

    @Test public void nothingSavedAndBrokenLinesAreNoButtons() {
        assertTrue(OwnKeys.parse("").isEmpty());
        assertTrue(OwnKeys.parse("x:settings\n:settings\n190:\n190").isEmpty());
    }

    @Test public void navigationVolumeAndPowerCannotBeTaken() {
        // Home, Back, the arrows and OK, volume, power, mute, and "unknown".
        for (int code : Arrays.asList(0, 3, 4, 19, 20, 21, 22, 23, 24, 25, 26, 66, 164)) {
            assertFalse("" + code, OwnKeys.assignable(code));
            assertTrue("" + code, OwnKeys.parse(code + ":settings").isEmpty());
        }
        for (int code : Arrays.asList(83, 190, 4062)) assertTrue("" + code, OwnKeys.assignable(code));
    }
}
