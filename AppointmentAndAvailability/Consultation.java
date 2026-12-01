package AppointmentAndAvailability;

import java.time.LocalDateTime;

/** The time period during which an appointment's consultation takes place. */
public class Consultation {
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    public Consultation(LocalDateTime startTime, LocalDateTime endTime) {
        if (startTime == null || endTime == null || !endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Consultation end time must follow its start time.");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }
}
