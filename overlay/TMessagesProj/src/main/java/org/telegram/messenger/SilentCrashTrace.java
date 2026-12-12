/*
 * Crash tracing for a diagnostic build. GPL-2.0, same as the rest of the app.
 *
 * Nothing here changes how the app behaves: the uncaught exception handler writes the trace to
 * a file and then hands the throwable to the previous handler, so the app still closes exactly
 * as it does today. On the next launch the trace is copied to the clipboard and shown, so it
 * can be pasted into a message without a computer.
 */
package org.telegram.messenger;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.os.Build;
import android.os.Environment;

import java.io.File;
import java.io.FileOutputStream;
import java.io.PrintWriter;
import java.io.StringWriter;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicBoolean;

public class SilentCrashTrace {

    private static final String CRASH_FILE = "silent-crash.txt";          // last crash, shown on the next launch
    private static final String PENDING_FILE = "silent-crash-pending.txt"; // not accepted by the server yet
    private static final String SHOWN_FILE = "silent-crash-shown.txt";
    private static final String UPLOAD_URL = "https://silent-chat-control.eiadhossam703.workers.dev/crash";
    private static final String LAUNCH_FILE = "silent-launches.txt";
    private static final AtomicBoolean installed = new AtomicBoolean(false);
    private static Context appContext;

    private static String now() {
        return new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(new Date());
    }

    private static String version() {
        try {
            return BuildVars.BUILD_VERSION_STRING;
        } catch (Throwable ignore) {
            return "unknown";
        }
    }

    /** Installs the handler once. Safe to call from a provider and again later. */
    public static void install(Context context) {
        if (context != null) {
            appContext = context.getApplicationContext();
        }
        if (!installed.compareAndSet(false, true)) {
            return;
        }
        final Thread.UncaughtExceptionHandler previous = Thread.getDefaultUncaughtExceptionHandler();
        Thread.setDefaultUncaughtExceptionHandler((thread, throwable) -> {
            try {
                write(throwable, thread);
            } catch (Throwable ignore) {
            }
            if (previous != null) {
                previous.uncaughtException(thread, throwable);
            }
        });
    }

    private static void write(Throwable throwable, Thread thread) {
        StringWriter sw = new StringWriter();
        PrintWriter pw = new PrintWriter(sw);
        pw.println("Silent Chat crash report");
        pw.println("when: " + now());
        pw.println("version: " + version());
        pw.println("device: " + Build.MANUFACTURER + " " + Build.MODEL);
        pw.println("android: " + Build.VERSION.RELEASE + " (sdk " + Build.VERSION.SDK_INT + ")");
        crashThread = thread == null ? "?" : thread.getName();
        pw.println("thread: " + crashThread);
        pw.println();
        throwable.printStackTrace(pw);
        pw.flush();
        final String report = sw.toString();
        writeBoth(appContext, CRASH_FILE, report);
        writeBoth(appContext, PENDING_FILE, report);
        // The process is about to die, so give the upload a short, bounded chance.
        // If it does not land, PENDING_FILE stays and the next launch retries it.
        final Context context = appContext;
        Thread upload = new Thread(() -> uploadPending(context), "silent-crash-upload");
        upload.start();
        try {
            upload.join(4000);
        } catch (InterruptedException ignore) {
        }
    }

    private static boolean upload(String report) {
        java.net.HttpURLConnection c = null;
        try {
            org.json.JSONObject body = new org.json.JSONObject();
            body.put("version", version());
            body.put("device", Build.MANUFACTURER + " " + Build.MODEL);
            body.put("android", Build.VERSION.RELEASE + " (sdk " + Build.VERSION.SDK_INT + ")");
            body.put("thread", crashThread == null ? "?" : crashThread);
            body.put("stack", report);
            byte[] payload = body.toString().getBytes("UTF-8");
            if (payload.length > 64 * 1024) {
                return false;
            }
            c = (java.net.HttpURLConnection) new java.net.URL(UPLOAD_URL).openConnection();
            c.setConnectTimeout(5000);
            c.setReadTimeout(5000);
            c.setRequestMethod("POST");
            c.setRequestProperty("Content-Type", "application/json; charset=utf-8");
            c.setDoOutput(true);
            c.setFixedLengthStreamingMode(payload.length);
            try (java.io.OutputStream out = c.getOutputStream()) {
                out.write(payload);
            }
            int code = c.getResponseCode();
            // 503 storage unavailable and 429 rate limited are both retry-later, so keep the file
            return code >= 200 && code < 300;
        } catch (Throwable ignore) {
            return false;
        } finally {
            if (c != null) {
                c.disconnect();
            }
        }
    }

