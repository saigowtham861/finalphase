package com.foodapp.restaurant.util;

import java.time.LocalTime;
import java.time.ZoneId;

public final class OpenHours {
    private static final ZoneId IST = ZoneId.of("Asia/Kolkata");
    private OpenHours() {}

    /** Handles overnight timings (e.g. 18:00 - 02:00). Equal open/close means open 24h. */
    public static boolean isOpenNow(LocalTime open, LocalTime close) {
        LocalTime now = LocalTime.now(IST);
        if (open.equals(close)) return true;
        if (open.isBefore(close)) return !now.isBefore(open) && now.isBefore(close);
        return !now.isBefore(open) || now.isBefore(close);
    }
}
