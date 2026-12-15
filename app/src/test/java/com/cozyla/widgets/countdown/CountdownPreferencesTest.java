package com.cozyla.widgets.countdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowSystemClock;

import java.time.Duration;

@RunWith(RobolectricTestRunner.class)
public class CountdownPreferencesTest {
    @Test
    public void durationIsClampedToKitchenTimerRange() {
        assertEquals(0L, CountdownPreferences.clampDuration(-1L));
        assertEquals(5_999_000L, CountdownPreferences.clampDuration(100_000_000L));
    }

    @Test
    public void completionIsClaimedOnceAtZeroNotWhenRemainingIsRead() {
        Context context = ApplicationProvider.getApplicationContext();
        CountdownPreferences.setDuration(context, 5, 10_000);
        CountdownPreferences.start(context, 5, 10_000);
        ShadowSystemClock.advanceBy(Duration.ofMillis(9999));
        assertFalse(CountdownPreferences.finishIfDue(context, 5));
        ShadowSystemClock.advanceBy(Duration.ofMillis(1));
        assertTrue(CountdownPreferences.state(context, 5).due());
        assertTrue(CountdownPreferences.finishIfDue(context, 5));
        assertFalse(CountdownPreferences.finishIfDue(context, 5));
        CountdownPreferences.State state = CountdownPreferences.state(context, 5);
        assertTrue(state.done);
        assertFalse(state.running);
        assertEquals(0, state.remainingMillis);
        assertEquals(10_000, state.presetMillis);
    }

    @Test
    public void clockChangesDoNotChangeTheTimerAndBootReanchorsItOnce() {
        Context context = ApplicationProvider.getApplicationContext();
        CountdownPreferences.setDuration(context, 7, 60_000);
        CountdownPreferences.saveRunning(context, 7, 60_000, 60_000, 90_000, 200_000, 1);
        assertEquals(55_000, CountdownPreferences.state(context, 7, 95_000, 999_000, 1).remainingMillis);
        assertEquals(55_000, CountdownPreferences.state(context, 7, 95_000, 10_000, 1).remainingMillis);
        assertEquals(20_000, CountdownPreferences.state(context, 7, 3000, 240_000, 2).remainingMillis);
        assertEquals(19_000, CountdownPreferences.state(context, 7, 4000, 900_000, 2).remainingMillis);
        assertTrue(CountdownPreferences.state(context, 7, 100, 300_000, 3).done);
    }

    @Test
    public void oldExpiredTimerMigratesSilently() {
        Context context = ApplicationProvider.getApplicationContext();
        context.getSharedPreferences("countdown_widget_preferences", Context.MODE_PRIVATE)
                .edit().putLong("duration_9", 70_000).putBoolean("running_9", true)
                .putLong("target_9", System.currentTimeMillis() - 60_000).apply();
        assertFalse(CountdownPreferences.finishIfDue(context, 9));
        assertTrue(CountdownPreferences.state(context, 9).done);
        assertEquals(70_000, CountdownPreferences.state(context, 9).presetMillis);
    }
}
