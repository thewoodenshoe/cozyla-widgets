package com.cozyla.widgets.countdown;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import android.appwidget.AppWidgetManager;
import android.content.Context;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.RemoteViews;
import android.widget.TextView;

import androidx.test.core.app.ApplicationProvider;

import com.cozyla.widgets.R;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.annotation.GraphicsMode;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = {28, 35}, qualifiers = "mdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
public class CountdownLayoutTest {
    @Test
    public void reapplyLongestTimerAcrossSizesAndStates() {
        Context context = ApplicationProvider.getApplicationContext();
        AppWidgetManager manager = AppWidgetManager.getInstance(context);
        int id = Shadows.shadowOf(manager).createWidget(CountdownWidgetProvider.class, R.layout.widget_countdown);
        View root = null;
        int layout = 0;
        for (int[] size : new int[][]{{212, 150}, {220, 150}, {488, 224}, {620, 150}, {250, 250},
                {212, 189}, {212, 190}, {179, 362}, {212, 259}, {212, 260}, {275, 260}, {276, 260}, {1000, 700}, {320, 600}, {212, 150}}) {
            RemoteViews remote = CountdownWidgetProvider.sizedViews(
                    context, id, CountdownPreferences.state(context, id), size[0], size[1]);
            if (remote.getLayoutId() != layout) {
                layout = remote.getLayoutId();
                root = remote.apply(context, new FrameLayout(context));
            }
            CountdownPreferences.setDuration(context, id, 5_999_000);
            check(context, id, root, size, false);
            CountdownPreferences.start(context, id, 5_999_000);
            check(context, id, root, size, true);
            CountdownPreferences.pause(context, id, CountdownPreferences.state(context, id));
            check(context, id, root, size, false);
        }
    }

    private void check(Context context, int id, View root, int[] size, boolean running) {
        RemoteViews views = CountdownWidgetProvider.sizedViews(context, id,
                CountdownPreferences.state(context, id), size[0], size[1]);
        views.reapply(context, root);
        root.measure(View.MeasureSpec.makeMeasureSpec(size[0], View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(size[1], View.MeasureSpec.EXACTLY));
        root.layout(0, 0, size[0], size[1]);
        TextView time = root.findViewById(running ? R.id.countdown_chronometer : R.id.countdown_static_time);
        assertEquals(View.VISIBLE, time.getVisibility());
        assertEquals("1:39:59", time.getText().toString());
        assertEquals(running ? 2 : 6, visibleButtons(root));
        if (!running) {
            View minutes = root.findViewById(R.id.countdown_add_minute);
            View seconds = root.findViewById(R.id.countdown_add_ten_seconds);
            boolean stacked = size[0] < 276 && size[1] >= 260;
            assertEquals(stacked, minutes.getParent() != seconds.getParent());
        }
    }

    private int visibleButtons(View view) {
        if (view.getVisibility() != View.VISIBLE) {
            return 0;
        }
        if (view instanceof ViewGroup group) {
            int count = 0;
            for (int i = 0; i < group.getChildCount(); i++) {
                View child = group.getChildAt(i);
                if (child.getVisibility() == View.VISIBLE) {
                    assertTrue(child.getRight() <= group.getWidth());
                    assertTrue(child.getBottom() <= group.getHeight());
                    count += visibleButtons(child);
                }
            }
            return count;
        }
        TextView text = (TextView) view;
        String label = text.getText().toString();
        assertEquals(label, 1, text.getLineCount());
        assertEquals(label, label.length(), text.getLayout().getLineEnd(0));
        assertTrue(label, text.getLayout().getLineWidth(0) <= text.getWidth());
        assertTrue(label, text.getLayout().getHeight() <= text.getHeight());
        if (view instanceof android.widget.Button) {
            assertTrue(label, view.getWidth() >= 48 && view.getHeight() >= 48);
            return 1;
        }
        return 0;
    }
}
