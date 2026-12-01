package AppointmentAndAvailability;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class Appointment {

    private Long appointmentId;
    private Patient patient;
    private HealthcareProfessional professional;
    private AvailabilitySlot slot;
    private AppointmentStatus status;
    private String additionalNotes;
    private Referral referral;
    private LocalDateTime arrivalTime;
    private Consultation consultation;
    private ServiceType serviceType;
    private final List<ResourceAllocation> resourceAllocations = new ArrayList<>();

    public Appointment(
            Long appointmentId,
            Patient patient,
            HealthcareProfessional professional,
            AvailabilitySlot slot) {

        this(appointmentId, patient, professional, slot, null);
    }

    public Appointment(Long appointmentId, Patient patient,
            HealthcareProfessional professional, AvailabilitySlot slot,
            ServiceType serviceType) {

        this.appointmentId = appointmentId;
        this.patient = patient;
        this.professional = professional;
        this.slot = slot;
        this.status = AppointmentStatus.CONFIRMED;
        this.additionalNotes = "";
        this.serviceType = serviceType;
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
        return status.name();
    }

    public AppointmentStatus getAppointmentStatus() { return status; }

    public String getAdditionalNotes() {
        return additionalNotes;
    }

    public LocalDateTime getArrivalTime() { return arrivalTime; }
    public Consultation getConsultation() { return consultation; }
    public ServiceType getServiceType() { return serviceType; }
    public List<ResourceAllocation> getResourceAllocations() {
        return Collections.unmodifiableList(new ArrayList<>(resourceAllocations));
    }

    public void addResourceAllocation(ResourceAllocation allocation) {
        if (allocation == null) throw new IllegalArgumentException("Allocation is required.");
        if (allocation.getStartTime().isBefore(slot.getStartTime())
                || allocation.getEndTime().isAfter(slot.getEndTime())) {
            throw new IllegalArgumentException("Resource allocation must fit within the appointment slot.");
        }
        resourceAllocations.add(allocation);
    }

    /** A cancelled appointment no longer holds its resources. */
    public boolean holdsResources() {
        return status != AppointmentStatus.CANCELLED;
    }

    /** Rebuilds an appointment that was saved in the database. */
    public static Appointment restore(Long appointmentId, Patient patient,
            HealthcareProfessional professional, AvailabilitySlot slot,
            AppointmentStatus status, String additionalNotes, Referral referral,
            LocalDateTime arrivalTime, Consultation consultation,
            ServiceType serviceType) {
        Appointment appointment = new Appointment(
                appointmentId, patient, professional, slot, serviceType);
        appointment.status = status;
        appointment.additionalNotes = additionalNotes == null ? "" : additionalNotes;
        appointment.referral = referral;
        appointment.arrivalTime = arrivalTime;
        appointment.consultation = consultation;
        return appointment;
    }

    public void cancel() {
        if (status != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException(
                    "Only confirmed appointments can be cancelled.");
        }

        this.status = AppointmentStatus.CANCELLED;
    }

    public void registerArrival() {
        if (status != AppointmentStatus.CONFIRMED) {
            throw new IllegalStateException("Only confirmed appointments can register arrival.");
        }
        arrivalTime = LocalDateTime.now();
        status = AppointmentStatus.ARRIVED;
    }

    public void setConsultation(Consultation consultation) {
        if (status != AppointmentStatus.ARRIVED) {
            throw new IllegalStateException("Patient must arrive before recording a consultation.");
        }
        if (this.consultation != null) {
            throw new IllegalStateException("A consultation is already recorded for this appointment.");
        }
        if (consultation == null) throw new IllegalArgumentException("Consultation is required.");
        this.consultation = consultation;
    }

    public void finalizeAppointment(String notes) {
        if (status != AppointmentStatus.CONFIRMED && status != AppointmentStatus.ARRIVED) {
            throw new IllegalStateException(
                    "Only confirmed or arrived appointments can be finalized.");
        }

        this.additionalNotes = notes == null ? "" : notes;
        this.status = AppointmentStatus.COMPLETED;
    }

    public Referral getReferral() { return referral; }

    public void setReferral(Referral referral) {
        if (referral == null) throw new IllegalArgumentException("Referral is required.");
        this.referral = referral;
    }
}
