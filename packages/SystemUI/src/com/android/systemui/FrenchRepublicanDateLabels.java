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

import android.icu.text.DateFormat;
import android.icu.util.Calendar;

import java.text.AttributedCharacterIterator;
import java.util.Date;

/** Substitutes the historical day name in SystemUI's Republican date labels. */
public final class FrenchRepublicanDateLabels {
    private static final String[] DECADE_DAYS = {
        "primidi", "duodi", "tridi", "quartidi", "quintidi",
        "sextidi", "septidi", "octidi", "nonidi", "décadi"
    };

    private static final String[] COMPLEMENTARY_DAYS = {
        "Vertu", "Génie", "Travail", "Opinion", "Récompenses", "Révolution"
    };

    private FrenchRepublicanDateLabels() {}

    public static String format(DateFormat format, Date date) {
        Calendar calendar = format.getCalendar();
        if (calendar == null || !"frrev".equals(calendar.getType()) || date == null) {
            return format.format(date);
        }

        calendar.setTime(date);
        int dayIndex = calendar.get(Calendar.DAY_OF_MONTH) - 1;
        String name = calendar.get(Calendar.MONTH) == 12
                ? COMPLEMENTARY_DAYS[dayIndex] : DECADE_DAYS[dayIndex % DECADE_DAYS.length];
        AttributedCharacterIterator fields = format.formatToCharacterIterator(date);
        StringBuilder text = new StringBuilder();
        for (char current = fields.first(); current != AttributedCharacterIterator.DONE;) {
            if (fields.getAttribute(DateFormat.Field.DAY_OF_WEEK) != null) {
                if (Character.isUpperCase(current)) {
                    text.append(Character.toUpperCase(name.charAt(0))).append(name.substring(1));
                } else {
                    text.append(name);
                }
                current = fields.setIndex(fields.getRunLimit(DateFormat.Field.DAY_OF_WEEK));
            } else {
                text.append(current);
                current = fields.next();
            }
        }
        return text.toString();
    }
}
