
package test;

import AppointmentAndAvailability.*;
import data.ClinicDataStore;
import java.time.LocalDateTime;

public class AppointmentManagementTest {

    public static void main(String[] args) {

        ClinicDataStore store = new ClinicDataStore();

        Patient patient = new Patient(
                101L,
                "Emilie",
                "Lavoie",
                null,
                "514-555-0101",
                "LAVE99010101"
        );

        store.addPatient(patient);

        HealthcareProfessional doctor =
                new HealthcareProfessional(
                        1L,
                        "Amelie",
                        "Tremblay",
                        "Dr.",
                        "Family Medicine"
                );

        AvailabilitySlot slot = new AvailabilitySlot(
                1L,
                doctor,
                LocalDateTime.of(2026, 12, 1, 9, 0),
                LocalDateTime.of(2026, 12, 1, 9, 30)
        );

        store.addAvailabilitySlot(slot);

        AppointmentController controller =
                new AppointmentController(store);

        BookingInfo info = new BookingInfo(1L, doctor);

        Appointment appointment =
                controller.bookAppointment(101L, info);

        // TEST 1: Retrieve booked appointments
        try {
            if (controller.getAppointments().size() == 1
                    && controller.getAppointments().get(0)
                    .getAppointmentId()
                    .equals(appointment.getAppointmentId())) {

                System.out.println(
                        "TEST 1 PASSED: Appointment retrieved.");

            } else {
                System.out.println("TEST 1 FAILED.");
            }

        } catch (Exception e) {
            System.out.println("TEST 1 FAILED: " + e.getMessage());
        }

        // TEST 2: Cancel an appointment
        try {
            controller.cancelAppointment(
                    appointment.getAppointmentId());

            if ("CANCELLED".equals(appointment.getStatus())) {
                System.out.println(
                        "TEST 2 PASSED: Appointment cancelled.");
            } else {
                System.out.println("TEST 2 FAILED.");
            }

        } catch (Exception e) {
            System.out.println("TEST 2 FAILED: " + e.getMessage());
        }

        // TEST 3: Cancelled slot becomes available
        if (!store.isSlotBooked(1L)) {
            System.out.println(
                    "TEST 3 PASSED: Slot available again.");
        } else {
            System.out.println("TEST 3 FAILED.");
        }

        // TEST 4: Cancel an already cancelled appointment
        try {
            controller.cancelAppointment(
                    appointment.getAppointmentId());

            System.out.println("TEST 4 FAILED.");

        } catch (IllegalStateException e) {
            System.out.println(
                    "TEST 4 PASSED: Repeated cancellation rejected.");
        }

        // TEST 5: Finalize a cancelled appointment
        try {
            controller.finalizeAppointment(
                    appointment.getAppointmentId(), "Test notes");

            System.out.println("TEST 5 FAILED.");

        } catch (IllegalStateException e) {
            System.out.println(
                    "TEST 5 PASSED: Invalid finalization rejected.");
        }

        // TEST 6: Rebook a cancelled slot
        Appointment newAppointment;

        try {
            newAppointment =
                    controller.bookAppointment(101L, info);

            if ("CONFIRMED".equals(newAppointment.getStatus())) {
                System.out.println(
                        "TEST 6 PASSED: Slot successfully rebooked.");
            } else {
                System.out.println("TEST 6 FAILED.");
            }

        } catch (Exception e) {
            System.out.println("TEST 6 FAILED: " + e.getMessage());
            return;
        }

        // TEST 7: Finalize a confirmed appointment
        String notes = "Patient consultation completed.";

        try {
            controller.finalizeAppointment(
                    newAppointment.getAppointmentId(), notes);

            if ("COMPLETED".equals(newAppointment.getStatus())) {
                System.out.println(
                        "TEST 7 PASSED: Appointment finalized.");
            } else {
                System.out.println("TEST 7 FAILED.");
            }

        } catch (Exception e) {
            System.out.println("TEST 7 FAILED: " + e.getMessage());
        }

        // TEST 8: Verify additional notes
        if (notes.equals(newAppointment.getAdditionalNotes())) {
            System.out.println(
                    "TEST 8 PASSED: Additional notes saved.");
        } else {
            System.out.println("TEST 8 FAILED.");
        }

        // TEST 9: Cancel a completed appointment
        try {
            controller.cancelAppointment(
                    newAppointment.getAppointmentId());

            System.out.println("TEST 9 FAILED.");

        } catch (IllegalStateException e) {
            System.out.println(
                    "TEST 9 PASSED: Invalid cancellation rejected.");
        }

        // TEST 10: Cancel a nonexistent appointment
        try {
            controller.cancelAppointment(999L);

            System.out.println("TEST 10 FAILED.");

        } catch (IllegalArgumentException e) {
            System.out.println(
                    "TEST 10 PASSED: Invalid appointment rejected.");
        }
    }
}
