
package AppointmentAndAvailability;

import data.ClinicDataStore;
import java.util.List;

public class AppointmentController {

    private final ClinicDataStore dataStore;
    private long nextAppointmentId = 1;

    public AppointmentController(ClinicDataStore dataStore) {
        this.dataStore = dataStore;
    }

    public Appointment bookAppointment(
            Long patientId,
            BookingInfo bookingInfo) {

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
            if (dataStore.isSlotBooked(slot.getSlotId())) {
                throw new IllegalStateException(
                        "This appointment slot is already booked.");
            }

            // 6. Prevent overlapping appointments
            if (dataStore.hasOverlappingAppointment(slot)) {
                throw new IllegalStateException(
                        "The professional already has an overlapping appointment.");
            }

            // 7. Create appointment
            Appointment appointment = new Appointment(
                    nextAppointmentId++,
                    patient,
                    slot.getProfessional(),
                    slot
            );

            // 8. Confirm appointment
            appointment.confirm();

            // 9. Store appointment
            dataStore.saveAppointment(appointment);

            return appointment;
        }
    }



    // Cancel an appointment
    public void cancelAppointment(Long appointmentId) {

        synchronized (dataStore) {

            Appointment appointment =
                    dataStore.findAppointment(appointmentId);

            if (appointment == null) {
                throw new IllegalArgumentException(
                        "Appointment not found.");
            }

            appointment.cancel();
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

        appointment.setReferral(referral);
    }
}
}
