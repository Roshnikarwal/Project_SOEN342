
package test;

import AppointmentAndAvailability.*;
import data.ClinicDataStore;

import java.time.LocalDateTime;

public class AppointmentValidationTest {

    public static void main(String[] args) {

        ClinicDataStore store = new ClinicDataStore();

        Patient patient = new Patient(
                101L, "Sarah", "Martin",
                null, "5145551234", ""
        );

        store.addPatient(patient);

        HealthcareProfessional doctor1 =
                new HealthcareProfessional(
                        1L, "Amelie", "Tremblay",
                        "Dr.", "Family Medicine"
                );

        HealthcareProfessional doctor2 =
                new HealthcareProfessional(
                        2L, "Thomas", "Roy",
                        "Dr.", "Family Medicine"
                );

        AppointmentController controller =
                new AppointmentController(store);

        // TEST 1: Valid availability slot
        AvailabilitySlot slot1 = new AvailabilitySlot(
                1L, doctor1,
                LocalDateTime.of(2026, 12, 5, 9, 0),
                LocalDateTime.of(2026, 12, 5, 9, 30)
        );

        store.addAvailabilitySlot(slot1);

        System.out.println("TEST 1 PASSED: Valid slot created.");

        // TEST 2: Start time equals end time
        try {
            new AvailabilitySlot(
                    2L, doctor1,
                    LocalDateTime.of(2026, 12, 5, 10, 0),
                    LocalDateTime.of(2026, 12, 5, 10, 0)
            );

            System.out.println("TEST 2 FAILED.");

        } catch (IllegalArgumentException e) {
            System.out.println(
                    "TEST 2 PASSED: Equal times rejected.");
        }

        // TEST 3: Start time after end time
        try {
            new AvailabilitySlot(
                    3L, doctor1,
                    LocalDateTime.of(2026, 12, 5, 11, 0),
                    LocalDateTime.of(2026, 12, 5, 10, 0)
            );

            System.out.println("TEST 3 FAILED.");

        } catch (IllegalArgumentException e) {
            System.out.println(
                    "TEST 3 PASSED: Invalid time range rejected.");
        }

        // TEST 4: Book an existing availability slot
        Appointment appointment1 =
                controller.bookAppointment(
                        101L, new BookingInfo(1L, doctor1));

        if ("CONFIRMED".equals(appointment1.getStatus())) {
            System.out.println(
                    "TEST 4 PASSED: Available slot booked.");
        } else {
            System.out.println("TEST 4 FAILED.");
        }

        // TEST 5: Book a nonexistent availability slot
        try {
            controller.bookAppointment(
                    101L, new BookingInfo(999L, doctor1));

            System.out.println("TEST 5 FAILED.");

        } catch (IllegalArgumentException e) {
            System.out.println(
                    "TEST 5 PASSED: Nonexistent slot rejected.");
        }

        // TEST 6: Book with the wrong professional
        try {
            controller.bookAppointment(
                    101L, new BookingInfo(1L, doctor2));

            System.out.println("TEST 6 FAILED.");

        } catch (IllegalArgumentException e) {
            System.out.println(
                    "TEST 6 PASSED: Wrong professional rejected.");
        }

        // TEST 7: Book the same slot twice
        try {
            controller.bookAppointment(
                    101L, new BookingInfo(1L, doctor1));

            System.out.println("TEST 7 FAILED.");

        } catch (IllegalStateException e) {
            System.out.println(
                    "TEST 7 PASSED: Duplicate booking rejected.");
        }

        // TEST 8: Overlapping slots for the same professional
        AvailabilitySlot overlappingSlot = new AvailabilitySlot(
                4L, doctor1,
                LocalDateTime.of(2026, 12, 5, 9, 15),
                LocalDateTime.of(2026, 12, 5, 9, 45)
        );

        store.addAvailabilitySlot(overlappingSlot);

        try {
            controller.bookAppointment(
                    101L, new BookingInfo(4L, doctor1));

            System.out.println("TEST 8 FAILED.");

        } catch (IllegalStateException e) {
            System.out.println(
                    "TEST 8 PASSED: Overlapping booking rejected.");
        }

        // TEST 9: Consecutive appointments
        AvailabilitySlot consecutiveSlot = new AvailabilitySlot(
                5L, doctor1,
                LocalDateTime.of(2026, 12, 5, 9, 30),
                LocalDateTime.of(2026, 12, 5, 10, 0)
        );

        store.addAvailabilitySlot(consecutiveSlot);

        Appointment appointment2 = controller.bookAppointment(
                101L, new BookingInfo(5L, doctor1));

        if ("CONFIRMED".equals(appointment2.getStatus())) {
            System.out.println(
                    "TEST 9 PASSED: Consecutive booking accepted.");
        } else {
            System.out.println("TEST 9 FAILED.");
        }

        // TEST 10: Same time, different professional
        AvailabilitySlot differentDoctorSlot = new AvailabilitySlot(
                6L, doctor2,
                LocalDateTime.of(2026, 12, 5, 9, 0),
                LocalDateTime.of(2026, 12, 5, 9, 30)
        );

        store.addAvailabilitySlot(differentDoctorSlot);

        Appointment appointment3 = controller.bookAppointment(
                101L, new BookingInfo(6L, doctor2));

        if ("CONFIRMED".equals(appointment3.getStatus())) {
            System.out.println(
                    "TEST 10 PASSED: Different professional accepted.");
        } else {
            System.out.println("TEST 10 FAILED.");
        }

        // TEST 11: Availability search hides conflicting slots
        AvailabilityController availability =
                new AvailabilityController(store);

        boolean conflictingSlotDisplayed =
                availability.searchAvailability(
                        "", "", null, null)
                        .stream()
                        .anyMatch(slot ->
                                slot.getSlotId().equals(4L));

        if (!conflictingSlotDisplayed) {
            System.out.println(
                    "TEST 11 PASSED: Conflicting slot hidden.");
        } else {
            System.out.println("TEST 11 FAILED.");
        }

        // TEST 12: Cancelled appointments do not block booking
        controller.cancelAppointment(
                appointment1.getAppointmentId());

        controller.cancelAppointment(
                appointment2.getAppointmentId());

        Appointment appointment4 = controller.bookAppointment(
                101L, new BookingInfo(4L, doctor1));

        if ("CONFIRMED".equals(appointment4.getStatus())) {
            System.out.println(
                    "TEST 12 PASSED: Cancelled conflicts ignored.");
        } else {
            System.out.println("TEST 12 FAILED.");
        }

        // TEST 13: Book a manually registered Saturday slot
        AvailabilitySlot manualSlot = new AvailabilitySlot(
                7L, doctor1,
                LocalDateTime.of(2026, 12, 5, 14, 0),
                LocalDateTime.of(2026, 12, 5, 14, 30)
        );

        store.addAvailabilitySlot(manualSlot);

        Appointment appointment5 = controller.bookAppointment(
                101L, new BookingInfo(7L, doctor1));

        if ("CONFIRMED".equals(appointment5.getStatus())) {
            System.out.println(
                    "TEST 13 PASSED: Manual availability accepted.");
        } else {
            System.out.println("TEST 13 FAILED.");
        }
    }
}
