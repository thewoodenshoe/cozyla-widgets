package com.cozyla.widgets.calendar;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.accounts.Account;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Calendars;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.shadows.ShadowContentResolver;

import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
public class CalendarSyncTest {
    @Test
    public void requestsOneSyncPerSelectedAccountWithoutOverridingSettings() {
        Context context = ApplicationProvider.getApplicationContext();
        ProviderInfo info = new ProviderInfo();
        info.authority = CalendarContract.AUTHORITY;
        ContentProvider provider = new AccountsProvider();
        provider.attachInfo(context, info);
        ShadowContentResolver.registerProviderInternal(info.authority, provider);
        new CalendarRepository(context.getContentResolver())
                .requestSync(Collections.singleton(9L), new CancellationSignal());

        ShadowContentResolver.Status status = ShadowContentResolver.getStatus(
                new Account("Demo", "example.invalid"), CalendarContract.AUTHORITY);
        assertEquals(1, status.syncRequests);
        assertTrue(status.syncExtras.getBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED));
        assertFalse(status.syncExtras.getBoolean(ContentResolver.SYNC_EXTRAS_IGNORE_SETTINGS));
        assertFalse(status.syncExtras.getBoolean(ContentResolver.SYNC_EXTRAS_MANUAL));
        assertFalse(ContentResolver.isSyncActive(new Account("Offline",
                CalendarContract.ACCOUNT_TYPE_LOCAL), CalendarContract.AUTHORITY));
    }

    private static final class AccountsProvider extends ContentProvider {
        @Override
        public Cursor query(Uri uri, String[] projection, String filter, String[] args, String sort) {
            assertEquals(Calendars.CONTENT_URI, uri);
            assertEquals(Calendars.VISIBLE + "=1 AND " + Calendars.SYNC_EVENTS + "=1 AND "
                    + Calendars._ID + " IN (?)", filter);
            assertArrayEquals(new String[]{"9"}, args);
            MatrixCursor rows = new MatrixCursor(projection);
            rows.addRow(new Object[]{"Demo", "example.invalid"});
            rows.addRow(new Object[]{"Demo", "example.invalid"});
            rows.addRow(new Object[]{"Offline", CalendarContract.ACCOUNT_TYPE_LOCAL});
            return rows;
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
