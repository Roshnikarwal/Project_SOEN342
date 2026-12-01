package AppointmentAndAvailability;

import java.time.LocalDate;
import java.util.Locale;
import java.util.Set;

/** A referral from a healthcare professional for a patient's care. */
public class Referral {
    private final Long referralId;
    private final Patient patient;
    private final HealthcareProfessional referringProfessional;
    private final String requestedSpecialty;
    private final HealthcareProfessional requestedProfessional;
    private final String clinicalReason;
    private final int priority;
    private final LocalDate issueDate;
    private String status;

    /** Compatibility constructor used when importing/referring to a calendar filter. */
    public Referral(Long referralId, HealthcareProfessional referringProfessional,
                    String requestedSpecialty,
                    HealthcareProfessional requestedProfessional) {
        this(referralId, null, referringProfessional, requestedSpecialty,
                requestedProfessional, "", 1, LocalDate.now(), "ACTIVE");
    }

    public Referral(Long referralId, Patient patient,
                    HealthcareProfessional referringProfessional,
                    String requestedSpecialty,
                    HealthcareProfessional requestedProfessional,
                    String clinicalReason, int priority,
                    LocalDate issueDate, String status) {
        if (referralId == null) {
            throw new IllegalArgumentException("Referral ID is required.");
        }
        if (referringProfessional == null) {
            throw new IllegalArgumentException("Referring professional is required.");
        }
        if ((requestedSpecialty == null || requestedSpecialty.isBlank())
                && requestedProfessional == null) {
            throw new IllegalArgumentException(
                    "A requested specialty or professional is required.");
        }
        if (priority < 1) {
            throw new IllegalArgumentException("Referral priority must be at least 1.");
        }
        if (issueDate == null) {
            throw new IllegalArgumentException("Referral issue date is required.");
        }
        this.referralId = referralId;
        this.patient = patient;
        this.referringProfessional = referringProfessional;
        this.requestedSpecialty = requestedSpecialty == null
                ? "" : requestedSpecialty.trim();
        this.requestedProfessional = requestedProfessional;
        this.clinicalReason = clinicalReason == null ? "" : clinicalReason.trim();
        this.priority = priority;
        this.issueDate = issueDate;
        setStatus(status == null ? "ACTIVE" : status);
    }

    public Long getReferralId() { return referralId; }
    public Patient getPatient() { return patient; }
    public HealthcareProfessional getReferringProfessional() { return referringProfessional; }
    public String getRequestedSpecialty() { return requestedSpecialty; }
    public HealthcareProfessional getRequestedProfessional() { return requestedProfessional; }
    public String getClinicalReason() { return clinicalReason; }
    public int getPriority() { return priority; }
    public LocalDate getIssueDate() { return issueDate; }
    public String getStatus() { return status; }

    public void setStatus(String status) {
        if (status == null || !Set.of("ACTIVE", "USED", "CANCELLED", "EXPIRED")
                .contains(status.trim().toUpperCase(Locale.ROOT))) {
            throw new IllegalArgumentException("Referral status is invalid.");
        }
        this.status = status.trim().toUpperCase(Locale.ROOT);
    }

    public String getReferralType() {
        if (!requestedSpecialty.isBlank()) return requestedSpecialty;
        return requestedProfessional.getSpecialty() == null
                || requestedProfessional.getSpecialty().isBlank()
                ? requestedProfessional.getFullName()
                : requestedProfessional.getSpecialty();
    }
}
