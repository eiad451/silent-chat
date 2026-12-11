/*
 * Silent Chat - owner-only developer control screen. GPL-2.0.
 * Visible only for user ids in the developer list (built-in 7933531187 plus developers.json).
 */
package org.telegram.ui;

import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.BuildVars;
import org.telegram.messenger.MessagesController;
import org.telegram.messenger.R;
import org.telegram.messenger.UserConfig;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;
import org.telegram.ui.Components.LayoutHelper;

import java.util.ArrayList;

public class SilentDeveloperActivity extends BaseFragment {


    private SharedPreferences prefs;
    private LinearLayout content;

    @Override
    public boolean onFragmentCreate() {
        if (!org.telegram.messenger.SilentFeatures.isDeveloper(UserConfig.getInstance(currentAccount).getClientUserId())) {
            return false;
        }
        prefs = MessagesController.getGlobalMainSettings();
        return super.onFragmentCreate();
    }

    private void addTitle(String text) {
        TextView tv = new TextView(getContext());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        tv.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(16), AndroidUtilities.dp(21), AndroidUtilities.dp(6));
        tv.setText(text.toUpperCase());
        content.addView(tv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addInfo(String text) {
        TextView tv = new TextView(getContext());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        tv.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(8), AndroidUtilities.dp(21), AndroidUtilities.dp(16));
        tv.setText(text);
        content.addView(tv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addFeatureSwitch(final String key, String title, String subtitle, boolean initial) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(10), AndroidUtilities.dp(21), AndroidUtilities.dp(10));
        row.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        LinearLayout texts = new LinearLayout(getContext());
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(getContext());
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        t.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        t.setText(title);
        texts.addView(t, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        if (!TextUtils.isEmpty(subtitle)) {
            TextView s = new TextView(getContext());
            s.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
            s.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
            s.setText(subtitle);
            texts.addView(s, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        }
        row.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));
        Switch sw = new Switch(getContext());
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> applyToggle(key, isChecked));
        row.addView(sw, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        content.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void applyToggle(String key, boolean value) {
        if ("silent_mode".equals(key)) {
            org.telegram.messenger.SilentFeatures.setSilentMode(value);
        } else if ("keep_history".equals(key)) {
            org.telegram.messenger.SilentFeatures.setKeepHistory(value);
        } else if ("hide_online".equals(key)) {
            org.telegram.messenger.SilentFeatures.setHideOnline(value);
        } else if ("keep_deleted".equals(key)) {
            org.telegram.messenger.SilentFeatures.setKeepDeletedInline(value);
        } else if ("allow_restricted".equals(key)) {
            if (value) {
                warnThenAllowRestricted();
            } else {
                org.telegram.messenger.SilentFeatures.setAllowRestricted(false);
            }
        }
    }

    private void warnThenAllowRestricted() {
        try {
            new android.app.AlertDialog.Builder(getParentActivity())
                    .setTitle("Copy and save in restricted chats")
                    .setMessage("This lets you copy and save content from chats where the owner turned saving off. It defeats their setting, and forwarding those messages will still be refused by Telegram. Use it only for your own chats.")
                    .setPositiveButton("I understand, enable", (d, w) -> org.telegram.messenger.SilentFeatures.setAllowRestricted(true))
                    .setNegativeButton("Cancel", (d, w) -> { })
                    .show();
        } catch (Exception ignore) {
        }
    }

    private void addSwitchRow(final String prefKey, boolean initial, String title, String subtitle) {
        LinearLayout row = new LinearLayout(getContext());
        row.setOrientation(LinearLayout.HORIZONTAL);
        row.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(10), AndroidUtilities.dp(21), AndroidUtilities.dp(10));
        row.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundWhite));
        LinearLayout texts = new LinearLayout(getContext());
        texts.setOrientation(LinearLayout.VERTICAL);
        TextView t = new TextView(getContext());
        t.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 16);
        t.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        t.setText(title);
        texts.addView(t, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        TextView s = new TextView(getContext());
        s.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        s.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        s.setText(subtitle);
        texts.addView(s, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
        row.addView(texts, LayoutHelper.createLinear(0, LayoutHelper.WRAP_CONTENT, 1f, Gravity.CENTER_VERTICAL));
        Switch sw = new Switch(getContext());
        sw.setChecked(prefs.getBoolean(prefKey, initial));
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> prefs.edit().putBoolean(prefKey, isChecked).apply());
        row.addView(sw, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        content.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("Silent Developer");
        actionBar.setActionBarMenuOnItemClick(new ActionBar.ActionBarMenuOnItemClick() {
            @Override
            public void onItemClick(int id) {
                if (id == -1) {
                    finishFragment();
                }
            }
        });

        fragmentView = new FrameLayout(context);
        fragmentView.setBackgroundColor(Theme.getColor(Theme.key_windowBackgroundGray));
        ScrollView scroll = new ScrollView(context);
        content = new LinearLayout(context);
        content.setOrientation(LinearLayout.VERTICAL);
        scroll.addView(content, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        ((FrameLayout) fragmentView).addView(scroll, LayoutHelper.createFrame(LayoutHelper.MATCH_PARENT, LayoutHelper.MATCH_PARENT));

        addTitle("Build");
        addInfo("Silent Chat " + BuildVars.BUILD_VERSION_STRING + "  -  owner tools. The badge is drawn by this app only; other Telegram clients never see it.");
        addSwitchRow("silent_logs", BuildVars.LOGS_ENABLED, "Debug and logs", "Verbose logs and the log viewer");

        addTitle("Ghost");
        addFeatureSwitch("silent_mode", "Silent mode", "No read receipts, no typing, no story view receipts", org.telegram.messenger.SilentFeatures.silentMode());
        addFeatureSwitch("hide_online", "Hide online and last seen", "Sets your account privacy to Nobody. It is mutual: you also stop seeing other people's last seen and online.", org.telegram.messenger.SilentFeatures.hideOnline());
        addFeatureSwitch("keep_deleted", "Keep deleted messages in the chat", "Deleted-by-sender bubbles stay on screen for this session", org.telegram.messenger.SilentFeatures.keepDeletedInline());
        addFeatureSwitch("keep_history", "Save deleted text", "Keeps the text of deleted messages in a local list", org.telegram.messenger.SilentFeatures.keepHistory());
        addFeatureSwitch("allow_restricted", "Copy and save in restricted chats", "Defeats the chat owner's saving restriction, with a warning", org.telegram.messenger.SilentFeatures.allowRestricted());

        addTitle("Look");
        addInfo("Bubble size, corners, chat text size and per-chat wallpaper live in Settings, Chat Settings. Use them there so they follow the theme.");

        return fragmentView;
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        return new ArrayList<>();
    }
}
