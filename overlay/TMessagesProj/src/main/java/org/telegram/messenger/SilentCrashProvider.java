/*
 * Starts the crash handler before anything else in the process. The manifest gives this provider
 * the lowest initOrder, so Android creates it before the Firebase and AndroidX startup providers
 * and before Application.onCreate.
 */
package org.telegram.messenger;

import android.content.ContentProvider;
import android.content.ContentValues;
import android.database.Cursor;
import android.net.Uri;

public class SilentCrashProvider extends ContentProvider {

    @Override
    public boolean onCreate() {
        try {
            SilentCrashTrace.install(getContext());
            SilentCrashTrace.noteLaunch(getContext());
        } catch (Throwable ignore) {
        }
        return true;
    }

    @Override
    public Cursor query(Uri uri, String[] projection, String selection, String[] selectionArgs, String sortOrder) {
        return null;
    }

    @Override
    public String getType(Uri uri) {
        return null;
    }

    @Override
    public Uri insert(Uri uri, ContentValues values) {
        return null;
    }

    @Override
    public int delete(Uri uri, String selection, String[] selectionArgs) {
        return 0;
    }

    @Override
    public int update(Uri uri, ContentValues values, String selection, String[] selectionArgs) {
        return 0;
    }
}
