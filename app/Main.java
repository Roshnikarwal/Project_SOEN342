
package app;

import AppointmentAndAvailability.*;
import data.ClinicDataStore;
import data.DatabaseConnection;
import data.PersistenceException;

import java.io.IOException;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.DayOfWeek;
import java.time.format.DateTimeParseException;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.Scanner;
import CalendarExport.*;

public class Main {

    public static void main(String[] args) {

        System.out.println("Clinic Appointment Tracking System");

        // Data is saved in clinic.db. Start with "--memory" to save nothing.
        boolean inMemory = args.length > 0 && args[0].equals("--memory");

        ClinicDataStore store = inMemory
                ? new ClinicDataStore()
                : new ClinicDataStore(new DatabaseConnection("clinic.db"));
        CSVAvailabilityService csv = new CSVAvailabilityService(store);
        AvailabilityController controller = new AvailabilityController(store);
        WaitingListController waitingList = new WaitingListController(store);
        AppointmentController appointments = new AppointmentController(store, waitingList);
        ConsultationController consultations = new ConsultationController(store);

        // Calendar export controller
           CalendarExportController calendarExport =
            new CalendarExportController(
                    appointments,
                    new ICalendarGateway());

        try (Scanner input = new Scanner(System.in)) {

            boolean running = true;

            while (running) {

                System.out.println(
                        "\n1. Book appointment"
                        + "\n2. Search availability"
                        + "\n3. Make availability"
                        + "\n4. Import availability from CSV"
                        + "\n5. Export availability to CSV"
                        + "\n6. View appointments"
                        + "\n7. Cancel appointment"
                        + "\n8. Finalize appointment"
                        + "\n9. Export appointments to iCalendar"
                        + "\n10. Create and assign referral"
                        + "\n11. Register patient arrival"
                        + "\n12. Record consultation"
                        + "\n13. View patient clinical record"
                        + "\n14. View referrals"
                        + "\n15. Update referral status"
                        + "\n16. Define service type and resource requirements"
                        + "\n17. View resources and their bookings"
                        + "\n18. Join waiting list"
                        + "\n19. View waiting list"
                        + "\n20. Accept offered slot"
                        + "\n21. Decline offered slot"
                        + "\n22. Remove from waiting list"
                        + "\n23. Change waiting-list priority"
                        + "\n0. Exit");

                System.out.print("Choose an option: ");
                String choice = input.nextLine().trim();

                try {
                    switch (choice) {

                        case "1":
                            book(input, controller, appointments, store);
                            break;

                        case "2":
                            search(input, controller);
                            break;

                        case "3":
                            make(input, controller);
                            break;

                        case "4":
                            importAvailability(input, csv);
                            break;

                        case "5":
                            exportAvailability(input, csv, store);
                            break;

                        case "6":
                            viewAppointments(appointments);
                            break;

                        case "7":
                            cancelAppointment(input, appointments);
                            break;

                        case "8":
                            finalizeAppointment(input, appointments);
                            break;

                        case "9":
                            exportCalendar(input, calendarExport);
                            break;
                        case "10":
                            assignReferral(input, appointments, store);
                            break;

                        case "11":
                            registerArrival(input, consultations);
                            break;

                        case "12":
                            recordConsultation(input, consultations);
                            break;

                        case "13":
                            viewClinicalRecord(input, consultations);
                            break;

                        case "14":
                            viewReferrals(appointments);
                            break;

                        case "15":
                            updateReferralStatus(input, appointments);
                            break;

                        case "16":
                            defineServiceType(input, store);
                            break;

                        case "17":
                            viewResources(store);
                            break;

                        case "18":
                            addToWaitingList(input, waitingList, store);
                            break;

                        case "19":
                            viewWaitingList(waitingList);
                            break;

                        case "20":
                            acceptWaitingListOffer(input, waitingList, appointments);
                            break;

                        case "21":
                            declineWaitingListOffer(input, waitingList);
                            break;

                        case "22":
                            removeFromWaitingList(input, waitingList);
                            break;

                        case "23":
                            changeWaitingListPriority(input, waitingList);
                            break;

                        case "0":
                            running = false;
                            break;

                        default:
                            System.out.println("Choose a listed option.");
                    }

                    // save the changes made by this option to SQLite
                    store.persistAll();

                } catch (IllegalArgumentException | IllegalStateException e) {
                    System.out.println(
                            "Unable to complete request: " + e.getMessage());
                } catch (PersistenceException e) {
                    System.out.println(
                            "Could not save to the database: " + e.getMessage());
                }
            }
        } finally {
            store.close();
        }
    }

