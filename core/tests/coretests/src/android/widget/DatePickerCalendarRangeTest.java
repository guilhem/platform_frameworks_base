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
import static org.junit.Assert.assertTrue;
import static org.junit.Assume.assumeTrue;

import android.content.Context;
import android.content.res.Configuration;
import android.icu.util.Calendar;
import android.view.ContextThemeWrapper;

import androidx.test.InstrumentationRegistry;
import androidx.test.annotation.UiThreadTest;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.filters.SmallTest;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Locale;

@RunWith(AndroidJUnit4.class)
@SmallTest
public class DatePickerCalendarRangeTest {
    @Test
    @UiThreadTest
    public void materialPickerKeepsDatesInTheRequestedCivilRange() {
        checkRange(android.R.style.Theme_Material_Light, android.R.style.Widget_Material_DatePicker);
    }

    @Test
    @UiThreadTest
    public void spinnerKeepsDatesInTheRequestedCivilRange() {
        checkRange(android.R.style.Theme_Holo_Light, android.R.style.Widget_Holo_DatePicker);
    }

    private static void checkRange(int theme, int style) {
        Locale locale = Locale.forLanguageTag("fr-FR-u-ca-frrev");
        assumeTrue(Calendar.getInstance(locale).getType().equals("frrev"));
        Context base = InstrumentationRegistry.getTargetContext();
        Configuration config = new Configuration(base.getResources().getConfiguration());
        config.setLocale(locale);
        Context context = new ContextThemeWrapper(base.createConfigurationContext(config), theme);
        DatePicker picker = new DatePicker(context, null, 0, style);

        picker.setMinDate(startOfDay(1700, 1, 1));
        picker.setMaxDate(startOfDay(2200, 12, 31));
        assertEquals(startOfDay(1792, 9, 22), picker.getMinDate());
        assertEquals(startOfDay(2101, 9, 23) - 1, picker.getMaxDate());
        picker.init(1700, 0, 1, null);
        assertEquals(LocalDate.of(1792, 9, 22), selected(picker));
        picker.updateDate(2200, 0, 1);
        assertEquals(LocalDate.of(2101, 9, 22), selected(picker));

        picker.setMaxDate(startOfDay(1720, 12, 31));
        assertEquals(startOfDay(1700, 1, 1), picker.getMinDate());
        picker.updateDate(1712, 6, 6);
        assertEquals(LocalDate.of(1712, 7, 6), selected(picker));
        if (style == android.R.style.Widget_Material_DatePicker) {
            TextView date = picker.findViewById(com.android.internal.R.id.date_picker_header_date);
            assertTrue(date.getText().toString().toLowerCase(locale).contains("juil"));
        }

        picker.setMaxDate(startOfDay(2300, 12, 31));
        assertEquals(LocalDate.of(1792, 9, 22), selected(picker));
        picker.setMinDate(startOfDay(2200, 1, 1));
        picker.updateDate(1800, 0, 1);
        assertEquals(LocalDate.of(2200, 1, 1), selected(picker));
        picker.updateDate(2240, 6, 6);
        assertEquals(LocalDate.of(2240, 7, 6), selected(picker));
        picker.setMinDate(startOfDay(1700, 1, 1));
        assertEquals(LocalDate.of(2101, 9, 22), selected(picker));
    }

    private static long startOfDay(int year, int month, int day) {
        return LocalDate.of(year, month, day).atStartOfDay(ZoneId.systemDefault())
                .toInstant().toEpochMilli();
    }

    private static LocalDate selected(DatePicker picker) {
        return LocalDate.of(picker.getYear(), picker.getMonth() + 1, picker.getDayOfMonth());
    }
}
