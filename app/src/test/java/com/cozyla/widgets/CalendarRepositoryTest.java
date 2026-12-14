package com.cozyla.widgets;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertThrows;
import static org.junit.Assert.assertTrue;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.os.OperationCanceledException;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Instances;

import androidx.test.core.app.ApplicationProvider;

import com.cozyla.widgets.calendar.CalendarEvent;
import com.cozyla.widgets.calendar.CalendarRepository;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowContentResolver;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;

@RunWith(RobolectricTestRunner.class)
public class CalendarRepositoryTest {
    private final Context context = ApplicationProvider.getApplicationContext();
    private final CalendarRepository repository = new CalendarRepository(context.getContentResolver());
    private final TestProvider provider = new TestProvider();
    private final CancellationSignal signal = new CancellationSignal();

    @Before
    public void register() {
        ProviderInfo info = new ProviderInfo();
        info.authority = CalendarContract.AUTHORITY;
        provider.attachInfo(context, info);
        ShadowContentResolver.registerProviderInternal(info.authority, provider);
    }

    private List<CalendarEvent> load() {
        return repository.loadEvents(100, 900, Collections.singleton(8L), signal);
    }

    @Test
    public void queriesOnlyChosenVisibleInstancesAndRejectsInvalidRows() {
        List<CalendarEvent> result = load();
        assertEquals(2, result.size());
        assertEquals("Untitled event", result.get(0).title);
        assertEquals(123, result.get(0).color);
        assertTrue(result.get(1).title.length() <= 121);
        assertTrue(provider.rows.isClosed());
    }

    @Test
    public void sharedInvitationCountsOnceButSeparateMeetingsAndOccurrencesSurvive() {
        provider.shared = true;
        List<CalendarEvent> events = repository.loadEvents(100, 900,
                new HashSet<>(Arrays.asList(8L, 9L)), signal);
        assertEquals(8, events.size());
        assertEquals(1, events.stream().filter(e -> e.beginMillis == 510).count());
        assertEquals(2, events.stream().filter(e -> e.beginMillis == 700).count());
    }

    @Test
    public void unavailableProviderIsNotAnEmptyWeek() {
        provider.unavailable = true;
        assertThrows(IllegalStateException.class, this::load);
        assertThrows(IllegalStateException.class, repository::loadVisibleCalendars);
    }

    @Test
    public void canceledOrUnconfiguredWorkNeverQueries() {
        assertTrue(repository.loadEvents(100, 900, Collections.emptySet(), signal).isEmpty());
        signal.cancel();
        assertThrows(OperationCanceledException.class, this::load);
        assertEquals(0, provider.queries);
    }

    private static final class TestProvider extends ContentProvider {
        MatrixCursor rows;
        boolean unavailable;
        boolean shared;
        int queries;

        @Override
        public Cursor query(Uri uri, String[] projection, String filter, String[] args, String sort) {
            queries++;
            if (unavailable) {
                return null;
            }
            assertEquals(Instances.CONTENT_URI + "/100/900", uri.toString());
            if (shared) {
                rows = new MatrixCursor(projection);
                add(8, "Visit", 310, "token", "a@example.invalid");
                add(9, "Visit", 310, "token", "a@example.invalid");
                add(8, "Visit", 510, "token", "a@example.invalid");
                add(8, "Visit", 310, "different", "a@example.invalid");
                add(9, "Visit", 310, "token", "b@example.invalid");
                add(9, "Visit", 310, "token", null);
                add(9, "Other", 310, "token", "a@example.invalid");
                add(8, "Visit", 700, null, "a@example.invalid");
                add(9, "Visit", 700, null, "a@example.invalid");
                return rows;
            }
            if (projection.length > 9) {
                throw new IllegalArgumentException("Vendor provider rejects extra columns");
            }
            rows = new MatrixCursor(projection);
            assertEquals(Instances.VISIBLE + "=1 AND " + Instances.CALENDAR_ID + " IN (?)", filter);
            assertArrayEquals(new String[]{"8"}, args);
            rows.addRow(new Object[]{"Other", 120, 125, 0, null, 123, 9, null, 0});
            rows.addRow(new Object[]{"Cancelled", 160, 180, 0, null, 123, 8, Instances.STATUS_CANCELED, 0});
            rows.addRow(new Object[]{"Deleted", 120, 830, 0, null, 123, 8, null, 1});
            rows.addRow(new Object[]{"Invalid", 210, 210, 0, null, 123, 8, null, 0});
            rows.addRow(new Object[]{"Meeting".repeat(50), 510, 580, 0, 456, 123, 8, null, 0});
            rows.addRow(new Object[]{" ", 310, 390, 0, null, 123, 8, null, 0});
            return rows;
        }

        private void add(int calendar, String title, long start, String syncId, String organizer) {
            rows.newRow().add(Instances.TITLE, title).add(Instances.BEGIN, start)
                    .add(Instances.END, start + 50).add(Instances.CALENDAR_ID, calendar)
                    .add(CalendarContract.Events.ACCOUNT_TYPE, "com.google").add(CalendarContract.Events._SYNC_ID, syncId)
                    .add(Instances.ORGANIZER, organizer);
        }

        @Override public boolean onCreate() { return true; }
        @Override public String getType(Uri uri) { return null; }
        @Override public Uri insert(Uri uri, ContentValues values) { throw new UnsupportedOperationException(); }
        @Override public int delete(Uri uri, String filter, String[] args) { throw new UnsupportedOperationException(); }
        @Override public int update(Uri uri, ContentValues values, String filter, String[] args) {
            throw new UnsupportedOperationException();
        }
    }
}
