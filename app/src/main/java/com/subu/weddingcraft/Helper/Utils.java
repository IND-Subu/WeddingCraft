package com.subu.weddingcraft.Helper;

import com.subu.weddingcraft.models.TimelineEvent;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Calendar;
import java.util.Date;
import java.util.Locale;

public class Utils {

    /**
     * Parse event date and time into timestamp
     */
    public static long parseEventDateTime(TimelineEvent event) throws ParseException {
        SimpleDateFormat dateFormat = new SimpleDateFormat("dd/MM/yyyy", Locale.getDefault());
        Date eventDate = dateFormat.parse(event.getDate());

        if (eventDate == null) {
            throw new ParseException("Invalid date", 0);
        }

        Calendar calendar = Calendar.getInstance();
        calendar.setTime(eventDate);

        // Add time if available
        if (event.getTime() != null && !event.getTime().isEmpty()) {
            SimpleDateFormat timeFormat = new SimpleDateFormat("HH:mm", Locale.getDefault());
            Date eventTime = timeFormat.parse(event.getTime());
            if (eventTime != null) {
                Calendar timeCalendar = Calendar.getInstance();
                timeCalendar.setTime(eventTime);
                calendar.set(Calendar.HOUR_OF_DAY, timeCalendar.get(Calendar.HOUR_OF_DAY));
                calendar.set(Calendar.MINUTE, timeCalendar.get(Calendar.MINUTE));
            }
        } else {
            // Default to 9:00 AM if no time specified
            calendar.set(Calendar.HOUR_OF_DAY, 9);
            calendar.set(Calendar.MINUTE, 0);
        }
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);
        return calendar.getTimeInMillis();
    }
}
