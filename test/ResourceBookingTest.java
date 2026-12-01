package test;

import AppointmentAndAvailability.*;
import data.ClinicDataStore;
import java.time.LocalDateTime;

/** Resource double-booking prevention (in memory). */
public class ResourceBookingTest {

    private static int failures = 0;

    private static void check(String name, boolean passed) {
        System.out.println((passed ? "PASSED: " : "FAILED: ") + name);
        if (!passed) {
            failures++;
        }
    }

    private static AvailabilitySlot slot(
            long id, HealthcareProfessional p, int h, int m, int h2, int m2) {
        return new AvailabilitySlot(id, p,
                LocalDateTime.of(2026, 12, 7, h, m),
                LocalDateTime.of(2026, 12, 7, h2, m2));
    }

    public static void main(String[] args) {

        ClinicDataStore store = new ClinicDataStore();

        store.addPatient(new Patient(1L, "Ana", "One", null, "514-555-0001", "AAAA00000001"));
        store.addPatient(new Patient(2L, "Ben", "Two", null, "514-555-0002", "BBBB00000002"));
        store.addPatient(new Patient(3L, "Cleo", "Three", null, "514-555-0003", "CCCC00000003"));

        HealthcareProfessional p1 = new HealthcareProfessional(1L, "Amelie", "Tremblay", "Dr.", "Family Medicine");
        HealthcareProfessional p2 = new HealthcareProfessional(2L, "Marc", "Roy", "Dr.", "Family Medicine");

        store.addAvailabilitySlot(slot(1, p1, 9, 0, 9, 30));
        store.addAvailabilitySlot(slot(2, p2, 9, 10, 9, 30));   // overlaps slot 1, only touches slot 3
        store.addAvailabilitySlot(slot(3, p1, 9, 30, 10, 0));   // only touches slot 1

        Resource room = new Resource("Exam Room 1", ResourceType.ROOM);
        ServiceType checkup = new ServiceType("CHECKUP", "Check-up", false);
        checkup.addResourceRequirement(room, 1);
        store.addServiceType(checkup);

        AppointmentController controller = new AppointmentController(store);

        Appointment first = controller.bookAppointment(
                1L, new BookingInfo(1L, p1), checkup, null);
        check("first booking holds the room", first.getResourceAllocations().size() == 1);

        boolean rejected = false;
        try {
            controller.bookAppointment(2L, new BookingInfo(2L, p2), checkup, null);
        } catch (IllegalStateException e) {
            rejected = e.getMessage().contains("resource");
        }
        check("overlapping booking is rejected", rejected);
        check("rejected booking left the slot free", !store.isSlotBooked(2L));
        check("rejected booking was not stored", store.getAppointments().size() == 1);

        Appointment touching = controller.bookAppointment(
                3L, new BookingInfo(3L, p1), checkup, null);
        check("touching period is allowed", touching.getStatus().equals("CONFIRMED"));

        controller.cancelAppointment(first.getAppointmentId());
        check("cancel releases the resource",
                store.isResourceFree(room,
                        LocalDateTime.of(2026, 12, 7, 9, 0),
                        LocalDateTime.of(2026, 12, 7, 9, 30)));

        Appointment second = controller.bookAppointment(
                2L, new BookingInfo(2L, p2), checkup, null);
        check("room can be booked again after cancel", second.getStatus().equals("CONFIRMED"));

        // a service type without resources is never blocked
        ServiceType talk = new ServiceType("TALK", "Talk", false);
        store.addServiceType(talk);
        check("service without resources has no conflict",
                store.findUnavailableResources(talk.getResourceRequirements(),
                        LocalDateTime.of(2026, 12, 7, 9, 0),
                        LocalDateTime.of(2026, 12, 7, 9, 30)).isEmpty());

        check("resources are listed", store.getResources().contains(room));

        System.out.println(failures == 0 ? "ALL PASSED" : failures + " FAILED");
        if (failures > 0) {
            System.exit(1);
        }
    }
}