    // Resource management: every resource and the appointments that hold it
    private static void viewResources(ClinicDataStore store) {

        List<Resource> resources = store.getResources();

        if (resources.isEmpty()) {
            System.out.println(
                    "No resources yet. Define a service type (option 16) first.");
            return;
        }

        for (Resource resource : resources) {

            System.out.println(resource.getName() + " (" + resource.getType() + ")");

            boolean booked = false;

            for (Appointment appointment : store.getAppointments()) {
                if (!appointment.holdsResources()) {
                    continue;
                }
                for (ResourceAllocation allocation
                        : appointment.getResourceAllocations()) {
                    if (allocation.getResource().equals(resource)) {
                        booked = true;
                        System.out.println("  appointment "
                                + appointment.getAppointmentId() + ": "
                                + allocation.getStartTime() + " - "
                                + allocation.getEndTime());
                    }
                }
            }

            if (!booked) {
                System.out.println("  not booked");
            }
        }
    }

    // Search availability
    private static void search(
            Scanner input,
            AvailabilityController controller) {

        System.out.println("Leave a filter blank to include all values.");

        System.out.print("Professional name: ");
        String professional = input.nextLine();

        System.out.print("Specialty: ");
        String specialty = input.nextLine();

        LocalDate from = readOptionalDate(
                input, "From date (YYYY-MM-DD): ");

        LocalDate to = readOptionalDate(
                input, "To date (YYYY-MM-DD): ");

        List<AvailabilitySlot> slots = controller.searchAvailability(
                professional, specialty, from, to);

        if (slots.isEmpty()) {
            System.out.println(
                    "No available slots match those criteria.");
            return;
        }

        for (AvailabilitySlot slot : slots) {

            HealthcareProfessional provider = slot.getProfessional();

            System.out.printf(
                    "%d | %s (%s) | %s - %s%n",
                    slot.getSlotId(),
                    provider.getFullName(),
                    provider.getSpecialty(),
                    slot.getStartTime(),
                    slot.getEndTime());
        }
    }

