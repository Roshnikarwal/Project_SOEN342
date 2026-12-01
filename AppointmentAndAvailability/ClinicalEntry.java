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

    public String getObservations() { return observations; }
    public String getDiagnosis() { return diagnosis; }
    public String getTreatment() { return treatment; }
    public boolean isFollowUpRequired() { return followUpRequired; }
    public LocalDateTime getTimestamp() { return timestamp; }
}
