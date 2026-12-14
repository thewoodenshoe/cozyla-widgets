package com.cozyla.widgets.calendar;

import android.accounts.Account;
import android.accounts.AccountManager;
import android.annotation.SuppressLint;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.SyncAdapterType;
import android.os.Build;
import android.os.Bundle;
import android.os.CancellationSignal;
import android.provider.CalendarContract;

import com.cozyla.widgets.R;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;

final class CalendarSync {
    enum Result {
        DEVICE_ONLY(R.string.calendar_sync_local),
        NEEDS_ACCESS(R.string.calendar_sync_access),
        PARTIAL(R.string.calendar_sync_partial),
        REQUESTED(R.string.calendar_sync_requested);

        final int label;

        Result(int label) {
            this.label = label;
        }
    }

    private final Set<Account> available = new HashSet<>();
    private final ArrayList<Account> missing = new ArrayList<>();
    private boolean unavailable;

    // On Android 13+, a read grant for CalendarContract is not an account grant.
    // Android 14 additionally checks visibility of the authority's sync adapter.
    @SuppressLint("MissingPermission") // API 33+ getAccountsByType uses user-granted visibility.
    static CalendarSync inspect(Context context, Set<Long> ids, CancellationSignal signal) {
        CalendarSync sync = new CalendarSync();
        Set<Account> accounts = new CalendarRepository(context.getContentResolver())
                .syncAccounts(ids, signal);
        if (accounts.isEmpty() || Build.VERSION.SDK_INT < 33) {
            sync.available.addAll(accounts);
            return sync;
        }

        Set<String> adapterTypes = new HashSet<>();
        if (Build.VERSION.SDK_INT >= 34) {
            for (SyncAdapterType adapter : ContentResolver.getSyncAdapterTypes()) {
                if (CalendarContract.AUTHORITY.equals(adapter.authority)) {
                    adapterTypes.add(adapter.accountType);
                }
            }
        }
        AccountManager manager = AccountManager.get(context);
        for (Account account : accounts) {
            signal.throwIfCanceled();
            if (Build.VERSION.SDK_INT >= 34 && !adapterTypes.contains(account.type)) {
                sync.unavailable = true;
            } else if (Arrays.asList(manager.getAccountsByType(account.type)).contains(account)) {
                sync.available.add(account);
            } else {
                sync.missing.add(account);
            }
        }
        return sync;
    }

    boolean hasMissingAccounts() {
        return !missing.isEmpty();
    }

    boolean allAvailable() {
        return !available.isEmpty() && !unavailable && missing.isEmpty();
    }

    Intent chooser(Context context) {
        if (missing.isEmpty()) {
            throw new IllegalStateException("No selected accounts require access");
        }
        Set<String> types = new HashSet<>();
        for (Account account : missing) {
            types.add(account.type);
        }
        return AccountManager.newChooseAccountIntent(null, missing, types.toArray(new String[0]),
                context.getString(R.string.calendar_config_sync_choose), null, null, null);
    }

    static Result request(Context context, Set<Long> ids, CancellationSignal signal) {
        CalendarSync sync = inspect(context, ids, signal);
        int requested = 0;
        for (Account account : sync.available) {
            signal.throwIfCanceled();
            Bundle extras = new Bundle();
            extras.putBoolean(ContentResolver.SYNC_EXTRAS_EXPEDITED, true);
            try {
                ContentResolver.requestSync(account, CalendarContract.AUTHORITY, extras);
                requested++;
            } catch (SecurityException | IllegalArgumentException restricted) {
                // Access may have changed since inspection. Other accounts remain usable.
                sync.unavailable = true;
            }
        }
        if (requested == 0) {
            return sync.hasMissingAccounts() ? Result.NEEDS_ACCESS : Result.DEVICE_ONLY;
        }
        return sync.allAvailable() ? Result.REQUESTED : Result.PARTIAL;
    }
}