    // Book an appointment
    private static void book(
            Scanner input,
            AvailabilityController availability,
            AppointmentController appointments,
            ClinicDataStore store) {

        System.out.print("Patient ID: ");
        long patientId = Long.parseLong(input.nextLine().trim());

        Patient patient = store.findPatient(patientId);

        if (patient == null) {

            System.out.println(
                    "Patient is not registered. Enter patient details to register.");

            System.out.print("First name: ");
            String firstName = input.nextLine().trim();

            System.out.print("Last name: ");
            String lastName = input.nextLine().trim();

            System.out.print("Date of birth (YYYY-MM-DD, or blank): ");
            String dob = input.nextLine().trim();

            System.out.print("Phone: ");
            String phone = input.nextLine().trim();

            System.out.print("RAMQ number (or blank): ");
            String ramq = input.nextLine().trim();

            patient = new Patient(
                    patientId,
                    firstName,
                    lastName,
                    dob.isEmpty() ? null : LocalDate.parse(dob),
                    phone,
                    ramq);

            store.addPatient(patient);
        }

        ServiceType serviceType = null;
        List<ServiceType> serviceTypes = store.getServiceTypes();
        if (!serviceTypes.isEmpty()) {
            System.out.println("Available service types:");
            for (ServiceType candidate : serviceTypes) {
                System.out.printf("%s | %s | referral required: %s%n",
                        candidate.getCode(), candidate.getName(), candidate.isRequiresReferral());
            }
            System.out.print("Service code (blank for no service): ");
            String serviceCode = input.nextLine().trim();
            if (!serviceCode.isEmpty()) {
                serviceType = store.findServiceType(serviceCode);
                if (serviceType == null) throw new IllegalArgumentException("Service type not found.");
            }
        }

        Referral referral = null;
        if (serviceType != null && serviceType.isRequiresReferral()) {
            List<Referral> referrals = store.getReferrals().stream()
                    .filter(item -> item.getPatient() != null
                            && item.getPatient().getPatientId().equals(patientId)
                            && "ACTIVE".equals(item.getStatus()))
                    .toList();
            if (referrals.isEmpty()) {
                throw new IllegalArgumentException("No active referral exists for this patient.");
            }
            System.out.println("Active referrals:");
            for (Referral item : referrals) {
                System.out.printf("%d | %s | %s%n", item.getReferralId(),
                        item.getReferralType(), item.getClinicalReason());
            }
            System.out.print("Referral ID: ");
            referral = store.findReferral(Long.parseLong(input.nextLine().trim()));
        }

        System.out.println("Search for a slot for this booking.");

        System.out.print("Professional name (blank for any): ");
        String professional = input.nextLine();

        System.out.print("Specialty (blank for any): ");
        String specialty = input.nextLine();

        LocalDate from = readOptionalDate(
                input, "From date (YYYY-MM-DD, blank for any): ");

        LocalDate to = readOptionalDate(
                input, "To date (YYYY-MM-DD, blank for any): ");

        List<AvailabilitySlot> slots = availability.searchAvailability(
                professional, specialty, from, to);

        if (slots.isEmpty()) {
            System.out.println(
                    "No available slots found. No appointment was booked.");
            return;
        }

        for (AvailabilitySlot slot : slots) {

            System.out.printf(
                    "%d | %s | %s - %s%n",
                    slot.getSlotId(),
                    slot.getProfessional().getFullName(),
                    slot.getStartTime(),
                    slot.getEndTime());
        }

        System.out.print("Slot ID to book: ");
        long slotId = Long.parseLong(input.nextLine().trim());

        AvailabilitySlot slot = store.findAvailabilitySlot(slotId);

        if (slot == null) {
            throw new IllegalArgumentException(
                    "Availability slot not found.");
        }

        Appointment appointment = appointments.bookAppointment(
                patientId, new BookingInfo(slotId, slot.getProfessional()),
                serviceType, referral);

        System.out.printf(
                "Appointment %d confirmed for %s with %s at %s.%n",
                appointment.getAppointmentId(),
                patient.getFullName(),
                slot.getProfessional().getFullName(),
                slot.getStartTime());
        if (!appointment.getResourceAllocations().isEmpty()) {
            System.out.println("Allocated resources:");
            for (ResourceAllocation allocation : appointment.getResourceAllocations()) {
                System.out.println("- " + allocation.getResource().getName()
                        + " (" + allocation.getResource().getType() + ")");
            }
        }
    }

