package AppointmentAndAvailability;

import java.time.LocalDateTime;

/** Clinical information recorded for a patient consultation. */
public class ClinicalEntry {
    private final String observations;
    private final String diagnosis;
    private final String treatment;
    private final boolean followUpRequired;
    private final LocalDateTime timestamp;

    public ClinicalEntry(String observations, String diagnosis,
                         String treatment, boolean followUpRequired) {
        if (observations == null || observations.isBlank()
                || diagnosis == null || diagnosis.isBlank()) {
            throw new IllegalArgumentException("Observations and diagnosis are required.");
        }
        this.observations = observations.trim();
        this.diagnosis = diagnosis.trim();
        this.treatment = treatment == null ? "" : treatment.trim();
        this.followUpRequired = followUpRequired;
        this.timestamp = LocalDateTime.now();
    }

    /** Used when an entry is loaded from the database (keeps its saved time). */
    public ClinicalEntry(String observations, String diagnosis,
                         String treatment, boolean followUpRequired,
                         LocalDateTime timestamp) {
        if (timestamp == null) throw new IllegalArgumentException("Timestamp is required.");
        this.observations = observations;
        this.diagnosis = diagnosis;
        this.treatment = treatment == null ? "" : treatment;
        this.followUpRequired = followUpRequired;
        this.timestamp = timestamp;
    }

    public String getObservations() { return observations; }
    public String getDiagnosis() { return diagnosis; }
    public String getTreatment() { return treatment; }
    public boolean isFollowUpRequired() { return followUpRequired; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
