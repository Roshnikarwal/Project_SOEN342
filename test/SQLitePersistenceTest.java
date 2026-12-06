package test;

import AppointmentAndAvailability.*;
import data.ClinicDataStore;
import data.DatabaseConnection;

import java.io.File;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;

/** Data saved to SQLite is loaded again after a restart, and the database rejects double booking. */
public class SQLitePersistenceTest {

    private static int failures = 0;

    private static void check(String name, boolean passed) {
        System.out.println((passed ? "PASSED: " : "FAILED: ") + name);
        if (!passed) {
            failures++;
        }
    }

    public static void main(String[] args) throws Exception {

        File file = File.createTempFile("clinic-test", ".db");
        file.delete();
        file.deleteOnExit();
        String path = file.getAbsolutePath();

        // ---------------- first run ----------------
        ClinicDataStore store = new ClinicDataStore(new DatabaseConnection(path));

        Patient ana = new Patient(1L, "Ana", "One", LocalDate.of(1990, 5, 17), "514-555-0001", "AAAA00000001");
        Patient ben = new Patient(2L, "Ben", "Two", null, "514-555-0002", "BBBB00000002");
        store.addPatient(ana);
        store.addPatient(ben);

        HealthcareProfessional p1 = new HealthcareProfessional(1L, "Amelie", "Tremblay", "Dr.", "Family Medicine");
        p1.updateSchedule(new Schedule("MONDAY", LocalTime.of(9, 0), LocalTime.of(12, 0)));

        store.addAvailabilitySlot(new AvailabilitySlot(1L, p1,
                LocalDateTime.of(2026, 12, 7, 9, 0), LocalDateTime.of(2026, 12, 7, 9, 30)));
        store.addAvailabilitySlot(new AvailabilitySlot(2L, p1,
                LocalDateTime.of(2026, 12, 7, 9, 30), LocalDateTime.of(2026, 12, 7, 10, 0)));
        store.addAvailabilitySlot(new AvailabilitySlot(3L, p1,
                LocalDateTime.of(2026, 12, 7, 10, 0), LocalDateTime.of(2026, 12, 7, 10, 30)));

        Resource room = new Resource("Exam Room 1", ResourceType.ROOM);
        ServiceType checkup = new ServiceType("CHECKUP", "Check-up", false);
        checkup.addResourceRequirement(room, 1);
        checkup.addResourceRequirement(new Resource("Nurse", ResourceType.STAFF_ROLE), 1);
        store.addServiceType(checkup);

        ReferringProfessional referrer =
                new ReferringProfessional(50L, "Rita", "Gomez", "LIC-9", true);
        Referral referral = new Referral(1L, ana, referrer, "Family Medicine", null,
                "Persistent cough", 2, LocalDate.of(2026, 11, 20), "ACTIVE");
        store.addReferral(referral);

        AppointmentController controller = new AppointmentController(store);
        ConsultationController consultations = new ConsultationController(store);

        Appointment booked = controller.bookAppointment(
                1L, new BookingInfo(1L, p1), checkup, referral);
        Appointment other = controller.bookAppointment(
                2L, new BookingInfo(2L, p1), checkup, null);
        controller.cancelAppointment(other.getAppointmentId());

        consultations.registerPatientArrival(booked.getAppointmentId());
        consultations.recordConsultation(booked.getAppointmentId(),
                "Dry cough", "Bronchitis", "Rest and fluids", true);

        WaitingListEntry waiting = new WaitingListEntry(
                1L, ben, p1, "Family Medicine", 1,
                LocalDate.of(2026, 12, 1), LocalDate.of(2026, 12, 31));
        waiting.offer(store.findAvailabilitySlot(3L));
        store.addWaitingListEntry(waiting);

        store.persistAll();     // Main calls this after every menu option
        store.close();

        // ---------------- second run: restart ----------------
        ClinicDataStore reopened = new ClinicDataStore(new DatabaseConnection(path));

        Patient loadedAna = reopened.findPatient(1L);
        check("patient is loaded", loadedAna != null
                && "AAAA00000001".equals(loadedAna.getRamqNumber())
                && LocalDate.of(1990, 5, 17).equals(loadedAna.getDateOfBirth()));
        check("professional and schedule are loaded",
                reopened.findHealthcareProfessional(1L) != null
                && reopened.findHealthcareProfessional(1L).getSchedules().size() == 1
                && "Family Medicine".equals(reopened.findHealthcareProfessional(1L).getSpecialty()));
        check("slots are loaded", reopened.getAvailabilitySlots().size() == 3);
        check("booked slot is BOOKED, cancelled slot is AVAILABLE again",
                reopened.findAvailabilitySlot(1L).getStatus() == AvailabilityStatus.BOOKED
                && reopened.findAvailabilitySlot(2L).getStatus() == AvailabilityStatus.AVAILABLE);

        ServiceType loadedType = reopened.findServiceType("checkup");
        check("service type keeps its two requirements",
                loadedType != null && loadedType.getResourceRequirements().size() == 2);
        check("resources are loaded", reopened.getResources().size() == 2);

        Referral loadedReferral = reopened.findReferral(1L);
        check("referral is loaded with its referring professional",
                loadedReferral != null
                && loadedReferral.getReferringProfessional() instanceof ReferringProfessional
                && "Persistent cough".equals(loadedReferral.getClinicalReason())
                && loadedReferral.getPriority() == 2);

        Appointment loaded = reopened.findAppointment(booked.getAppointmentId());
        check("appointment is loaded",
                loaded != null && "ARRIVED".equals(loaded.getStatus())
                && loaded.getReferral() != null
                && loaded.getArrivalTime() != null);
        check("resource allocations are loaded",
                loaded != null && loaded.getResourceAllocations().size() == 2);
        check("consultation is loaded",
                loaded != null && loaded.getConsultation() != null);
        check("cancelled appointment stays cancelled",
                "CANCELLED".equals(reopened.findAppointment(other.getAppointmentId()).getStatus()));
        check("clinical record is loaded",
                loadedAna.getClinicalRecord() != null
                && loadedAna.getClinicalRecord().getEntries().size() == 1
                && "Bronchitis".equals(loadedAna.getClinicalRecord().getEntries().get(0).getDiagnosis()));
        check("waiting list entry is loaded",
                reopened.getWaitingListEntries().size() == 1
                && reopened.getWaitingListEntries().get(0).getStatus() == WaitingListStatus.OFFERED
                && reopened.getWaitingListEntries().get(0).getOfferedSlot() != null
                && reopened.getWaitingListEntries().get(0).getRequestedProfessional() != null
                && reopened.getWaitingListEntries().get(0).getRequestedProfessional()
                        .getProfessionalId().equals(1L)
                && "Family Medicine".equals(
                        reopened.getWaitingListEntries().get(0).getRequestedSpecialty()));

        // The persisted offer reserves slot 3. Accept it after restart and verify
        // that the next appointment ID is assigned to the waiting-list patient.
        AppointmentController again = new AppointmentController(reopened);
        WaitingListController waitingListController = new WaitingListController(reopened);
        Appointment next = waitingListController.acceptOffer(1L, again);
        check("persisted waiting-list offer can be accepted after restart",
                next.getAppointmentId() == 3L
                && next.getPatient().getPatientId().equals(2L)
                && next.getSlot().getSlotId().equals(3L)
                && reopened.getWaitingListEntries().get(0).getStatus()
                        == WaitingListStatus.BOOKED);

        // a booking that only touches the saved one is allowed
        Appointment touching = again.bookAppointment(1L,
                new BookingInfo(2L, reopened.findHealthcareProfessional(1L)),
                reopened.findServiceType("CHECKUP"), null);
        check("touching booking after restart is allowed",
                touching.getStatus().equals("CONFIRMED"));

        // the saved allocations still block the room for an overlapping time
        HealthcareProfessional p2 = new HealthcareProfessional(2L, "Marc", "Roy", "Dr.", "Family Medicine");
        reopened.addAvailabilitySlot(new AvailabilitySlot(4L, p2,
                LocalDateTime.of(2026, 12, 7, 9, 15), LocalDateTime.of(2026, 12, 7, 9, 45)));
        boolean blocked = false;
        try {
            again.bookAppointment(2L, new BookingInfo(4L, p2),
                    reopened.findServiceType("CHECKUP"), null);
        } catch (IllegalStateException e) {
            blocked = e.getMessage().contains("resource");
        }
        check("saved allocation blocks an overlapping booking after restart", blocked);
        reopened.close();

        // ---------------- the database itself rejects a double booking ----------------
        DatabaseConnection raw = new DatabaseConnection(path);
        Connection c = raw.getConnection();

        boolean rejected = false;
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO appointment_resource_allocation("
                + "appointment_id, resource_id, start_time, end_time)"
                + " VALUES (?,1,?,?)")) {
            ps.setLong(1, next.getAppointmentId());
            ps.setString(2, "2026-12-07T09:15:00");
            ps.setString(3, "2026-12-07T09:45:00");
            ps.executeUpdate();
        } catch (java.sql.SQLException e) {
            rejected = String.valueOf(e.getMessage()).contains("double booked");
        }
        check("database trigger rejects overlapping allocation", rejected);

        boolean slotRejected = false;
        try (PreparedStatement ps = c.prepareStatement(
                "INSERT INTO appointment(appointment_id, patient_id, professional_id,"
                + " slot_id, start_time, duration_minutes, status)"
                + " VALUES (99,2,1,1,?,30,'CONFIRMED')")) {
            ps.setString(1, "2026-12-07T09:00:00");
            ps.executeUpdate();
        } catch (java.sql.SQLException e) {
            slotRejected = true;
        }
        check("database index rejects a second active booking of a slot", slotRejected);

        raw.close();

        System.out.println(failures == 0 ? "ALL PASSED" : failures + " FAILED");
        if (failures > 0) {
            System.exit(1);
        }
    }
}
