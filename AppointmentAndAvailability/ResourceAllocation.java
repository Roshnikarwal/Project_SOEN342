package AppointmentAndAvailability;

import java.time.LocalDateTime;

/** A resource assigned to an appointment for a time interval. */
public class ResourceAllocation {
    private final Resource resource;
    private final LocalDateTime startTime;
    private final LocalDateTime endTime;

    public ResourceAllocation(Resource resource, LocalDateTime startTime,
                              LocalDateTime endTime) {
        if (resource == null || startTime == null || endTime == null) {
            throw new IllegalArgumentException("Resource and allocation times are required.");
        }
        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("Allocation end time must be after start time.");
        }
        this.resource = resource;
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public Resource getResource() { return resource; }
    public LocalDateTime getStartTime() { return startTime; }
    public LocalDateTime getEndTime() { return endTime; }

    /** Periods that only touch (9:00-9:30 and 9:30-10:00) do not overlap. */
    public boolean overlaps(LocalDateTime start, LocalDateTime end) {
        return startTime.isBefore(end) && endTime.isAfter(start);
    }
}
