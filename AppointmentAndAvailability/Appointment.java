package AppointmentAndAvailability;

public class Appointment {

    private Long appointmentId;
    private Patient patient;
    private HealthcareProfessional professional;
    private AvailabilitySlot slot;
    private String status;
    private String additionalNotes;
    private Referral referral;

    public Appointment(
            Long appointmentId,
            Patient patient,
            HealthcareProfessional professional,
            AvailabilitySlot slot) {

        this.appointmentId = appointmentId;
        this.patient = patient;
        this.professional = professional;
        this.slot = slot;
        this.status = "PENDING";
        this.additionalNotes = "";
    }

    public Long getAppointmentId() {
        return appointmentId;
    }

    public Patient getPatient() {
        return patient;
    }

    public HealthcareProfessional getProfessional() {
        return professional;
    }

    public AvailabilitySlot getSlot() {
        return slot;
    }

    public String getStatus() {
        return status;
    }

    public String getAdditionalNotes() {
        return additionalNotes;
    }

    public void confirm() {
        if (!status.equals("PENDING")) {
            throw new IllegalStateException(
                    "Only pending appointments can be confirmed.");
        }

        this.status = "CONFIRMED";
    }

    public void cancel() {
        if (!status.equals("CONFIRMED")) {
            throw new IllegalStateException(
                    "Only confirmed appointments can be cancelled.");
        }

        this.status = "CANCELLED";
    }

    public void finalizeAppointment(String notes) {
        if (!status.equals("CONFIRMED")) {
            throw new IllegalStateException(
                    "Only confirmed appointments can be finalized.");
        }

        this.additionalNotes = notes == null ? "" : notes;
        this.status = "COMPLETED";
    }

    public Referral getReferral() {
    return referral;
}

public void setReferral(Referral referral) {
    this.referral = referral;
}
}