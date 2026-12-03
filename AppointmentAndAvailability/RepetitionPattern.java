package AppointmentAndAvailability;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.util.Collections;
import java.util.EnumSet;
import java.util.Set;

/** Recurrence rule used to generate availability over a date range. */
public class RepetitionPattern {
    public enum Type { DAILY, WEEKLY, MONTHLY }

    private final Type type;
    private final Set<DayOfWeek> daysOfWeek;
    private final Integer dayOfMonth;

    public RepetitionPattern(Type type, Set<DayOfWeek> daysOfWeek, Integer dayOfMonth) {
        if (type == null) throw new IllegalArgumentException("Repetition type is required.");
        this.type = type;
        EnumSet<DayOfWeek> days = daysOfWeek == null || daysOfWeek.isEmpty()
                ? EnumSet.noneOf(DayOfWeek.class) : EnumSet.copyOf(daysOfWeek);
        if (type == Type.WEEKLY && days.isEmpty()) {
            throw new IllegalArgumentException("Choose at least one weekday for a weekly pattern.");
        }
        if (type != Type.WEEKLY && !days.isEmpty()) {
            throw new IllegalArgumentException("Weekdays are only valid for a weekly pattern.");
        }
        if (type == Type.MONTHLY && (dayOfMonth == null || dayOfMonth < 1 || dayOfMonth > 31)) {
            throw new IllegalArgumentException("Monthly day must be between 1 and 31.");
        }
        if (type != Type.MONTHLY && dayOfMonth != null) {
            throw new IllegalArgumentException("Day of month is only valid for a monthly pattern.");
        }
        this.daysOfWeek = Collections.unmodifiableSet(days);
        this.dayOfMonth = dayOfMonth;
    }

    public static RepetitionPattern daily() {
        return new RepetitionPattern(Type.DAILY, Set.of(), null);
    }

    public static RepetitionPattern weekly(Set<DayOfWeek> days) {
        return new RepetitionPattern(Type.WEEKLY, days, null);
    }

    public static RepetitionPattern monthly(int day) {
        return new RepetitionPattern(Type.MONTHLY, Set.of(), day);
    }

    public Type getType() { return type; }
    public Set<DayOfWeek> getDaysOfWeek() { return daysOfWeek; }
    public Integer getDayOfMonth() { return dayOfMonth; }

    public boolean occursOn(LocalDate date) {
        switch (type) {
            case DAILY: return true;
            case WEEKLY: return daysOfWeek.contains(date.getDayOfWeek());
            case MONTHLY: return date.getDayOfMonth() == dayOfMonth;
            default: throw new IllegalStateException("Unsupported repetition type.");
        }
    }
}
