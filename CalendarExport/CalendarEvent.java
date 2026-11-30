package CalendarExport;

import java.time.LocalDateTime;

public class CalendarEvent {

    private final String uid;
    private final String summary;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    public CalendarEvent(
            String uid,
            String summary,
            LocalDateTime startTime,
            LocalDateTime endTime) {

        this.uid = uid;
        this.summary = summary;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public String getUid() {
        return uid;
    }

    public String getSummary() {
        return summary;
    }

    public LocalDateTime getStartTime() {
        return startTime;
    }

    public LocalDateTime getEndTime() {
        return endTime;
    }
}