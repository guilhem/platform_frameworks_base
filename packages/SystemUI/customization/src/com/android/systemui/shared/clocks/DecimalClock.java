/*
 * Copyright (C) 2026 The Android Open Source Project
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *      http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */

package com.android.systemui.shared.clocks;

import android.content.BroadcastReceiver;
import android.content.ContentResolver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.database.ContentObserver;
import android.os.UserHandle;
import android.provider.Settings;
import android.text.TextUtils;
import android.text.format.DateFormat;
import android.view.Display;
import android.widget.TextView;

import java.util.Calendar;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/** Displays decimal hours based on the time of day in the current civil time zone. */
public final class DecimalClock {
    private static final String SETTING = "decimal_clock";
    private static final int MILLIS_PER_DECIMAL_SECOND = 864;
    private static final int MILLIS_PER_DECIMAL_MINUTE = 100 * MILLIS_PER_DECIMAL_SECOND;

    // Registration and formatting take place on the main thread.
    private static final Map<TextView, DecimalClock> sAttached = new HashMap<>();

    private final TextView mView;
    private final Runnable mRefresh;
    private final ContentObserver mObserver;
    private final BroadcastReceiver mReceiver;
    private boolean mEnabled;

    private DecimalClock(TextView view, Runnable refresh) {
        mView = view;
        mRefresh = refresh;
        mObserver = new ContentObserver(view.getHandler()) {
            @Override
            public void onChange(boolean selfChange) {
                readSettingAndRefresh();
            }
        };
        mReceiver = new BroadcastReceiver() {
            @Override
            public void onReceive(Context context, Intent intent) {
                readSettingAndRefresh();
            }
        };
    }

    public static void attach(TextView view, Runnable refresh) {
        DecimalClock clock = new DecimalClock(view, refresh);
        sAttached.put(view, clock);
        Context context = view.getContext();
        context.getContentResolver().registerContentObserver(Settings.Secure.getUriFor(SETTING),
                false, clock.mObserver, UserHandle.USER_ALL);
        IntentFilter filter = new IntentFilter(Intent.ACTION_USER_SWITCHED);
        filter.addAction(Intent.ACTION_SCREEN_ON);
        filter.addAction(Intent.ACTION_SCREEN_OFF);
        context.registerReceiverAsUser(clock.mReceiver, UserHandle.ALL, filter, null,
                view.getHandler(), Context.RECEIVER_EXPORTED);
        clock.readSettingAndRefresh();
    }

    public static void detach(TextView view) {
        DecimalClock clock = sAttached.remove(view);
        if (clock == null) return;
        Context context = view.getContext();
        context.getContentResolver().unregisterContentObserver(clock.mObserver);
        context.unregisterReceiver(clock.mReceiver);
        view.removeCallbacks(clock.mRefresh);
    }

    private void readSettingAndRefresh() {
        if (sAttached.get(mView) != this) return;
        ContentResolver resolver = mView.getContext().getContentResolver();
        boolean enabled = Settings.Secure.getIntForUser(resolver, SETTING, 0,
                UserHandle.USER_CURRENT) != 0;
        if (mEnabled != enabled) {
            mEnabled = enabled;
            mView.removeCallbacks(mRefresh);
            mRefresh.run();
        } else if (enabled) {
            // Recompute after wake, even if a pending tick was stopped while the screen was off.
            mRefresh.run();
        }
    }

    public static boolean isEnabled(TextView view) {
        DecimalClock clock = sAttached.get(view);
        return clock != null && clock.mEnabled;
    }

    public static boolean updateStatusBar(TextView view, Calendar time, boolean seconds) {
        DecimalClock clock = sAttached.get(view);
        if (clock == null || !clock.mEnabled) return false;
        String text = format(time, locale(view), seconds, false);
        if (!TextUtils.equals(view.getText(), text)) view.setText(text);
        view.setContentDescription(text);
        clock.schedule(time, seconds);
        return true;
    }

    public static CharSequence formatKeyguard(
            TextView view, CharSequence pattern, Calendar time, boolean stacked) {
        DecimalClock clock = sAttached.get(view);
        if (clock == null || !clock.mEnabled) return DateFormat.format(pattern, time);
        clock.schedule(time, false);
        return format(time, locale(view), false, stacked);
    }

    public static CharSequence describeKeyguard(TextView view, CharSequence pattern, Calendar time) {
        return isEnabled(view)
                ? format(time, locale(view), false, false) : DateFormat.format(pattern, time);
    }

    private static Locale locale(TextView view) {
        return view.getResources().getConfiguration().getLocales().get(0);
    }

    private void schedule(Calendar time, boolean seconds) {
        mView.removeCallbacks(mRefresh);
        Display display = mView.getDisplay();
        if (display != null && (display.getState() == Display.STATE_ON
                || display.getState() == Display.STATE_DOZE)) {
            mView.postDelayed(mRefresh, delayToNextTick(time, seconds));
        }
    }

    static String format(Calendar time, Locale locale, boolean seconds, boolean stacked) {
        int ticks = millisOfDay(time) / MILLIS_PER_DECIMAL_SECOND;
        int hours = ticks / 10_000;
        int minutes = ticks / 100 % 100;
        if (seconds) return String.format(locale, "%d:%02d:%02d", hours, minutes, ticks % 100);
        return String.format(locale, stacked ? "%d\n%02d" : "%d:%02d", hours, minutes);
    }

    static int delayToNextTick(Calendar time, boolean seconds) {
        int period = seconds ? MILLIS_PER_DECIMAL_SECOND : MILLIS_PER_DECIMAL_MINUTE;
        return period - millisOfDay(time) % period;
    }

    private static int millisOfDay(Calendar time) {
        int minutes = time.get(Calendar.HOUR_OF_DAY) * 60 + time.get(Calendar.MINUTE);
        int seconds = minutes * 60 + time.get(Calendar.SECOND);
        return seconds * 1000 + time.get(Calendar.MILLISECOND);
    }
}
