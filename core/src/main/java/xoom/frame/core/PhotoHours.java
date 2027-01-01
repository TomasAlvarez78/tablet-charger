package xoom.frame.core;

import java.util.Calendar;

/** The hours of the day when photos are shown, in the time zone of each time it receives. */
public class PhotoHours {
    private static final int MINUTES_PER_DAY = 24 * 60;

    private final int startMinute;
    private final int endMinute;

    /** Takes minutes of the day, such as 480 for 8:00. The start is photo time and the end isn't. */
    public PhotoHours(int startMinute, int endMinute) {
        this.startMinute = startMinute;
        this.endMinute = endMinute;
    }

    /** Tells whether these minutes of the day can be chosen: both in the same day, and the end after the start. */
    public static boolean areValid(int startMinute, int endMinute) {
        return startMinute >= 0 && startMinute < endMinute && endMinute < MINUTES_PER_DAY;
    }

    /** What to say when the hours chosen aren't valid and these ones still apply. */
    public String stillApplyText() {
        return "La hora de fin tiene que ser posterior a la de inicio. Sigue valiendo de "
                + text(startMinute) + " a " + text(endMinute) + ".";
    }

    public boolean isPhotoTime(Calendar now) {
        int minute = now.get(Calendar.HOUR_OF_DAY) * 60 + now.get(Calendar.MINUTE);
        return minute >= startMinute && minute < endMinute;
    }

    /** Gives the first start after now. Exactly at the start it is tomorrow's, so that an alarm never repeats itself. */
    public Calendar nextStart(Calendar now) {
        Calendar today = startInDays(now, 0);
        return today.after(now) ? today : startInDays(now, 1);
    }

    /** Gives "9:05" for 545. */
    private static String text(int minuteOfDay) {
        int minute = minuteOfDay % 60;
        return minuteOfDay / 60 + (minute < 10 ? ":0" : ":") + minute;
    }

    /** Sets the date and the time instead of adding 24 hours, as a day may have 23 or 25. */
    private Calendar startInDays(Calendar now, int days) {
        Calendar start = (Calendar) now.clone();
        // Past the end of the month, Calendar moves on to the next one.
        start.set(Calendar.DAY_OF_MONTH, start.get(Calendar.DAY_OF_MONTH) + days);
        start.set(Calendar.HOUR_OF_DAY, startMinute / 60);
        start.set(Calendar.MINUTE, startMinute % 60);
        start.set(Calendar.SECOND, 0);
        start.set(Calendar.MILLISECOND, 0);
        return start;
    }
}
