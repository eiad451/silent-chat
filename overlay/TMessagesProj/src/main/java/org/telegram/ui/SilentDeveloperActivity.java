/*
 * Silent Chat - owner-only developer screen.
 * Reference implementation for Telegram Android 13.4.6 (GPL-2.0).
 * Written against the real API surface of that version; not compiled here.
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

    private static final long OWNER_ID = 7933531187L;

    private SharedPreferences prefs;
    private LinearLayout content;

    @Override
    public boolean onFragmentCreate() {
        if (UserConfig.getInstance(currentAccount).getClientUserId() != OWNER_ID) {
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

    private void addSwitch(String key, boolean def, String title, String subtitle) {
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
        sw.setChecked(prefs.getBoolean(key, def));
        sw.setOnCheckedChangeListener((buttonView, isChecked) ->
                prefs.edit().putBoolean(key, isChecked).apply());
        row.addView(sw, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        content.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addFeatureSwitch(String title, String subtitle, boolean initial, final boolean isSilentMode) {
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
        sw.setChecked(initial);
        sw.setOnCheckedChangeListener((buttonView, isChecked) -> {
            if (isSilentMode) {
                org.telegram.messenger.SilentFeatures.setSilentMode(isChecked);
            } else {
                org.telegram.messenger.SilentFeatures.setKeepHistory(isChecked);
            }
        });
        row.addView(sw, LayoutHelper.createLinear(LayoutHelper.WRAP_CONTENT, LayoutHelper.WRAP_CONTENT, Gravity.CENTER_VERTICAL));
        content.addView(row, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
    }

    private void addInfo(String text) {
        TextView tv = new TextView(getContext());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 13);
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        tv.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(8), AndroidUtilities.dp(21), AndroidUtilities.dp(16));
        tv.setText(text);
        content.addView(tv, LayoutHelper.createLinear(LayoutHelper.MATCH_PARENT, LayoutHelper.WRAP_CONTENT));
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
        addInfo("Silent Chat " + BuildVars.BUILD_VERSION_STRING + "  -  owner tools, visible only to user id " + OWNER_ID);
        addSwitch("silent_force_update", false, "Force update prompt", "Show the update prompt to every user on next launch");
        addSwitch("silent_feature_flags", false, "Experimental feature flags", "Enable unfinished features on this device only");
        addSwitch("silent_logs", BuildVars.LOGS_ENABLED, "Debug and logs screen", "Write verbose logs and expose the log viewer");

        addTitle("Branding");
        addSwitch("silent_branding_badge", true, "Show developer credit", "Your name under the app version in About");
        addSwitch("silent_glass_default", true, "Glass theme as default", "New installs open with Silent Glass Dark");

        addTitle("Silent");
        addSwitch("silent_hide_typing", false, "Hide typing indicator", "Client side only, for this device");
        addSwitch("silent_local_only_deletes", false, "Local-only message delete", "Delete from this device without the server request");

        addTitle("Silent mode");
        addFeatureSwitch("Silent mode", "No read receipts, no typing indicator", org.telegram.messenger.SilentFeatures.silentMode(), true);
        addFeatureSwitch("Keep deleted messages", "Store the text of messages deleted on this device", org.telegram.messenger.SilentFeatures.keepHistory(), false);

        return fragmentView;
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        return new ArrayList<>();
    }
}
