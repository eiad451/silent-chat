/*
 * Silent Chat client-side features. GPL-2.0, same as the rest of the app.
 *
 * - developer badge: a live list of account ids, built-in default plus a JSON list fetched
 *   from our own repo, so adding another of his accounts needs no new build
 * - silent mode: no read receipts, no typing
 * - local history of messages deleted for everyone
 * - update check against our own GitHub releases
 */
package org.telegram.messenger;

import android.content.SharedPreferences;
import android.text.SpannableStringBuilder;
import android.text.TextUtils;

import org.json.JSONArray;
import org.json.JSONObject;
import org.telegram.tgnet.TLRPC;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.Locale;

public class SilentFeatures {

    public static final long DEFAULT_DEVELOPER_ID = 7933531187L;
    private static final String DEVELOPERS_URL = "https://raw.githubusercontent.com/eiad451/silent-chat/main/developers.json";
    private static final String BADGE = " \u2713";

    private static final String KEY_DEV_IDS = "silent_dev_ids";
    private static final String KEY_DEV_FETCHED = "silent_dev_fetched";
    private static final String KEY_SILENT_MODE = "silent_mode";
    private static final String KEY_KEEP_HISTORY = "silent_keep_history";
    private static final String KEY_HISTORY = "silent_deleted_history";

    private static SharedPreferences prefs() {
        return MessagesController.getGlobalMainSettings();
    }

    public static boolean silentMode() {
        return prefs().getBoolean(KEY_SILENT_MODE, false);
    }

    public static void setSilentMode(boolean value) {
        prefs().edit().putBoolean(KEY_SILENT_MODE, value).apply();
    }

    public static boolean keepHistory() {
        return prefs().getBoolean(KEY_KEEP_HISTORY, true);
    }

    public static void setKeepHistory(boolean value) {
        prefs().edit().putBoolean(KEY_KEEP_HISTORY, value).apply();
    }

    private static ArrayList<Long> developerIds() {
        ArrayList<Long> ids = new ArrayList<>();
        ids.add(DEFAULT_DEVELOPER_ID);
        String stored = prefs().getString(KEY_DEV_IDS, null);
        if (!TextUtils.isEmpty(stored)) {
            for (String part : stored.split(",")) {
                try {
                    long id = Long.parseLong(part.trim());
                    if (id != 0 && !ids.contains(id)) {
                        ids.add(id);
                    }
                } catch (Exception ignore) {
                }
            }
        }
        return ids;
    }

    public static boolean isDeveloper(long userId) {
        return userId > 0 && developerIds().contains(userId);
    }

    public static CharSequence decorateName(CharSequence name, long userId) {
        if (name == null || !isDeveloper(userId)) {
            return name;
        }
        return new SpannableStringBuilder(name).append(BADGE);
    }

    public static void refreshDevelopers() {
        final long now = System.currentTimeMillis();
        if (now - prefs().getLong(KEY_DEV_FETCHED, 0) < 6L * 60 * 60 * 1000) {
            return;
        }
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL(DEVELOPERS_URL).openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestProperty("Accept", "application/json");
                if (connection.getResponseCode() != 200) {
                    return;
                }
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }
                JSONArray array = new JSONObject(body.toString()).optJSONArray("ids");
                if (array == null) {
                    return;
                }
                StringBuilder ids = new StringBuilder();
                for (int a = 0; a < array.length(); a++) {
                    long id = array.optLong(a, 0);
                    if (id > 0) {
                        if (ids.length() > 0) {
                            ids.append(',');
                        }
                        ids.append(id);
                    }
                }
                prefs().edit().putString(KEY_DEV_IDS, ids.toString()).putLong(KEY_DEV_FETCHED, now).apply();
            } catch (Exception ignore) {
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }, "silent-developers").start();
    }

    public static void logDeleted(int account, long dialogId, ArrayList<Integer> ids) {
        if (!keepHistory() || ids == null || ids.isEmpty()) {
            return;
        }
        final ArrayList<Integer> copy = new ArrayList<>(ids);
        new Thread(() -> {
            try {
                MessagesStorage storage = MessagesStorage.getInstance(account);
                String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
                JSONArray history = new JSONArray(prefs().getString(KEY_HISTORY, "[]"));
                for (Integer id : copy) {
                    if (id == null || id <= 0) {
                        continue;
                    }
                    TLRPC.Message message = storage.getMessage(dialogId, id);
                    if (message == null || TextUtils.isEmpty(message.message)) {
                        continue;
                    }
                    JSONObject entry = new JSONObject();
                    entry.put("when", stamp);
                    entry.put("dialog", dialogId);
                    entry.put("text", message.message);
                    history.put(entry);
                }
                JSONArray trimmed = new JSONArray();
                int start = Math.max(0, history.length() - 200);
                for (int a = start; a < history.length(); a++) {
                    trimmed.put(history.get(a));
                }
                prefs().edit().putString(KEY_HISTORY, trimmed.toString()).apply();
            } catch (Exception ignore) {
            }
        }, "silent-history").start();
    }

    public static String deletedHistory() {
        return prefs().getString(KEY_HISTORY, "[]");
    }

    public static void checkForUpdates(boolean force) {
        new Thread(() -> {
            HttpURLConnection connection = null;
            try {
                connection = (HttpURLConnection) new URL("https://api.github.com/repos/eiad451/silent-chat/releases/latest").openConnection();
                connection.setConnectTimeout(8000);
                connection.setReadTimeout(8000);
                connection.setRequestProperty("Accept", "application/vnd.github+json");
                if (connection.getResponseCode() != 200) {
                    return;
                }
                StringBuilder body = new StringBuilder();
                try (BufferedReader reader = new BufferedReader(new InputStreamReader(connection.getInputStream()))) {
                    String line;
                    while ((line = reader.readLine()) != null) {
                        body.append(line);
                    }
                }
                JSONObject release = new JSONObject(body.toString());
                final String tag = release.optString("tag_name", "");
                final String page = release.optString("html_url", "");
                if (TextUtils.isEmpty(tag) || TextUtils.isEmpty(page)) {
                    return;
                }
                String current = "v" + BuildVars.BUILD_VERSION_STRING;
                if (!force && tag.startsWith(current)) {
                    return;
                }
                android.util.Log.i("SilentFeatures", "update available: " + tag + " " + page);
                prefs().edit().putString("silent_update_tag", tag).putString("silent_update_url", page).apply();
            } catch (Exception ignore) {
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }, "silent-update").start();
    }

    public static String availableUpdateTag() {
        return prefs().getString("silent_update_tag", null);
    }

    public static String availableUpdateUrl() {
        return prefs().getString("silent_update_url", null);
    }
}
