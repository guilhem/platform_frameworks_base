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

package android.widget;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.content.Context;
import android.content.pm.ApplicationInfo;
import android.content.res.Configuration;
import android.graphics.Rect;
import android.icu.util.Calendar;
import android.view.ContextThemeWrapper;
import android.view.KeyEvent;
import android.view.MotionEvent;
import android.view.View;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityNodeProvider;

import androidx.test.InstrumentationRegistry;
import androidx.test.annotation.UiThreadTest;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SmallTest;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Locale;

@RunWith(AndroidJUnit4.class)
@SmallTest
public class SimpleMonthViewDecadeTest {
    @Test
    @UiThreadTest
    public void republicanMonthHasThreeDecadesAndUsesTenDayKeyboardStep() {
        SimpleMonthView view = new SimpleMonthView(republicanContext());
        view.setMonthParams(1, 0, 235, Calendar.MONDAY, 1, 30);
        layout(view, View.LAYOUT_DIRECTION_LTR);

        Rect day1 = bounds(view, 1);
        int rowHeight = day1.height();
        for (int day = 1; day <= 30; day++) {
            Rect cell = bounds(view, day);
            assertEquals(day1.left + ((day - 1) % 10) * day1.width(), cell.left);
            assertEquals(day1.top + ((day - 1) / 10) * rowHeight, cell.top);
        }
        assertFalse(view.getBoundsForDay(31, new Rect()));

        int[] selected = {-1};
        view.setOnDayClickListener((ignored, day) -> selected[0] = day.get(Calendar.DAY_OF_MONTH));
        assertTrue(keyDown(view, KeyEvent.KEYCODE_DPAD_DOWN));
        assertTrue(keyDown(view, KeyEvent.KEYCODE_DPAD_CENTER));
        assertEquals(11, selected[0]);

        AccessibilityNodeProvider nodes = view.getAccessibilityNodeProvider();
        AccessibilityNodeInfo node = nodes.createAccessibilityNodeInfo(11);
        assertTrue(node.getContentDescription().toString().startsWith("Primidi,"));
        assertTrue(nodes.performAction(20, AccessibilityNodeInfo.ACTION_CLICK, null));
        assertEquals(20, selected[0]);
    }

    @Test
    @UiThreadTest
    public void complementaryDaysUseOneRtlRowWithNoExtraTouchTargets() {
        SimpleMonthView view = new SimpleMonthView(republicanContext());
        view.setMonthParams(1, 12, 234, Calendar.MONDAY, 1, 6);
        layout(view, View.LAYOUT_DIRECTION_RTL);

        final Rect day1 = bounds(view, 1);
        final Rect day6 = bounds(view, 6);
        assertEquals(day1.top, day6.top);
        assertEquals(day1.left - 5 * day1.width(), day6.left);
        assertFalse(view.getBoundsForDay(7, new Rect()));

        int[] selected = {-1};
        view.setOnDayClickListener((ignored, day) -> selected[0] = day.get(Calendar.DAY_OF_MONTH));
        assertTrue(touch(view, MotionEvent.ACTION_DOWN, day6.centerX(), day6.centerY()));
        assertTrue(touch(view, MotionEvent.ACTION_UP, day6.centerX(), day6.centerY()));
        assertEquals(6, selected[0]);
        assertFalse(touch(view, MotionEvent.ACTION_DOWN,
                day6.centerX() - day6.width(), day6.centerY()));

        AccessibilityNodeInfo node = view.getAccessibilityNodeProvider()
                .createAccessibilityNodeInfo(6);
        assertTrue(node.getContentDescription().toString().startsWith("Révolution,"));

        view.setMonthParams(1, 12, 235, Calendar.MONDAY, 1, 6);
        assertTrue(view.getBoundsForDay(5, new Rect()));
        assertFalse(view.getBoundsForDay(6, new Rect()));
    }

    @Test
    @UiThreadTest
    public void gregorianMonthKeepsItsSevenColumnWeek() {
        SimpleMonthView view = new SimpleMonthView(localizedContext(Locale.US));
        view.setMonthParams(1, Calendar.JANUARY, 2023, Calendar.MONDAY, 1, 31);
        layout(view, View.LAYOUT_DIRECTION_LTR);

        Rect day1 = bounds(view, 1); // Sunday, the last column.
        Rect day2 = bounds(view, 2); // Monday, the first column of the next row.
        assertEquals(day2.left + 6 * day2.width(), day1.left);
        assertEquals(day1.bottom, day2.top);
        assertEquals(day2.top, bounds(view, 8).top);
        assertEquals(day2.bottom, bounds(view, 9).top);
    }

    @Test
    @UiThreadTest
    public void materialPickerNamesTheRepublicanDayAndExposesTheCivilDate() {
        DatePicker picker = new DatePicker(republicanContext(), null, 0,
                android.R.style.Widget_Material_DatePicker);
        TextView header = picker.findViewById(com.android.internal.R.id.date_picker_header_date);
        picker.init(2026, Calendar.SEPTEMBER, 23, null);
        assertTrue(header.getText().toString().startsWith("Primidi,"));
        assertEquals(2026, picker.getYear());
        assertEquals(Calendar.SEPTEMBER, picker.getMonth());
        assertEquals(23, picker.getDayOfMonth());

        picker.updateDate(2026, Calendar.SEPTEMBER, 22);
        assertTrue(header.getText().toString().startsWith("Révolution,"));
        assertEquals(22, picker.getDayOfMonth());
    }

    private static Context republicanContext() {
        Locale locale = Locale.forLanguageTag("fr-FR-u-ca-frrev");
        assumeTrue(Calendar.getInstance(locale).getType().equals("frrev"));
        return localizedContext(locale);
    }

    private static Context localizedContext(Locale locale) {
        Context base = InstrumentationRegistry.getTargetContext();
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        Context localized = base.createConfigurationContext(config);
        ApplicationInfo appInfo = new ApplicationInfo(localized.getApplicationInfo());
        appInfo.flags |= ApplicationInfo.FLAG_SUPPORTS_RTL;
        return new ContextThemeWrapper(localized, android.R.style.Theme_Material_Light) {
            @Override
            public ApplicationInfo getApplicationInfo() {
                return appInfo;
            }
        };
    }

    private static void layout(SimpleMonthView view, int layoutDirection) {
        view.setLayoutDirection(layoutDirection);
        view.measure(View.MeasureSpec.makeMeasureSpec(401, View.MeasureSpec.EXACTLY),
                View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED));
        view.layout(0, 0, view.getMeasuredWidth(), view.getMeasuredHeight());
    }

    private static Rect bounds(SimpleMonthView view, int day) {
        Rect bounds = new Rect();
        assertTrue(view.getBoundsForDay(day, bounds));
        return bounds;
    }

    private static boolean keyDown(SimpleMonthView view, int keyCode) {
        return view.onKeyDown(keyCode, new KeyEvent(KeyEvent.ACTION_DOWN, keyCode));
    }

    private static boolean touch(SimpleMonthView view, int action, int x, int y) {
        MotionEvent event = MotionEvent.obtain(0, 0, action, x, y, 0);
        try {
            return view.onTouchEvent(event);
        } finally {
            event.recycle();
        }
    }
}
