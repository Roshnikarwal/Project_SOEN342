
package CalendarExport;

import AppointmentAndAvailability.Appointment;
import AppointmentAndAvailability.AppointmentController;

import java.io.IOException;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Predicate;

public class CalendarExportController {

    private final AppointmentController appointmentController;
    private final CalendarExportGateway gateway;

    public CalendarExportController(
            AppointmentController appointmentController,
            CalendarExportGateway gateway) {

        this.appointmentController = appointmentController;
        this.gateway = gateway;
    }

    // Export appointments for a healthcare professional
    public int exportByProfessional(
            Long professionalId,
            LocalDate startDate,
            String filePath) throws IOException {

        if (professionalId == null) {
            throw new IllegalArgumentException(
                    "Professional ID is required.");
        }

        return exportAppointments(
                appointment -> appointment.getProfessional()
                        .getProfessionalId()
                        .equals(professionalId),
                startDate,
                filePath);
    }

    // Export appointments for a patient
    public int exportByPatient(
            Long patientId,
            LocalDate startDate,
            String filePath) throws IOException {

        if (patientId == null) {
            throw new IllegalArgumentException(
                    "Patient ID is required.");
        }

        return exportAppointments(
                appointment -> appointment.getPatient()
                        .getPatientId()
                        .equals(patientId),
                startDate,
                filePath);
    }

    public int exportByReferralType(
        String referralType,
        LocalDate startDate,
        String filePath) throws IOException {

    if (referralType == null || referralType.isBlank()) {
        throw new IllegalArgumentException(
                "Referral type is required.");
    }

    return exportAppointments(
            appointment ->
                    appointment.getReferral() != null
                    && referralType.trim().equalsIgnoreCase(
                            appointment.getReferral()
                                    .getReferralType()),
            startDate,
            filePath);
}

    // Shared filtering and export functionality
    private int exportAppointments(
            Predicate<Appointment> filter,
            LocalDate startDate,
            String filePath) throws IOException {

        LocalDate effectiveStartDate =
                startDate == null
                        ? LocalDate.now(ZoneId.of("America/Toronto"))
                        : startDate;

        List<CalendarEvent> events = new ArrayList<>();

        for (Appointment appointment :
                appointmentController.getAppointments()) {

            // Exclude cancelled and unconfirmed appointments
            if ("CANCELLED".equals(appointment.getStatus())
                    || "PENDING".equals(appointment.getStatus())) {
                continue;
            }

            // Exclude appointments before the selected date
            if (appointment.getSlot().getStartTime()
                    .toLocalDate()
                    .isBefore(effectiveStartDate)) {
                continue;
            }

            // Apply professional or patient filter
            if (!filter.test(appointment)) {
                continue;
            }

            // Only export non-confidential information
            CalendarEvent event = new CalendarEvent(
                    "appointment-"
                            + appointment.getAppointmentId()
                            + "@clinic.local",

                    "Clinic appointment",

                    appointment.getSlot().getStartTime(),

                    appointment.getSlot().getEndTime()
            );

            events.add(event);
        }

        gateway.export(events, filePath);

        return events.size();
    }
}
