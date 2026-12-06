
package AppointmentAndAvailability;

import data.ClinicDataStore;
import java.util.List;
import java.time.LocalDate;

public class AppointmentController {

    private final ClinicDataStore dataStore;
    private final ResourceAllocationController resourceAllocator;
    private final WaitingListController waitingListController;
    private long nextAppointmentId = 1;

    public AppointmentController(ClinicDataStore dataStore) {
        this(dataStore, new WaitingListController(dataStore));
    }

    public AppointmentController(ClinicDataStore dataStore,
            WaitingListController waitingListController) {
        this.dataStore = dataStore;
        this.resourceAllocator = new ResourceAllocationController();
        this.waitingListController = waitingListController;
        // continue the numbering after the appointments loaded from the database
        this.nextAppointmentId = dataStore.maxAppointmentId() + 1;
    }

    public Appointment bookAppointment(
            Long patientId,
            BookingInfo bookingInfo) {
        return bookAppointment(patientId, bookingInfo, null, null);
    }

    public Appointment bookAppointment(Long patientId, BookingInfo bookingInfo,
            ServiceType serviceType, Referral referral) {
        return bookAppointmentInternal(patientId, bookingInfo, serviceType, referral, null);
    }

    /** Books the slot reserved for a waiting-list offer and closes that request. */
    public Appointment acceptWaitingListOffer(Long entryId) {
        WaitingListEntry entry = dataStore.findWaitingListEntry(entryId);
        if (entry == null || entry.getStatus() != WaitingListStatus.OFFERED
                || entry.getOfferedSlot() == null) {
            throw new IllegalStateException("This waiting-list entry has no offered slot.");
        }
        AvailabilitySlot slot = entry.getOfferedSlot();
        Appointment appointment = bookAppointmentInternal(
                entry.getPatient().getPatientId(),
                new BookingInfo(slot.getSlotId(), slot.getProfessional()),
                null, null, entryId);
        entry.markBooked();
        dataStore.persistAll();
        return appointment;
    }

    private Appointment bookAppointmentInternal(Long patientId, BookingInfo bookingInfo,
            ServiceType serviceType, Referral referral, Long acceptedWaitingEntryId) {

        if (patientId == null || bookingInfo == null
                || bookingInfo.getSlotId() == null
                || bookingInfo.getProfessional() == null) {

            throw new IllegalArgumentException(
                    "Booking information is incomplete.");
        }

        synchronized (dataStore) {

            // 1. Find the patient
            Patient patient = dataStore.findPatient(patientId);

            if (patient == null) {
                throw new IllegalArgumentException(
                        "Patient not found.");
            }

            if (serviceType != null && serviceType.isRequiresReferral() && referral == null) {
                throw new IllegalArgumentException("This service requires a valid referral.");
            }
            if (referral != null) {
                validateReferralForBooking(referral, patient, professionalFrom(bookingInfo));
            }

            // 2. Find the selected availability slot
            AvailabilitySlot slot = dataStore.findAvailabilitySlot(
                    bookingInfo.getSlotId());

            if (slot == null) {
                throw new IllegalArgumentException(
                        "Availability slot not found.");
            }

            // 3. Ensure the professional matches the slot
            HealthcareProfessional professional =
                    bookingInfo.getProfessional();

            if (slot.getProfessional() == null
                    || !slot.getProfessional().getProfessionalId()
                            .equals(professional.getProfessionalId())) {

                throw new IllegalArgumentException(
                        "The selected professional does not match the slot.");
            }

            // 4. Validate appointment start and end times
            if (!slot.getEndTime().isAfter(slot.getStartTime())) {
                throw new IllegalArgumentException(
                        "Appointment end time must be after start time.");
            }


            // 5. Prevent booking the same slot twice
            if (dataStore.isSlotBooked(slot.getSlotId())
                    && !dataStore.isSlotOfferedTo(
                            slot.getSlotId(), acceptedWaitingEntryId)) {
                throw new IllegalStateException(
                        "This appointment slot is already booked.");
            }

            // 6. Prevent overlapping appointments
            if (dataStore.hasOverlappingAppointment(slot)) {
                throw new IllegalStateException(
                        "The professional already has an overlapping appointment.");
            }

            // 6b. The resources required by the service must be free
            //     (resource double-booking prevention)
            if (serviceType != null) {
                List<Resource> unavailable = dataStore.findUnavailableResources(
                        serviceType.getResourceRequirements(),
                        slot.getStartTime(), slot.getEndTime());
                if (!unavailable.isEmpty()) {
                    StringBuilder names = new StringBuilder();
                    for (Resource resource : unavailable) {
                        if (names.length() > 0) names.append(", ");
                        names.append(resource.getName());
                    }
                    throw new IllegalStateException(
                            "Required resource not available: " + names + ".");
                }
            }

            // 7. Create appointment
            Appointment appointment = new Appointment(
                    nextAppointmentId++,
                    patient,
                    slot.getProfessional(),
                    slot,
                    serviceType
            );

            if (referral != null) appointment.setReferral(referral);
            if (serviceType != null) {
                resourceAllocator.allocateResources(appointment, serviceType);
            }

            // A successfully booked appointment starts in CONFIRMED state.
            dataStore.saveAppointment(appointment);
            slot.markBooked();

            return appointment;
        }
    }