    private static String crashThread;

    /** Uploads the pending report, if any, and clears it only when the server accepted it. */
    static void uploadPending(Context context) {
        if (context == null) {
            return;
        }
        try {
            String pending = read(context, PENDING_FILE);
            if (pending == null || pending.length() == 0) {
                return;
            }
            if (upload(pending)) {
                try {
                    context.deleteFile(PENDING_FILE);
                } catch (Throwable ignore) {
                }
                try {
                    java.io.File dir = context.getExternalFilesDir(null);
                    if (dir != null) {
                        new java.io.File(dir, PENDING_FILE).delete();
                    }
                } catch (Throwable ignore) {
                }
            }
        } catch (Throwable ignore) {
        }
    }

    private static void writeBoth(Context context, String name, String text) {
        if (context == null) {
            return;
        }
        try {
            try (FileOutputStream out = context.openFileOutput(name, Context.MODE_PRIVATE)) {
                out.write(text.getBytes("UTF-8"));
            }
        } catch (Throwable ignore) {
        }
        try {
            File dir = context.getExternalFilesDir(null);
            if (dir != null) {
                if (!dir.exists()) {
                    dir.mkdirs();
                }
                try (FileOutputStream out = new FileOutputStream(new File(dir, name))) {
                    out.write(text.getBytes("UTF-8"));
                }
            }
        } catch (Throwable ignore) {
        }
    }

    private static String read(Context context, String name) {
        if (context == null) {
            return null;
        }
        try (java.io.FileInputStream in = context.openFileInput(name)) {
            byte[] buf = new byte[(int) in.getChannel().size()];
            int n = in.read(buf);
            if (n <= 0) {
                return null;
            }
            return new String(buf, 0, n, "UTF-8");
        } catch (Throwable ignore) {
            return null;
        }
    }

    /** Records that a process got this far, so a build that dies earlier still leaves a trace. */
    public static void noteLaunch(Context context) {
        install(context);
        try {
            new Thread(() -> uploadPending(context), "silent-crash-retry").start();
        } catch (Throwable ignore) {
        }
        try {
            String line = "launch " + now() + " version " + version()
                    + " device " + Build.MODEL + " android " + Build.VERSION.RELEASE + "\n";
            String previous = read(context, LAUNCH_FILE);
            String text = (previous == null ? "" : previous) + line;
            // keep the last 50 lines
            String[] lines = text.split("\n");
            if (lines.length > 50) {
                StringBuilder sb = new StringBuilder();
                for (int i = lines.length - 50; i < lines.length; i++) {
                    sb.append(lines[i]).append('\n');
                }
                text = sb.toString();
            }
            writeBoth(context, LAUNCH_FILE, text);
        } catch (Throwable ignore) {
        }
    }

    /** Shows the previous crash, if there is one, and puts it on the clipboard. */
    public static void showLastCrashIfAny(final Activity activity) {
        if (activity == null) {
            return;
        }
        final String crash = read(activity, CRASH_FILE);
        if (crash == null || crash.length() == 0) {
            return;
        }
        try {
            ClipboardManager clipboard = (ClipboardManager) activity.getSystemService(Context.CLIPBOARD_SERVICE);
            if (clipboard != null) {
                clipboard.setPrimaryClip(ClipData.newPlainText("Silent Chat crash", crash));
            }
        } catch (Throwable ignore) {
        }
        try {
            writeBoth(activity, SHOWN_FILE, crash);
            activity.deleteFile(CRASH_FILE);
            android.widget.TextView body = new android.widget.TextView(activity);
            body.setText(crash);
            body.setTextSize(11);
            body.setPadding(24, 24, 24, 24);
            android.widget.ScrollView scroll = new android.widget.ScrollView(activity);
            scroll.addView(body);
            new AlertDialog.Builder(activity)
                    .setTitle("Last crash (copied to clipboard)")
                    .setView(scroll)
                    .setPositiveButton("OK", null)
                    .show();
        } catch (Throwable ignore) {
        }
    }

    public static String lastCrashText(Context context) {
        return read(context, CRASH_FILE);
    }

    public static String launchLog(Context context) {
        return read(context, LAUNCH_FILE);
    }
}
