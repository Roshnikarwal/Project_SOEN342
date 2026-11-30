
package test;

import AppointmentAndAvailability.*;
import CalendarExport.*;
import data.ClinicDataStore;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.nio.file.Files;
import java.nio.file.Path;

public class CalendarExportTest {

    public static void main(String[] args) throws Exception {

        ClinicDataStore store = new ClinicDataStore();

        Patient patient1 = new Patient(
                101L, "Sarah", "Martin",
                null, "5145551234", "MART00000000"
        );

        Patient patient2 = new Patient(
                102L, "Thomas", "Roy",
                null, "5145555678", "ROY000000000"
        );

        store.addPatient(patient1);
        store.addPatient(patient2);

        HealthcareProfessional doctor1 =
                new HealthcareProfessional(
                        1L, "Amelie", "Tremblay",
                        "Dr.", "Family Medicine"
                );

        HealthcareProfessional doctor2 =
                new HealthcareProfessional(
                        2L, "Paul", "Bernard",
                        "Dr.", "Cardiology"
                );

        LocalDate today =
                LocalDate.now(ZoneId.of("America/Toronto"));

        LocalDate futureDate = today.plusDays(5);

        // Slot 1: Doctor 1, Patient 1
        store.addAvailabilitySlot(new AvailabilitySlot(
                1L, doctor1,
                futureDate.atTime(9, 0),
                futureDate.atTime(9, 30)
        ));

        // Slot 2: Doctor 1, Patient 2
        store.addAvailabilitySlot(new AvailabilitySlot(
                2L, doctor1,
                futureDate.atTime(10, 0),
                futureDate.atTime(10, 30)
        ));

        // Slot 3: Doctor 2, Patient 1
        store.addAvailabilitySlot(new AvailabilitySlot(
                3L, doctor2,
                futureDate.atTime(11, 0),
                futureDate.atTime(11, 30)
        ));

        // Slot 4: Appointment to cancel
        store.addAvailabilitySlot(new AvailabilitySlot(
                4L, doctor1,
                futureDate.atTime(13, 0),
                futureDate.atTime(13, 30)
        ));

        // Slot 5: Past appointment
        store.addAvailabilitySlot(new AvailabilitySlot(
                5L, doctor1,
                today.minusDays(5).atTime(9, 0),
                today.minusDays(5).atTime(9, 30)
        ));

        AppointmentController appointments =
                new AppointmentController(store);

        Appointment appointment1 = appointments.bookAppointment(
                101L, new BookingInfo(1L, doctor1));

        Appointment appointment2 = appointments.bookAppointment(
                102L, new BookingInfo(2L, doctor1));

        Appointment appointment3 = appointments.bookAppointment(
                101L, new BookingInfo(3L, doctor2));

        Appointment cancelled = appointments.bookAppointment(
                101L, new BookingInfo(4L, doctor1));

        Appointment past = appointments.bookAppointment(
                101L, new BookingInfo(5L, doctor1));

        appointments.cancelAppointment(
                cancelled.getAppointmentId());

        appointments.finalizeAppointment(
                appointment1.getAppointmentId(),
                "Confidential diagnosis and medical notes."
        );

        CalendarExportController controller =
                new CalendarExportController(
                        appointments,
                        new ICalendarGateway()
                );

        Path directory = Files.createTempDirectory(
                "calendar-export-test");

        String professionalFile =
                directory.resolve("professional.ics").toString();

        String patientFile =
                directory.resolve("patient.ics").toString();

        String dateFile =
                directory.resolve("date.ics").toString();

        String defaultFile =
                directory.resolve("default.ics").toString();

        String emptyFile =
                directory.resolve("empty.ics").toString();

        // TEST 1: Generate an ICS file
        int professionalCount = controller.exportByProfessional(
                1L, today, professionalFile);

        check(1,
                Files.exists(Path.of(professionalFile))
                        && Files.size(Path.of(professionalFile)) > 0,
                "ICS file generated.");

        String professionalContent =
                Files.readString(Path.of(professionalFile));

        // TEST 2: Export by professional
        check(2,
                professionalCount == 2
                        && containsAppointment(
                                professionalContent, appointment1)
                        && containsAppointment(
                                professionalContent, appointment2)
                        && !containsAppointment(
                                professionalContent, appointment3),
                "Professional filter works.");

        // TEST 3: Export by patient
        int patientCount = controller.exportByPatient(
                101L, today, patientFile);

        String patientContent =
                Files.readString(Path.of(patientFile));

        check(3,
                patientCount == 2
                        && containsAppointment(
                                patientContent, appointment1)
                        && containsAppointment(
                                patientContent, appointment3)
                        && !containsAppointment(
                                patientContent, appointment2),
                "Patient filter works.");

        // TEST 4: Custom start date
        int dateCount = controller.exportByProfessional(
                1L, today.minusDays(10), dateFile);

        String dateContent =
                Files.readString(Path.of(dateFile));

        check(4,
                dateCount == 3
                        && containsAppointment(dateContent, past),
                "Custom start date works.");

        // TEST 5: Default to current date
        int defaultCount = controller.exportByProfessional(
                1L, null, defaultFile);

        String defaultContent =
                Files.readString(Path.of(defaultFile));

        check(5,
                defaultCount == 2
                        && !containsAppointment(defaultContent, past),
                "Default start date works.");

        // TEST 6: Exclude cancelled appointments
        check(6,
                !containsAppointment(professionalContent, cancelled)
                        && !containsAppointment(patientContent, cancelled)
                        && !containsAppointment(dateContent, cancelled),
                "Cancelled appointments excluded.");

        // TEST 7: Exclude confidential information
        String allContent = professionalContent
                + patientContent + dateContent + defaultContent;

        check(7,
                !allContent.contains("MART00000000")
                        && !allContent.contains("ROY000000000")
                        && !allContent.contains("5145551234")
                        && !allContent.contains("5145555678")
                        && !allContent.contains("Confidential diagnosis"),
                "Confidential information excluded.");

        // TEST 8: Exclude patient names
        check(8,
                !professionalContent.contains("Sarah")
                        && !professionalContent.contains("Martin")
                        && !professionalContent.contains("Thomas")
                        && !professionalContent.contains("Roy"),
                "Patient names excluded from professional calendar.");

        // TEST 9: Reject invalid file extension
        try {

            controller.exportByProfessional(
                    1L, today,
                    directory.resolve("invalid.txt").toString());

            check(9, false, "Invalid extension rejected.");

        } catch (IllegalArgumentException e) {

            check(9, true, "Invalid extension rejected.");
        }

        // TEST 10: No matching appointments
        try {

            int emptyCount = controller.exportByProfessional(
                    999L, today, emptyFile);

            String emptyContent =
                    Files.readString(Path.of(emptyFile));

            check(10,
                    emptyCount == 0
                            && !emptyContent.contains("BEGIN:VEVENT"),
                    "Empty export handled.");

        } catch (Exception e) {

            check(10, false,
                    "Empty export failed: " + e.getMessage());
        }

        // TEST 11: Verify iCalendar structure
        check(11,
                professionalContent.contains("BEGIN:VCALENDAR")
                        && professionalContent.contains("VERSION:2.0")
                        && professionalContent.contains("PRODID:")
                        && professionalContent.contains("BEGIN:VEVENT")
                        && professionalContent.contains("UID:")
                        && professionalContent.contains("DTSTAMP")
                        && professionalContent.contains("DTSTART")
                        && professionalContent.contains("DTEND")
                        && professionalContent.contains("SUMMARY:")
                        && professionalContent.contains("END:VEVENT")
                        && professionalContent.contains("END:VCALENDAR"),
                "Required iCalendar structure present.");


         // TEST 12: Export by referral type

          Referral cardiologyReferral = new Referral(
           1L,
           doctor1,
           "Cardiology",
           doctor2
        );

          Referral dermatologyReferral = new Referral(
           2L,
           doctor1,
           "Dermatology",
            null
        );

         // Assign referrals to appointments
           appointments.assignReferral(
           appointment1.getAppointmentId(),
           cardiologyReferral);

           appointments.assignReferral(
           appointment2.getAppointmentId(),
           dermatologyReferral);

           appointments.assignReferral(
           cancelled.getAppointmentId(),
           cardiologyReferral);

        // Export cardiology referrals
          String referralFile =
          directory.resolve("referral.ics").toString();

          int referralCount = controller.exportByReferralType(
          "Cardiology", today, referralFile);

        String referralContent =
        Files.readString(Path.of(referralFile));

         check(12,
            referralCount == 1
                && containsAppointment(
                        referralContent, appointment1)
                && !containsAppointment(
                        referralContent, appointment2)
                && !containsAppointment(
                        referralContent, appointment3)
                && !containsAppointment(
                        referralContent, cancelled),
        "Referral type filter works.");


        System.out.println("\nExported test files: " + directory);
    }

    // Verify that a specific appointment appears in an ICS file
    private static boolean containsAppointment(
            String content,
            Appointment appointment) {

        return content.contains(
                "UID:appointment-"
                        + appointment.getAppointmentId()
                        + "@clinic.local");
    }

    // Display test result
    private static void check(
            int testNumber,
            boolean condition,
            String message) {

        if (condition) {
            System.out.println(
                    "TEST " + testNumber + " PASSED: " + message);
        } else {
            System.out.println(
                    "TEST " + testNumber + " FAILED: " + message);
        }
    }
}
