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

import static org.junit.Assert.assertEquals;

import org.junit.Test;

import java.time.Instant;
import java.util.Calendar;
import java.util.Locale;
import java.util.TimeZone;

public class DecimalClockTest {
    @Test
    public void formatsMinuteAndSecondBoundaries() {
        Calendar time = at("UTC", "2026-01-15T00:01:26.399Z");
        assertEquals("0:00", DecimalClock.format(time, Locale.ROOT, false, false));
        assertEquals("0:00:99", DecimalClock.format(time, Locale.ROOT, true, false));
        assertEquals(1, DecimalClock.delayToNextTick(time, false));
        assertEquals(1, DecimalClock.delayToNextTick(time, true));

        time.setTimeInMillis(time.getTimeInMillis() + 1);
        assertEquals("0:01", DecimalClock.format(time, Locale.ROOT, false, false));
        assertEquals("0:01:00", DecimalClock.format(time, Locale.ROOT, true, false));
        assertEquals(86_400, DecimalClock.delayToNextTick(time, false));
        assertEquals(864, DecimalClock.delayToNextTick(time, true));
    }

    @Test
    public void appliesTimeZoneOffsetAndWrapsAtMidnight() {
        Calendar time = at("Asia/Kathmandu", "2026-01-15T18:14:59.999Z");
        assertEquals("9:99:99", DecimalClock.format(time, Locale.ROOT, true, false));
        time.setTimeInMillis(time.getTimeInMillis() + 1);
        assertEquals("0:00:00", DecimalClock.format(time, Locale.ROOT, true, false));
    }

    @Test
    public void followsCivilWallTimeAcrossDaylightSavingTransitions() {
        Calendar time = at("Europe/Paris", "2026-03-29T00:59:59.999Z");
        assertEquals("0:83:33", DecimalClock.format(time, Locale.ROOT, true, false));
        time.setTimeInMillis(time.getTimeInMillis() + 1);
        assertEquals("1:25:00", DecimalClock.format(time, Locale.ROOT, true, false));

        time = at("Europe/Paris", "2026-10-25T00:59:59.999Z");
        assertEquals("1:24:99", DecimalClock.format(time, Locale.ROOT, true, false));
        time.setTimeInMillis(time.getTimeInMillis() + 1);
        assertEquals("0:83:33", DecimalClock.format(time, Locale.ROOT, true, false));
    }

    @Test
    public void formatsStackedLockScreenClock() {
        Calendar time = at("UTC", "2026-01-15T12:00:00.000Z");
        assertEquals("5\n00", DecimalClock.format(time, Locale.ROOT, false, true));
    }

    private static Calendar at(String zone, String instant) {
        Calendar time = Calendar.getInstance(TimeZone.getTimeZone(zone));
        time.setTimeInMillis(Instant.parse(instant).toEpochMilli());
        return time;
    }
}
