package com.gathin.tvhome;

import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class HomeShortcutsTest {
    @Test public void noShortcutsByDefaultOrWhenAllAreTakenOff() {
        assertTrue(HomeShortcuts.clean(Collections.emptyList()).isEmpty());
        assertTrue(HomeShortcuts.clean(Arrays.asList("".split("\n"))).isEmpty());
    }

    @Test public void theOrderIsKeptWithoutRepeatsAndBlanks() {
        assertEquals(Arrays.asList("blue_light", "screensaver"),
                HomeShortcuts.clean(Arrays.asList(" blue_light", "", null, "screensaver", "blue_light")));
    }

    @Test public void theRowHoldsFiveAtMost() {
        assertEquals(Arrays.asList("a", "b", "c", "d", "e"),
                HomeShortcuts.clean(Arrays.asList("a", "b", "c", "d", "e", "f")));
    }

    @Test public void theBlueLightFilterIsAnActionWordNotAnApp() {
        assertTrue(RemoteKeys.isAction(RemoteKeys.BLUE_LIGHT));
    }
}