    private HealthcareProfessional professionalFrom(BookingInfo bookingInfo) {
        return bookingInfo.getProfessional();
    }

    private void validateReferralForBooking(Referral referral, Patient patient,
            HealthcareProfessional professional) {
        if (!"ACTIVE".equals(referral.getStatus())) {
            throw new IllegalArgumentException("Referral is not active.");
        }
        if (referral.getPatient() == null
                || !referral.getPatient().getPatientId().equals(patient.getPatientId())) {
            throw new IllegalArgumentException("Referral does not belong to this patient.");
        }
        if (referral.getRequestedProfessional() != null
                && !referral.getRequestedProfessional().getProfessionalId()
                        .equals(professional.getProfessionalId())) {
            throw new IllegalArgumentException("Referral does not cover this professional.");
        }
        String requestedSpecialty = referral.getRequestedSpecialty();
        if (requestedSpecialty != null && !requestedSpecialty.isBlank()
                && (professional.getSpecialty() == null
                    || !requestedSpecialty.equalsIgnoreCase(professional.getSpecialty()))) {
            throw new IllegalArgumentException("Referral does not cover this specialty.");
        }
    }



    // Cancel an appointment
    public WaitingListEntry cancelAppointment(Long appointmentId) {

        synchronized (dataStore) {

            Appointment appointment =
                    dataStore.findAppointment(appointmentId);

            if (appointment == null) {
                throw new IllegalArgumentException(
                        "Appointment not found.");
            }

            appointment.cancel();
            appointment.getSlot().markAvailable();
            return waitingListController.offerFreedSlot(appointment.getSlot());
        }
    }

    // Finalize an appointment
    public void finalizeAppointment(
            Long appointmentId,
            String additionalNotes) {

        synchronized (dataStore) {

            Appointment appointment =
                    dataStore.findAppointment(appointmentId);

            if (appointment == null) {
                throw new IllegalArgumentException(
                        "Appointment not found.");
            }

            appointment.finalizeAppointment(additionalNotes);
        }
    }

    // Retrieve all appointments
    public List<Appointment> getAppointments() {

        synchronized (dataStore) {
            return dataStore.getAppointments();
        }
    }

    public void assignReferral(
        Long appointmentId,
        Referral referral) {

    if (referral == null) {
        throw new IllegalArgumentException(
                "Referral is required.");
    }

    synchronized (dataStore) {

        Appointment appointment =
                dataStore.findAppointment(appointmentId);

        if (appointment == null) {
            throw new IllegalArgumentException(
                    "Appointment not found.");
        }

        if (referral.getPatient() != null
                && !referral.getPatient().getPatientId()
                        .equals(appointment.getPatient().getPatientId())) {
            throw new IllegalArgumentException(
                    "Referral belongs to a different patient.");
        }

        Referral existing = dataStore.findReferral(referral.getReferralId());
        if (existing == null) {
            dataStore.addReferral(referral);
        } else if (existing != referral) {
            throw new IllegalArgumentException("A different referral already uses this ID.");
        }

        appointment.setReferral(referral);
    }
    }

    /** Issue and store a referral for a registered patient. */
    public Referral issueReferral(Long patientId,
            HealthcareProfessional referringProfessional,
            String requestedSpecialty,
            HealthcareProfessional requestedProfessional,
            String clinicalReason, int priority) {
        if (patientId == null) throw new IllegalArgumentException("Patient ID is required.");
        synchronized (dataStore) {
            Patient patient = dataStore.findPatient(patientId);
            if (patient == null) throw new IllegalArgumentException("Patient not found.");
            long nextId = dataStore.getReferrals().stream()
                    .mapToLong(referral -> referral.getReferralId()).max().orElse(0L) + 1L;
            Referral referral = new Referral(nextId, patient, referringProfessional,
                    requestedSpecialty, requestedProfessional, clinicalReason,
                    priority, LocalDate.now(), "ACTIVE");
            dataStore.addReferral(referral);
            return referral;
        }
    }

    public Referral getReferral(Long referralId) {
        return dataStore.findReferral(referralId);
    }

    public List<Referral> getReferrals() {
        return dataStore.getReferrals();
    }

    public void updateReferralStatus(Long referralId, String status) {
        synchronized (dataStore) {
            Referral referral = dataStore.findReferral(referralId);
            if (referral == null) throw new IllegalArgumentException("Referral not found.");
            referral.setStatus(status);
        }
    }
}
