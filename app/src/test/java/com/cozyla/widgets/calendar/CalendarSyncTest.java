package com.cozyla.widgets.calendar;

import static org.junit.Assert.assertArrayEquals;
import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.content.ContentProvider;
import android.content.ContentResolver;
import android.content.ContentValues;
import android.content.Context;
import android.content.SyncAdapterType;
import android.content.pm.ProviderInfo;
import android.database.Cursor;
import android.database.MatrixCursor;
import android.net.Uri;
import android.os.CancellationSignal;
import android.provider.CalendarContract;
import android.provider.CalendarContract.Calendars;

import androidx.test.core.app.ApplicationProvider;

import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;
import org.robolectric.RobolectricTestRunner;
import org.robolectric.Shadows;
import org.robolectric.annotation.Config;
import org.robolectric.shadows.ShadowContentResolver;

import java.util.Collections;

@RunWith(RobolectricTestRunner.class)
@Config(sdk = 34)
public class CalendarSyncTest {
    private final Context context = ApplicationProvider.getApplicationContext();
    private final Account account = new Account("Demo", "example.invalid");
    private final AccountsProvider provider = new AccountsProvider();

    @Before
    public void setup() {
        ProviderInfo info = new ProviderInfo();
        info.authority = CalendarContract.AUTHORITY;
        provider.attachInfo(context, info);
        ShadowContentResolver.registerProviderInternal(info.authority, provider);
        ShadowContentResolver.setSyncAdapterTypes(new SyncAdapterType[]{
                new SyncAdapterType(CalendarContract.AUTHORITY, account.type, true, true)
        });
    }

    private CalendarSync.Result request() {
        return CalendarSync.request(context, Collections.singleton(9L), new CancellationSignal());
    }

    @Test
    public void calendarReadPermissionAloneDoesNotEstablishSyncAccess() {
        assertEquals(CalendarSync.Result.NEEDS_ACCESS, request());
        assertFalse(ContentResolver.isSyncActive(account, CalendarContract.AUTHORITY));
    }

    @Test
    public void onlyTheMissingAccountIsOfferedAndPartialRequestsAreReported() {
        provider.addSecondAccount = true;
        Shadows.shadowOf(AccountManager.get(context)).addAccount(account);
        CalendarSync sync = CalendarSync.inspect(context, Collections.singleton(9L),
                new CancellationSignal());
        Account second = new Account("Second", account.type);
        assertTrue(sync.hasMissingAccounts());
        assertFalse(sync.allAvailable());
        assertEquals(Collections.singletonList(second),
                sync.chooser(context).getParcelableArrayListExtra("allowableAccounts", Account.class));
        assertEquals(CalendarSync.Result.PARTIAL, request());
        assertTrue(ContentResolver.isSyncActive(account, CalendarContract.AUTHORITY));
        assertFalse(ContentResolver.isSyncActive(second, CalendarContract.AUTHORITY));
        Shadows.shadowOf(AccountManager.get(context)).addAccount(second);
        assertEquals(CalendarSync.Result.REQUESTED, request());
        assertTrue(ContentResolver.isSyncActive(second, CalendarContract.AUTHORITY));
    }

    @Test
    public void noVisibleAdapterDoesNotReportSyncRequested() {
        Shadows.shadowOf(AccountManager.get(context)).addAccount(account);
        ShadowContentResolver.setSyncAdapterTypes(new SyncAdapterType[0]);
        assertEquals(CalendarSync.Result.DEVICE_ONLY, request());
    }

    @Test
    public void requestsOneSyncPerSelectedAccountWithoutOverridingSettings() {
        Shadows.shadowOf(AccountManager.get(context)).addAccount(account);
        assertEquals(CalendarSync.Result.REQUESTED, request());

        ShadowContentResolver.Status status = ShadowContentResolver.getStatus(
                account, CalendarContract.AUTHORITY);
        assertEquals(1, status.syncRequests);
        assertTrue(status.syncExtras.getBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED));
        assertFalse(status.syncExtras.getBoolean(ContentResolver.SYNC_EXTRAS_IGNORE_SETTINGS));
        assertFalse(status.syncExtras.getBoolean(ContentResolver.SYNC_EXTRAS_MANUAL));
        assertFalse(ContentResolver.isSyncActive(new Account("Offline",
                CalendarContract.ACCOUNT_TYPE_LOCAL), CalendarContract.AUTHORITY));
    }

    @Test
    @Config(sdk = 28)
    public void preservesLegacyRequestsBeforeAndroidAccountAccessChecks() {
        assertEquals(CalendarSync.Result.REQUESTED, request());
    }

    private static final class AccountsProvider extends ContentProvider {
        boolean addSecondAccount;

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
            if (addSecondAccount) {
                rows.addRow(new Object[]{"Second", "example.invalid"});
            }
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