    // Make availability
    private static void make(
            Scanner input,
            AvailabilityController controller) {

        System.out.print("Professional ID: ");
        long professionalId = Long.parseLong(input.nextLine().trim());

        System.out.print("First name: ");
        String firstName = input.nextLine().trim();

        System.out.print("Last name: ");
        String lastName = input.nextLine().trim();

        System.out.print("Title: ");
        String title = input.nextLine().trim();

        System.out.print("Specialty: ");
        String specialty = input.nextLine().trim();

        System.out.print("From date (YYYY-MM-DD): ");
        LocalDate fromDate = LocalDate.parse(input.nextLine().trim());

        System.out.print("To date (YYYY-MM-DD): ");
        LocalDate toDate = LocalDate.parse(input.nextLine().trim());

        System.out.print("Pattern (DAILY, WEEKLY, MONTHLY): ");
        RepetitionPattern.Type patternType = RepetitionPattern.Type.valueOf(
                input.nextLine().trim().toUpperCase());
        RepetitionPattern pattern;

        if (patternType == RepetitionPattern.Type.WEEKLY) {

            System.out.print(
                    "Weekdays (comma-separated, e.g. MONDAY,WEDNESDAY): ");

            Set<DayOfWeek> weekDays = new HashSet<>();
            for (String day : input.nextLine().split(",")) {
                weekDays.add(
                        DayOfWeek.valueOf(day.trim().toUpperCase()));
            }
            pattern = RepetitionPattern.weekly(weekDays);

        } else if (patternType == RepetitionPattern.Type.MONTHLY) {

            System.out.print("Day of month (1-31): ");
            pattern = RepetitionPattern.monthly(
                    Integer.parseInt(input.nextLine().trim()));
        } else {
            pattern = RepetitionPattern.daily();
        }

        System.out.print("Start time (HH:MM): ");
        LocalTime start = LocalTime.parse(input.nextLine().trim());

        System.out.print("End time (HH:MM): ");
        LocalTime end = LocalTime.parse(input.nextLine().trim());

        System.out.print(
                "Slot length in minutes (0 for one block per matching date): ");

        int slotLength = Integer.parseInt(input.nextLine().trim());

        HealthcareProfessional provider = new HealthcareProfessional(
                professionalId,
                firstName,
                lastName,
                title,
                specialty);

        List<AvailabilitySlot> created = controller.makeAvailability(
                provider, pattern, fromDate, toDate, start, end, slotLength);

        System.out.println("Created " + created.size() + " slot(s).");
    }

    // Import availability from CSV
    private static void importAvailability(
            Scanner input,
            CSVAvailabilityService csv) {

        System.out.print("Source CSV path: ");
        String path = input.nextLine().trim();

        try {

            int imported = csv.importAvailability(path);

            System.out.println(
                    "Imported " + imported + " availability slot(s).");

        } catch (IOException e) {

            System.out.println(
                    "Could not import availability: " + e.getMessage());
        }
    }

    // Export availability to CSV
    private static void exportAvailability(
            Scanner input,
            CSVAvailabilityService csv,
            ClinicDataStore store) {

        System.out.print("Output CSV path: ");
        String path = input.nextLine().trim();

        try {

            csv.exportAvailability(path);

            System.out.println(
                    "Exported " + store.getAvailabilitySlots().size()
                    + " availability slot(s).");

        } catch (IOException e) {

            System.out.println(
                    "Could not export availability: " + e.getMessage());
        }
    }

    // View all appointments
    private static void viewAppointments(
            AppointmentController controller) {

        List<Appointment> appointments = controller.getAppointments();

        if (appointments.isEmpty()) {

            System.out.println("No appointments found.");
            return;
        }

        for (Appointment appointment : appointments) {

            System.out.println("-------------------------");

            System.out.println("Appointment ID: "
                    + appointment.getAppointmentId());

            System.out.println("Patient: "
                    + appointment.getPatient().getFullName());

            System.out.println("Professional: "
                    + appointment.getProfessional().getFullName());

            System.out.println("Start time: "
                    + appointment.getSlot().getStartTime());

            System.out.println("End time: "
                    + appointment.getSlot().getEndTime());

            System.out.println("Status: "
                    + appointment.getStatus());

            System.out.println("Additional notes: "
                    + appointment.getAdditionalNotes());

            if (appointment.getServiceType() != null) {
                System.out.println("Service: " + appointment.getServiceType().getName());
                for (ResourceAllocation allocation : appointment.getResourceAllocations()) {
                    System.out.println("Allocated resource: "
                            + allocation.getResource().getName() + " ("
                            + allocation.getStartTime() + " - "
                            + allocation.getEndTime() + ")");
                }
            }

            if (appointment.getArrivalTime() != null) {
                System.out.println("Arrival time: " + appointment.getArrivalTime());
            }

           // Display referral information
              if (appointment.getReferral() != null) {

               System.out.println("Referral ID: "
               + appointment.getReferral().getReferralId());

               System.out.println("Referral type: "
               + appointment.getReferral().getReferralType());

               System.out.println("Referral status: "
               + appointment.getReferral().getStatus());

             } else {
                System.out.println("Referral: None");
             }         
        }

        System.out.println("-------------------------");
    }

