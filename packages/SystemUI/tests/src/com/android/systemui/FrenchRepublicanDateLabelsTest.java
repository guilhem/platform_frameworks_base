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

package com.android.systemui;

import static org.junit.Assert.assertEquals;

import android.icu.text.DateFormat;
import android.icu.text.SimpleDateFormat;
import android.icu.util.TimeZone;

import androidx.test.filters.SmallTest;

import org.junit.Test;

import java.time.Instant;
import java.util.Date;
import java.util.Locale;

@SmallTest
public class FrenchRepublicanDateLabelsTest {
    private static final Date DAY = Date.from(Instant.parse("2026-12-02T12:00:00Z"));
    private static final Locale REPUBLICAN = Locale.forLanguageTag("fr-FR-u-ca-frrev");

    @Test
    public void formatsDecadeDayInPlaceOfCivilWeekday() {
        assertEquals("primidi 11 frimaire", FrenchRepublicanDateLabels.format(
                inUtc("EEEE d MMMM", REPUBLICAN), DAY));
        assertEquals("décadi", FrenchRepublicanDateLabels.format(
                inUtc("EEEE", REPUBLICAN), Date.from(Instant.parse("2026-12-01T12:00:00Z"))));
    }

    @Test
    public void formatsSixthComplementaryDayByName() {
        assertEquals("Révolution", FrenchRepublicanDateLabels.format(
                inUtc("EEEE", REPUBLICAN), Date.from(Instant.parse("1795-09-22T12:00:00Z"))));
    }

    @Test
    public void keepsDatesWithoutWeekdayAndOtherCalendars() {
        assertEquals("11 frimaire", FrenchRepublicanDateLabels.format(
                inUtc("d MMMM", REPUBLICAN), DAY));
        DateFormat gregorian = inUtc("EEEE d MMMM", Locale.FRANCE);
        assertEquals(gregorian.format(DAY), FrenchRepublicanDateLabels.format(gregorian, DAY));
    }

    private static DateFormat inUtc(String pattern, Locale locale) {
        DateFormat result = new SimpleDateFormat(pattern, locale);
        result.setTimeZone(TimeZone.getTimeZone("UTC"));
        return result;
    }
}
