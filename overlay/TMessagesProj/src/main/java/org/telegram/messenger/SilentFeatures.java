/*
 * Silent Chat client-side features. GPL-2.0, same as the rest of the app.
 *
 * - developer badge: a live list of account ids, built-in default plus a JSON list fetched
 *   from our own repo, so adding another of his accounts needs no new build
 * - silent mode: no read receipts, no typing
 * - local history of messages deleted for everyone
 * - update check against our own GitHub releases
 * - ban list: ids listed in control.json cannot use the app at all; a full-screen message
 *   replaces everything and there is no way past it
 *
 * Hardened for startup: every preference read goes through the helpers at the bottom, which
 * never throw and never create MessagesController. This code runs in LaunchActivity.onCreate
 * before the rest of the app is up, so a throw here is a launch crash for every user.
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
    // Set CONTROL_BASE to the Worker host when it exists; empty means GitHub raw directly.
    private static final String CONTROL_BASE = "https://silent-chat-control.eiadhossam703.workers.dev";
    private static final String RAW_BASE = "https://raw.githubusercontent.com/eiad451/silent-chat/main";
    private static final String DEVELOPERS_URL = RAW_BASE + "/developers.json";
    private static final String BADGE = " \u2713";

    private static final String KEY_DEV_IDS = "silent_dev_ids";
    private static final String KEY_DEV_FETCHED = "silent_dev_fetched";
    private static final String KEY_SILENT_MODE = "silent_mode";
    private static final String KEY_KEEP_HISTORY = "silent_keep_history";
    private static final String KEY_HISTORY = "silent_deleted_history";
    private static final String KEY_HIDE_ONLINE = "silent_hide_online";
    private static final String KEY_ALLOW_RESTRICTED = "silent_allow_restricted";
    private static final String KEY_KEEP_DELETED = "silent_keep_deleted";
    private static final String KEY_BANNED = "silent_banned";
    private static final String KEY_BAN_MESSAGE = "silent_ban_message";
    private static final String DEFAULT_BAN_MESSAGE = "\u062a\u0645 \u0645\u0646\u0639\u0643 \u0645\u0646 \u0627\u0633\u062a\u062e\u062f\u0627\u0645 \u0647\u0630\u0627 \u0627\u0644\u062a\u0637\u0628\u064a\u0642";

    private static final String KEY_CONTROL_MIN = "silent_control_min";
    private static final String KEY_CONTROL_URL = "silent_control_url";
    private static final String KEY_CONTROL_DISABLED = "silent_control_disabled";
    private static final String KEY_CONTROL_NOTICE = "silent_control_notice";
    private static final String KEY_CONTROL_FETCHED = "silent_control_fetched";
    private static final String CONTROL_URL = RAW_BASE + "/control.json";

    private static SharedPreferences prefsCache;
    private static boolean prefsResolved;

    /**
     * Never throws, never creates MessagesController: MessagesController.getGlobalMainSettings()
     * is getInstance(0).mainPreferences, and this runs in LaunchActivity.onCreate before the
     * controller is guaranteed to exist. Resolved once, then cached; null means "no settings",
     * and every reader below falls back to a default.
     */
    private static SharedPreferences prefs() {
        if (prefsResolved) {
            return prefsCache;
        }
        prefsResolved = true;
        try {
            prefsCache = ApplicationLoader.applicationContext.getSharedPreferences("mainconfig", android.content.Context.MODE_PRIVATE);
        } catch (Throwable ignore) {
        }
        if (prefsCache == null) {
            try {
                prefsCache = MessagesController.getGlobalMainSettings();
            } catch (Throwable ignore) {
            }
        }
        return prefsCache;
    }

    private static String getStr(String key, String def) {
        SharedPreferences p = prefs();
        if (p == null) {
            return def;
        }
        try {
            return p.getString(key, def);
        } catch (Throwable ignore) {
            return def;
        }
    }

    private static long getNum(String key, long def) {
        SharedPreferences p = prefs();
        if (p == null) {
            return def;
        }
        try {
            return p.getLong(key, def);
        } catch (Throwable ignore) {
            return def;
        }
    }

    private static boolean getFlag(String key, boolean def) {
        SharedPreferences p = prefs();
        if (p == null) {
            return def;
        }
        try {
            return p.getBoolean(key, def);
        } catch (Throwable ignore) {
            return def;
        }
    }

    private static void putStr(String key, String value) {
        SharedPreferences p = prefs();
        if (p == null) {
            return;
        }
        try {
            p.edit().putString(key, value).apply();
        } catch (Throwable ignore) {
        }
    }

    private static void putNum(String key, long value) {
        SharedPreferences p = prefs();
        if (p == null) {
            return;
        }
        try {
            p.edit().putLong(key, value).apply();
        } catch (Throwable ignore) {
        }
    }

    private static void putFlag(String key, boolean value) {
        SharedPreferences p = prefs();
        if (p == null) {
            return;
        }
        try {
            p.edit().putBoolean(key, value).apply();
        } catch (Throwable ignore) {
        }
    }

    /**
     * True only for an account on the developer list. Used to keep the two features that
     * change what other people see (silent mode) and that keep messages Telegram has
     * deleted (deleted history) out of every build except the owner's.
     */
    public static boolean isOwnerAccount() {
        try {
            UserConfig config = UserConfig.getInstance(UserConfig.selectedAccount);
            return config != null && config.isClientActivated() && isDeveloper(config.getClientUserId());
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static boolean silentMode() {
        if (!isOwnerAccount()) return false;
        if (featureDisabled("silent_mode")) return false;
        return getFlag(KEY_SILENT_MODE, false);
    }

    public static void setSilentMode(boolean value) {
        putFlag(KEY_SILENT_MODE, value);
    }

    public static boolean keepHistory() {
        if (!isOwnerAccount()) return false;
        return getFlag(KEY_KEEP_HISTORY, true);
    }

    public static void setKeepHistory(boolean value) {
        putFlag(KEY_KEEP_HISTORY, value);
    }

    public static boolean hideOnline() {
        return getFlag(KEY_HIDE_ONLINE, false);
    }

    public static void setHideOnline(boolean value) {
        if (!isOwnerAccount()) {
            return;
        }
        putFlag(KEY_HIDE_ONLINE, value);
        final boolean hide = value;
        new Thread(() -> {
            try {
                ArrayList<TLRPC.PrivacyRule> rules = new ArrayList<>();
                rules.add(hide ? new TLRPC.TL_privacyValueDisallowAll() : new TLRPC.TL_privacyValueAllowAll());
                ContactsController.getInstance(UserConfig.selectedAccount).setPrivacyRules(rules, ContactsController.PRIVACY_RULES_TYPE_LASTSEEN);
            } catch (Throwable ignore) {
            }
        }, "silent-privacy").start();
    }

    public static boolean allowRestricted() {
        if (!isOwnerAccount()) return false;
        if (featureDisabled("allow_restricted")) return false;
        return getFlag(KEY_ALLOW_RESTRICTED, false);
    }

    public static void setAllowRestricted(boolean value) {
        putFlag(KEY_ALLOW_RESTRICTED, value);
    }

    public static boolean keepDeletedInline() {
        if (!isOwnerAccount()) return false;
        if (featureDisabled("keep_deleted_inline")) return false;
        return getFlag(KEY_KEEP_DELETED, false);
    }

    public static void setKeepDeletedInline(boolean value) {
        putFlag(KEY_KEEP_DELETED, value);
    }

    public static boolean isBanned(long userId) {
        if (userId <= 0) {
            return false;
        }
        String stored = getStr(KEY_BANNED, null);
        if (TextUtils.isEmpty(stored)) {
            return false;
        }
        for (String part : stored.split(",")) {
            try {
                if (Long.parseLong(part.trim()) == userId) {
                    return true;
                }
            } catch (Throwable ignore) {
            }
        }
        return false;
    }

    public static boolean shouldBlockLaunch() {
        try {
            UserConfig config = UserConfig.getInstance(UserConfig.selectedAccount);
            return config != null && config.isClientActivated() && isBanned(config.getClientUserId());
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static String banMessage() {
        String message = getStr(KEY_BAN_MESSAGE, null);
        if (TextUtils.isEmpty(message)) {
            return DEFAULT_BAN_MESSAGE;
        }
        return message;
    }

    private static ArrayList<Long> developerIds() {
        ArrayList<Long> ids = new ArrayList<>();
        ids.add(DEFAULT_DEVELOPER_ID);
        String stored = getStr(KEY_DEV_IDS, null);
        if (!TextUtils.isEmpty(stored)) {
            for (String part : stored.split(",")) {
                try {
                    long id = Long.parseLong(part.trim());
                    if (id != 0 && !ids.contains(id)) {
                        ids.add(id);
                    }
                } catch (Throwable ignore) {
                }
            }
        }
        return ids;
    }

    public static boolean isDeveloper(long userId) {
        try {
            return userId > 0 && developerIds().contains(userId);
        } catch (Throwable ignore) {
            return false;
        }
    }

    public static CharSequence decorateName(CharSequence name, long userId) {
        if (name == null) {
            return "";
        }
        try {
            if (!isDeveloper(userId)) {
                return name;
            }
            return new SpannableStringBuilder(name).append(BADGE);
        } catch (Throwable ignore) {
            return name;
        }
    }

    private static String endpoint(String rawUrl) {
        if (TextUtils.isEmpty(CONTROL_BASE)) return rawUrl;
        String name = rawUrl.substring(rawUrl.lastIndexOf('/') + 1);
        return CONTROL_BASE + "/" + name;
    }

    private static String readBody(String primary, String fallback) {
        String body = readBodyOnce(primary);
        if (body == null && fallback != null && !fallback.equals(primary)) body = readBodyOnce(fallback);
        return body;
    }

    private static String readBodyOnce(String url) {
        HttpURLConnection c = null;
        try {
            c = (HttpURLConnection) new URL(url).openConnection();
            c.setConnectTimeout(8000);
            c.setReadTimeout(8000);
            c.setRequestProperty("Accept", "application/json");
            c.setInstanceFollowRedirects(false);
            c.setRequestMethod("GET");
            if (c.getResponseCode() != 200) return null;
            StringBuilder sb = new StringBuilder();
            BufferedReader r = new BufferedReader(new InputStreamReader(c.getInputStream()));
            String line;
            while ((line = r.readLine()) != null) sb.append(line);
            r.close();
            return sb.toString();
        } catch (Throwable ignore) {
            return null;
        } finally {
            if (c != null) c.disconnect();
        }
    }

    public static void refreshDevelopers() {
        try {
            final long now = System.currentTimeMillis();
            if (now - getNum(KEY_DEV_FETCHED, 0) < 6L * 60 * 60 * 1000) {
                return;
            }
            new Thread(() -> {
                try {
                    String fetched = readBody(endpoint(DEVELOPERS_URL), DEVELOPERS_URL);
                    if (fetched == null) return;
                    JSONArray array = new JSONObject(fetched).optJSONArray("ids");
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
                    putStr(KEY_DEV_IDS, ids.toString());
                    putNum(KEY_DEV_FETCHED, now);
                } catch (Throwable ignore) {
                }
            }, "silent-developers").start();
        } catch (Throwable ignore) {
        }
    }

    public static void logDeleted(int account, long dialogId, ArrayList<Integer> ids) {
        try {
            if (!keepHistory() || ids == null || ids.isEmpty()) {
                return;
            }
            final ArrayList<Integer> copy = new ArrayList<>(ids);
            new Thread(() -> {
                try {
                    MessagesStorage storage = MessagesStorage.getInstance(account);
                    String stamp = new SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(new Date());
                    JSONArray history = new JSONArray(getStr(KEY_HISTORY, "[]"));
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
                    putStr(KEY_HISTORY, trimmed.toString());
                } catch (Throwable ignore) {
                }
            }, "silent-history").start();
        } catch (Throwable ignore) {
        }
    }

    public static String deletedHistory() {
        return getStr(KEY_HISTORY, "[]");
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
                if (!isNewer(tag)) {
                    putStr("silent_update_tag", "");
                    putStr("silent_update_url", "");
                    return;
                }
                android.util.Log.i("SilentFeatures", "update available: " + tag + " " + page);
                putStr("silent_update_tag", tag);
                putStr("silent_update_url", page);
            } catch (Throwable ignore) {
            } finally {
                if (connection != null) {
                    connection.disconnect();
                }
            }
        }, "silent-update").start();
    }

    public static boolean featureDisabled(String name) {
        String stored = getStr(KEY_CONTROL_DISABLED, null);
        if (stored == null || stored.isEmpty() || name == null) {
            return false;
        }
        for (String part : stored.split(",")) {
            if (name.equals(part.trim())) {
                return true;
            }
        }
        return false;
    }

    public static void refreshControl() {
        try {
            final long now = System.currentTimeMillis();
            if (now - getNum(KEY_CONTROL_FETCHED, 0) < 1800000L) return;
            new Thread(() -> {
                try {
                    String fetched = readBody(endpoint(CONTROL_URL), CONTROL_URL);
                    if (fetched == null) return;
                    JSONObject o = new JSONObject(fetched);
                    StringBuilder dis = new StringBuilder();
                    JSONArray arr = o.optJSONArray("disabled");
                    if (arr != null) {
                        for (int a = 0; a < arr.length(); a++) {
                            if (dis.length() > 0) dis.append(',');
                            dis.append(arr.optString(a, ""));
                        }
                    }
                    JSONArray bannedArr = o.optJSONArray("banned");
                    StringBuilder banned = new StringBuilder();
                    if (bannedArr != null) {
                        for (int a = 0; a < bannedArr.length(); a++) {
                            long id = bannedArr.optLong(a, 0);
                            if (id > 0) {
                                if (banned.length() > 0) banned.append(',');
                                banned.append(id);
                            }
                        }
                    }
                    putStr(KEY_CONTROL_MIN, o.optString("min_version", ""));
                    putStr(KEY_CONTROL_URL, o.optString("update_url", ""));
                    putStr(KEY_CONTROL_NOTICE, o.optString("notice", ""));
                    putStr(KEY_CONTROL_DISABLED, dis.toString());
                    putStr(KEY_BANNED, banned.toString());
                    putStr(KEY_BAN_MESSAGE, o.optString("ban_message", ""));
                    putNum(KEY_CONTROL_FETCHED, now);
                    maybeShowControl();
                    applyBanIfNeeded();
                } catch (Throwable ignore) {
                }
            }, "silent-control").start();
        } catch (Throwable ignore) {
        }
    }

    public static String controlNotice() {
        return getStr(KEY_CONTROL_NOTICE, null);
    }

    public static String controlUpdateUrl() {
        return getStr(KEY_CONTROL_URL, null);
    }

    public static boolean updateRequired() {
        String min = getStr(KEY_CONTROL_MIN, null);
        return !TextUtils.isEmpty(min) && isNewer(min);
    }

    public static boolean isNewer(String tag) {
        try {
            int[] remote = parseVersion(tag);
            int[] local = parseVersion(BuildVars.BUILD_VERSION_STRING);
            for (int a = 0; a < 3; a++) {
                if (remote[a] != local[a]) {
                    return remote[a] > local[a];
                }
            }
        } catch (Throwable ignore) {
        }
        return false;
    }

    private static int[] parseVersion(String value) {
        int[] result = new int[]{0, 0, 0};
        if (value == null) {
            return result;
        }
        String clean = value.trim();
        if (clean.startsWith("v") || clean.startsWith("V")) {
            clean = clean.substring(1);
        }
        int dash = clean.indexOf('-');
        if (dash > 0) {
            clean = clean.substring(0, dash);
        }
        String[] parts = clean.split("[.]");
        for (int a = 0; a < 3 && a < parts.length; a++) {
            try {
                result[a] = Integer.parseInt(parts[a].replaceAll("[^0-9]", ""));
            } catch (Throwable ignore) {
            }
        }
        return result;
    }

    public static String availableUpdateTag() {
        String tag = getStr("silent_update_tag", null);
        return TextUtils.isEmpty(tag) ? null : tag;
    }

    public static String availableUpdateUrl() {
        String url = getStr("silent_update_url", null);
        return TextUtils.isEmpty(url) ? null : url;
    }

    private static java.lang.ref.WeakReference<android.app.Activity> controlActivity;

    public static void attachActivity(android.app.Activity activity) {
        try {
            controlActivity = new java.lang.ref.WeakReference<>(activity);
        } catch (Throwable ignore) {
        }
    }

    private static void applyBanIfNeeded() {
        try {
            UserConfig config = UserConfig.getInstance(UserConfig.selectedAccount);
            if (config == null || !isBanned(config.getClientUserId())) {
                return;
            }
            AndroidUtilities.runOnUIThread(() -> {
                try {
                    android.app.Activity activity = controlActivity == null ? null : controlActivity.get();
                    if (activity != null && !activity.isFinishing()) {
                        activity.recreate();
                    }
                } catch (Throwable ignore) {
                }
            });
        } catch (Throwable ignore) {
        }
    }

    public static void maybeShowControl() {
        try {
            final android.app.Activity activity = controlActivity == null ? null : controlActivity.get();
            if (activity == null || activity.isFinishing()) return;
            final boolean required = updateRequired();
            final String notice = controlNotice();
            if (!required && TextUtils.isEmpty(notice)) return;
            if (!required && notice.equals(getStr("silent_notice_shown", ""))) return;
            putStr("silent_notice_shown", notice);
            AndroidUtilities.runOnUIThread(() -> {
                try {
                    android.app.AlertDialog.Builder b = new android.app.AlertDialog.Builder(activity);
                    b.setTitle(required ? "Update required" : "Silent Chat");
                    b.setMessage(required ? "This version of Silent Chat is no longer supported. Please update to keep using it." : notice);
                    if (required) {
                        b.setCancelable(false);
                        b.setPositiveButton("Update", (dialog, which) -> {
                            String url = controlUpdateUrl();
                            if (!TextUtils.isEmpty(url)) {
                                try {
                                    activity.startActivity(new android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)));
                                } catch (Throwable ignore) {
                                }
                            }
                        });
                    } else {
                        b.setPositiveButton("OK", null);
                    }
                    b.show();
                } catch (Throwable ignore) {
                }
            });
        } catch (Throwable ignore) {
        }
    }
}
