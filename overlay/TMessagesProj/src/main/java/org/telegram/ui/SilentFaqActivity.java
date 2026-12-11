/*
 * Silent Chat - in-app help screen.
 * Reference implementation for Telegram Android 13.4.6 (GPL-2.0). Not compiled here.
 */
package org.telegram.ui;

import android.content.Context;
import android.util.TypedValue;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.telegram.messenger.AndroidUtilities;
import org.telegram.messenger.R;
import org.telegram.ui.ActionBar.ActionBar;
import org.telegram.ui.ActionBar.BaseFragment;
import org.telegram.ui.ActionBar.Theme;
import org.telegram.ui.ActionBar.ThemeDescription;

import java.util.ArrayList;

public class SilentFaqActivity extends BaseFragment {

    private LinearLayout content;

    private void addQuestion(String question, String answer) {
        TextView q = new TextView(getContext());
        q.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 15);
        q.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteBlackText));
        q.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(14), AndroidUtilities.dp(21), AndroidUtilities.dp(4));
        q.setText(question);
        content.addView(q, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        TextView a = new TextView(getContext());
        a.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 14);
        a.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        a.setPadding(AndroidUtilities.dp(21), 0, AndroidUtilities.dp(21), AndroidUtilities.dp(10));
        a.setText(answer);
        content.addView(a, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    private void addFooter() {
        TextView tv = new TextView(getContext());
        tv.setTextSize(TypedValue.COMPLEX_UNIT_DIP, 12);
        tv.setTextColor(Theme.getColor(Theme.key_windowBackgroundWhiteGrayText2));
        tv.setPadding(AndroidUtilities.dp(21), AndroidUtilities.dp(18), AndroidUtilities.dp(21), AndroidUtilities.dp(24));
        tv.setText("Silent Chat, developed by Eiad Hossam \u00A9 2026\n"
                + "Unofficial client built on the open-source Telegram for Android code (GPL-2.0). "
                + "Uses the Telegram API; not affiliated with or endorsed by Telegram.");
        content.addView(tv, new LinearLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
    }

    @Override
    public View createView(Context context) {
        actionBar.setBackButtonImage(R.drawable.ic_ab_back);
        actionBar.setAllowOverlayTitle(true);
        actionBar.setTitle("Help and FAQ");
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
        ((FrameLayout) fragmentView).addView(scroll, new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        addQuestion("What is Silent Chat?",
                "Silent Chat is an unofficial client built from the open-source Telegram for Android code. "
                        + "It uses the Telegram API and is part of the Telegram ecosystem. It is not affiliated with, "
                        + "endorsed by or produced by Telegram. Sponsored messages in channels are shown exactly as "
                        + "Telegram provides them; this app does not block or hide them.");
        addQuestion("How do I log in?",
                "Enter your phone number. Telegram sends the code to your other signed-in devices if you have any, otherwise by SMS or a phone call. If you turned on two-step verification, enter that password next.");
        addQuestion("How do I change the wallpaper?",
                "Settings, then Chat Settings, then Wallpaper. Solid colours, gradients, the built-in patterns, a photo from your gallery, and a different wallpaper for each chat.");
        addQuestion("How do I change the theme?",
                "Settings, then Chat Settings, then Theme. Silent Glass Dark is built in, and you can pick any other built-in theme or change the accent colour. Day and night switch separately.");
        addQuestion("How do I update?",
                "Open the Updates row in Settings, or download the new version from the same place you got this one. Android installs it over the old version as long as it is signed with the same key.");
        addQuestion("Something is broken",
                "Settings, then Report a problem. It copies your app version and device model and opens the issue tracker for this app on GitHub, so paste the text into a new issue.");

        addFooter();

        return fragmentView;
    }

    @Override
    public ArrayList<ThemeDescription> getThemeDescriptions() {
        return new ArrayList<>();
    }
}