    // NEW: Cancel an appointment
    private static void cancelAppointment(
            Scanner input,
            AppointmentController controller) {

        if (controller.getAppointments().isEmpty()) {
            System.out.println("No appointments found.");
            return;
        }

        viewAppointments(controller);

        System.out.print("Appointment ID to cancel: ");

        Long appointmentId = Long.parseLong(
                input.nextLine().trim());

        WaitingListEntry offered = controller.cancelAppointment(appointmentId);

        System.out.println("Appointment cancelled successfully.");
        if (offered != null) {
            System.out.printf("Slot offered to waiting-list entry %d (%s).%n",
                    offered.getEntryId(), offered.getPatient().getFullName());
        }
    }

    // NEW: Finalize an appointment
    private static void finalizeAppointment(
            Scanner input,
            AppointmentController controller) {

        if (controller.getAppointments().isEmpty()) {
            System.out.println("No appointments found.");
            return;
        }

        viewAppointments(controller);

        System.out.print("Appointment ID to finalize: ");

        Long appointmentId = Long.parseLong(
                input.nextLine().trim());

        System.out.print("Additional notes: ");
        String notes = input.nextLine();

        controller.finalizeAppointment(appointmentId, notes);

        System.out.println("Appointment finalized successfully.");
    }

    // Read an optional date
    private static LocalDate readOptionalDate(
            Scanner input,
            String prompt) {

        System.out.print(prompt);
        String value = input.nextLine().trim();

        if (value.isEmpty()) {
            return null;
        }

        try {

            return LocalDate.parse(value);

        } catch (DateTimeParseException e) {

            throw new IllegalArgumentException(
                    "Enter dates as YYYY-MM-DD.", e);
        }
    }

    
private static void exportCalendar(
        Scanner input,
        CalendarExportController controller) {

    System.out.println("\nExport appointments by:");

    System.out.println("1. Healthcare professional");
    System.out.println("2. Patient");
    System.out.println("3. Referral type");

    System.out.print("Choose an option: ");
    String choice = input.nextLine().trim();

    if (!choice.equals("1")
            && !choice.equals("2")
            && !choice.equals("3")) {

        System.out.println("Invalid export option.");
        return;
    }

    Long id = null;
    String referralType = null;

    if (choice.equals("3")) {

        System.out.print("Referral type: ");
        referralType = input.nextLine().trim();

    } else {

        System.out.print(
                choice.equals("1")
                        ? "Professional ID: "
                        : "Patient ID: ");

        id = Long.parseLong(input.nextLine().trim());
    }

    LocalDate startDate = readOptionalDate(
            input,
            "Start date (YYYY-MM-DD, blank for today): ");

    System.out.print("Output file path (.ics): ");
    String filePath = input.nextLine().trim();

    try {

        int exported;

        if (choice.equals("1")) {

            exported = controller.exportByProfessional(
                    id, startDate, filePath);

        } else if (choice.equals("2")) {

            exported = controller.exportByPatient(
                    id, startDate, filePath);

        } else {

            exported = controller.exportByReferralType(
                    referralType, startDate, filePath);
        }

        System.out.println(
                exported + " appointment(s) exported successfully.");

        System.out.println("File saved to: " + filePath);

    } catch (IOException e) {

        System.out.println(
                "Could not export calendar: " + e.getMessage());
    }
}


private static void assignReferral(
        Scanner input,
        AppointmentController controller,
        ClinicDataStore store) {

    if (controller.getAppointments().isEmpty()) {
        System.out.println("No appointments found.");
        return;
    }

    viewAppointments(controller);

    System.out.print("Appointment ID: ");
    Long appointmentId =
            Long.parseLong(input.nextLine().trim());

    Appointment appointment = store.findAppointment(appointmentId);
    if (appointment == null) {
        System.out.println("Appointment not found.");
        return;
    }

    System.out.print("Is the referring professional external? (y/n): ");
    boolean external = input.nextLine().trim().equalsIgnoreCase("y");
    HealthcareProfessional referringProfessional;
    if (external) {
        System.out.print("Referring professional first name: ");
        String firstName = input.nextLine().trim();
        System.out.print("Referring professional last name: ");
        String lastName = input.nextLine().trim();
        System.out.print("License number: ");
        String licenseNumber = input.nextLine().trim();
        long externalId = Long.MIN_VALUE + (System.nanoTime() & Long.MAX_VALUE);
        referringProfessional = new ReferringProfessional(
                externalId, firstName, lastName, licenseNumber, true);
    } else {
        System.out.print("Referring professional ID: ");
        Long referringId = Long.parseLong(input.nextLine().trim());
        referringProfessional = store.findHealthcareProfessional(referringId);
        if (referringProfessional == null) {
            System.out.println("Referring professional not found.");
            return;
        }
    }

    // Requested specialty
    System.out.print("Requested specialty (or blank): ");
    String requestedSpecialty =
            input.nextLine().trim();

    // Requested professional
    System.out.print("Requested professional ID (or blank): ");
    String requestedId = input.nextLine().trim();

    HealthcareProfessional requestedProfessional = null;

    if (!requestedId.isEmpty()) {

        requestedProfessional =
                store.findHealthcareProfessional(
                        Long.parseLong(requestedId));

        if (requestedProfessional == null) {
            System.out.println("Requested professional not found.");
            return;
        }
    }

    System.out.print("Clinical reason: ");
    String clinicalReason = input.nextLine().trim();

    System.out.print("Priority (1 is highest): ");
    int priority = Integer.parseInt(input.nextLine().trim());

    Referral referral = controller.issueReferral(
            appointment.getPatient().getPatientId(),
            referringProfessional,
            requestedSpecialty,
            requestedProfessional,
            clinicalReason,
            priority);

    // Associate referral with appointment
    controller.assignReferral(appointmentId, referral);

    System.out.println("Referral assigned successfully.");

    System.out.println("Referral ID: " + referral.getReferralId());

    System.out.println("Referral type: "
            + referral.getReferralType());
    System.out.println("Referral status: " + referral.getStatus());
}

private static void registerArrival(
        Scanner input, ConsultationController controller) {
    System.out.print("Appointment ID: ");
    Long appointmentId = Long.parseLong(input.nextLine().trim());
    controller.registerPatientArrival(appointmentId);
    System.out.println("Patient arrival registered.");
}

private static void recordConsultation(
        Scanner input, ConsultationController controller) {
    System.out.print("Appointment ID: ");
    Long appointmentId = Long.parseLong(input.nextLine().trim());
    System.out.print("Observations: ");
    String observations = input.nextLine();
    System.out.print("Diagnosis: ");
    String diagnosis = input.nextLine();
    System.out.print("Treatment recommendations: ");
    String treatment = input.nextLine();
    System.out.print("Follow-up required? (y/n): ");
    boolean followUp = input.nextLine().trim().equalsIgnoreCase("y");
    ClinicalEntry entry = controller.recordConsultation(
            appointmentId, observations, diagnosis, treatment, followUp);
    System.out.println("Consultation recorded at " + entry.getTimestamp() + ".");
}

private static void viewClinicalRecord(
        Scanner input, ConsultationController controller) {
    System.out.print("Patient ID: ");
    Long patientId = Long.parseLong(input.nextLine().trim());
    ClinicalRecord record = controller.viewClinicalRecord(patientId);
    if (record == null || record.getEntries().isEmpty()) {
        System.out.println("No clinical entries found for this patient.");
        return;
    }
    System.out.println("Clinical record " + record.getRecordId());
    for (ClinicalEntry entry : record.getEntries()) {
        System.out.println("-------------------------");
        System.out.println("Timestamp: " + entry.getTimestamp());
        System.out.println("Observations: " + entry.getObservations());
        System.out.println("Diagnosis: " + entry.getDiagnosis());
        System.out.println("Treatment: " + entry.getTreatment());
        System.out.println("Follow-up required: " + entry.isFollowUpRequired());
    }
}

private static void viewReferrals(AppointmentController controller) {
    List<Referral> referrals = controller.getReferrals();
    if (referrals.isEmpty()) {
        System.out.println("No referrals found.");
        return;
    }
    for (Referral referral : referrals) {
        System.out.println("-------------------------");
        System.out.println("Referral ID: " + referral.getReferralId());
        System.out.println("Patient: " + (referral.getPatient() == null
                ? "Not specified" : referral.getPatient().getFullName()));
        System.out.println("Referring professional: "
                + referral.getReferringProfessional().getFullName());
        System.out.println("Requested type: " + referral.getReferralType());
        System.out.println("Clinical reason: " + referral.getClinicalReason());
        System.out.println("Priority: " + referral.getPriority());
        System.out.println("Issued: " + referral.getIssueDate());
        System.out.println("Status: " + referral.getStatus());
    }
}

private static void addToWaitingList(Scanner input,
        WaitingListController controller, ClinicDataStore store) {
    System.out.print("Patient ID: ");
    long patientId = Long.parseLong(input.nextLine().trim());
    Patient patient = store.findPatient(patientId);
    if (patient == null) {
        System.out.print("First name: ");
        String first = input.nextLine().trim();
        System.out.print("Last name: ");
        String last = input.nextLine().trim();
        System.out.print("Date of birth (YYYY-MM-DD, or blank): ");
        String dob = input.nextLine().trim();
        System.out.print("Phone: ");
        String phone = input.nextLine().trim();
        System.out.print("RAMQ number (or blank): ");
        String ramq = input.nextLine().trim();
        patient = new Patient(patientId, first, last,
                dob.isEmpty() ? null : LocalDate.parse(dob), phone, ramq);
        store.addPatient(patient);
    }

    System.out.print("Requested professional ID (blank for any): ");
    String professionalText = input.nextLine().trim();
    HealthcareProfessional professional = null;
    if (!professionalText.isEmpty()) {
        professional = store.findHealthcareProfessional(
                Long.parseLong(professionalText));
        if (professional == null) {
            throw new IllegalArgumentException("Professional not found.");
        }
    }
    System.out.print("Requested specialty (blank for any): ");
    String specialty = input.nextLine().trim();
    LocalDate from = readOptionalDate(input,
            "Requested from date (YYYY-MM-DD, blank for any): ");
    LocalDate to = readOptionalDate(input,
            "Requested to date (YYYY-MM-DD, blank for any): ");
    System.out.print("Priority (1 is highest): ");
    int priority = Integer.parseInt(input.nextLine().trim());

    WaitingListEntry entry = controller.addRequest(patientId, professional,
            specialty, from, to, priority);
    System.out.println("Added waiting-list entry " + entry.getEntryId() + ".");
}

private static void viewWaitingList(WaitingListController controller) {
    List<WaitingListEntry> entries = controller.getEntries();
    if (entries.isEmpty()) {
        System.out.println("Waiting list is empty.");
        return;
    }
    printWaitingListEntries(entries);
}

private static void printWaitingListEntries(List<WaitingListEntry> entries) {
    for (WaitingListEntry entry : entries) {
        System.out.printf("%d | priority %d | %s | %s",
                entry.getEntryId(), entry.getPriority(),
                entry.getPatient().getFullName(), entry.getStatus());
        if (entry.getRequestedProfessional() != null) {
            System.out.print(" | professional: "
                    + entry.getRequestedProfessional().getFullName());
        }
        if (entry.getRequestedSpecialty() != null
                && !entry.getRequestedSpecialty().isBlank()) {
            System.out.print(" | specialty: " + entry.getRequestedSpecialty());
        }
        System.out.printf(" | dates: %s to %s",
                entry.getRequestedFrom() == null ? "any" : entry.getRequestedFrom(),
                entry.getRequestedTo() == null ? "any" : entry.getRequestedTo());
        if (entry.getOfferedSlot() != null) {
            System.out.print(" | offered slot: " + entry.getOfferedSlot().getSlotId());
        }
        System.out.println();
    }
}

private static void acceptWaitingListOffer(Scanner input,
        WaitingListController waitingList, AppointmentController appointments) {
    List<WaitingListEntry> offeredEntries = waitingList.getEntries().stream()
            .filter(entry -> entry.getStatus() == WaitingListStatus.OFFERED)
            .toList();
    if (offeredEntries.isEmpty()) {
        System.out.println("No offered slots to accept. Cancel an appointment "
                + "whose professional, specialty, and date match a waiting-list request.");
        return;
    }
    printWaitingListEntries(offeredEntries);
    System.out.print("Entry ID to accept: ");
    Long id = Long.parseLong(input.nextLine().trim());
    Appointment appointment = waitingList.acceptOffer(id, appointments);
    System.out.println("Offer accepted; appointment "
            + appointment.getAppointmentId() + " booked.");
}

private static void declineWaitingListOffer(Scanner input,
        WaitingListController waitingList) {
    viewWaitingList(waitingList);
    System.out.print("Entry ID to decline: ");
    waitingList.declineOffer(Long.parseLong(input.nextLine().trim()));
    System.out.println("Offer declined; entry returned to WAITING.");
}

private static void removeFromWaitingList(Scanner input,
        WaitingListController waitingList) {
    viewWaitingList(waitingList);
    System.out.print("Entry ID to remove: ");
    waitingList.remove(Long.parseLong(input.nextLine().trim()));
    System.out.println("Entry removed from the waiting list.");
}

private static void changeWaitingListPriority(Scanner input,
        WaitingListController waitingList) {
    viewWaitingList(waitingList);
    System.out.print("Entry ID: ");
    Long id = Long.parseLong(input.nextLine().trim());
    System.out.print("New priority (1 is highest): ");
    waitingList.changePriority(id, Integer.parseInt(input.nextLine().trim()));
    System.out.println("Waiting-list priority updated.");
}

private static void defineServiceType(Scanner input, ClinicDataStore store) {
    System.out.print("Service code: ");
    String code = input.nextLine().trim();
    System.out.print("Service name: ");
    String name = input.nextLine().trim();
    System.out.print("Does this service require a referral? (y/n): ");
    boolean requiresReferral = input.nextLine().trim().equalsIgnoreCase("y");
    ServiceType serviceType = new ServiceType(code, name, requiresReferral);

    System.out.print("Number of resource requirements: ");
    int requirementCount = Integer.parseInt(input.nextLine().trim());
    if (requirementCount < 0) {
        throw new IllegalArgumentException("Requirement count cannot be negative.");
    }
    for (int i = 0; i < requirementCount; i++) {
        System.out.println("Resource requirement " + (i + 1) + ":");
        System.out.print("Resource name (Nurse/Assistant are predefined staff roles): ");
        String resourceName = input.nextLine().trim();
        System.out.print("Resource type (ROOM, EQUIPMENT, STAFF_ROLE): ");
        ResourceType type = ResourceType.valueOf(input.nextLine().trim().toUpperCase());
        System.out.print("Quantity: ");
        int quantity = Integer.parseInt(input.nextLine().trim());
        serviceType.addResourceRequirement(new Resource(resourceName, type), quantity);
    }
    store.addServiceType(serviceType);
    System.out.println("Service type " + code + " added.");
}

private static void updateReferralStatus(
        Scanner input, AppointmentController controller) {
    if (controller.getReferrals().isEmpty()) {
        System.out.println("No referrals found.");
        return;
    }
    viewReferrals(controller);
    System.out.print("Referral ID: ");
    Long referralId = Long.parseLong(input.nextLine().trim());
    System.out.print("New status (ACTIVE, USED, CANCELLED, EXPIRED): ");
    controller.updateReferralStatus(referralId, input.nextLine().trim());
    System.out.println("Referral status updated.");
}



}
