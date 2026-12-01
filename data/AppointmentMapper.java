package data;

import AppointmentAndAvailability.Appointment;
import AppointmentAndAvailability.AppointmentStatus;
import AppointmentAndAvailability.AvailabilitySlot;
import AppointmentAndAvailability.Consultation;
import AppointmentAndAvailability.Referral;
import AppointmentAndAvailability.ResourceAllocation;
import AppointmentAndAvailability.ServiceType;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Maps Appointment to appointment (Foreign Key Mapping to patient,
 * professional, slot, referral and service type). Dependent Mapping: the
 * resource allocations and the consultation are saved with their appointment.
 * The database trigger no_resource_double_booking rejects an allocation that
 * overlaps another active allocation of the same resource.
 */
public class AppointmentMapper extends AbstractMapper<Appointment> {

    private final PatientMapper patients;
    private final HealthcareProfessionalMapper professionals;
    private final AvailabilitySlotMapper slots;
    private final ReferralMapper referrals;
    private final ServiceTypeMapper serviceTypes;
    private final ResourceMapper resources;

    public AppointmentMapper(
            PatientMapper patients,
            HealthcareProfessionalMapper professionals,
            AvailabilitySlotMapper slots,
            ReferralMapper referrals,
            ServiceTypeMapper serviceTypes,
            ResourceMapper resources) {

        this.patients = patients;
        this.professionals = professionals;
        this.slots = slots;
        this.referrals = referrals;
        this.serviceTypes = serviceTypes;
        this.resources = resources;
    }

    @Override
    public void save(Connection c, Appointment appointment)
            throws SQLException {

        Long id = appointment.getAppointmentId();
        Referral referral = appointment.getReferral();
        ServiceType serviceType = appointment.getServiceType();
        AvailabilitySlot slot = appointment.getSlot();

        if (referral != null) {
            referrals.save(c, referral);
        }

        execute(c,
                "INSERT INTO appointment(appointment_id, patient_id,"
                + " professional_id, service_type_id, slot_id, referral_id,"
                + " start_time, duration_minutes, status, arrival_time,"
                + " additional_notes) VALUES (?,?,?,?,?,?,?,?,?,?,?)"
                + " ON CONFLICT(appointment_id) DO UPDATE SET"
                + " service_type_id = excluded.service_type_id,"
                + " referral_id = excluded.referral_id,"
                + " status = excluded.status,"
                + " arrival_time = excluded.arrival_time,"
                + " additional_notes = excluded.additional_notes",
                id,
                appointment.getPatient().getPatientId(),
                appointment.getProfessional().getProfessionalId(),
                serviceType == null ? null : serviceTypes.idOf(c, serviceType),
                slot.getSlotId(),
                referral == null ? null : referral.getReferralId(),
                text(slot.getStartTime()),
                (int) Duration.between(
                        slot.getStartTime(), slot.getEndTime()).toMinutes(),
                appointment.getStatus(),
                appointment.getArrivalTime() == null
                        ? null : text(appointment.getArrivalTime()),
                appointment.getAdditionalNotes());

        // Allocations are written once, when the appointment is first saved
        Integer saved = queryOne(c,
                "SELECT COUNT(*) FROM appointment_resource_allocation"
                + " WHERE appointment_id = ?", rs -> rs.getInt(1), id);

        if (saved != null && saved == 0) {
            for (ResourceAllocation allocation
                    : appointment.getResourceAllocations()) {
                execute(c,
                        "INSERT INTO appointment_resource_allocation("
                        + "appointment_id, resource_id, start_time, end_time)"
                        + " VALUES (?,?,?,?)",
                        id, resources.idOf(c, allocation.getResource()),
                        text(allocation.getStartTime()),
                        text(allocation.getEndTime()));
            }
        }

        Consultation consultation = appointment.getConsultation();

        if (consultation != null) {
            execute(c,
                    "INSERT INTO consultation(appointment_id, start_time,"
                    + " end_time) VALUES (?,?,?)"
                    + " ON CONFLICT(appointment_id) DO UPDATE SET"
                    + " start_time = excluded.start_time,"
                    + " end_time = excluded.end_time",
                    id, text(consultation.getStartTime()),
                    text(consultation.getEndTime()));
        }

        identityMap.put(id, appointment);
    }

    @Override
    protected Appointment load(Connection c, Long id) throws SQLException {

        Object[] row = queryOne(c,
                "SELECT patient_id, professional_id, slot_id, referral_id,"
                + " service_type_id, status, arrival_time, additional_notes"
                + " FROM appointment WHERE appointment_id = ?",
                rs -> new Object[] {
                        rs.getLong(1), rs.getLong(2), rs.getLong(3),
                        nullableLong(rs, 4), nullableLong(rs, 5),
                        rs.getString(6), rs.getString(7), rs.getString(8) },
                id);

        if (row == null) {
            return null;
        }

        Long referralId = (Long) row[3];
        Long serviceTypeId = (Long) row[4];

        String[] consultationRow = queryOne(c,
                "SELECT start_time, end_time FROM consultation"
                + " WHERE appointment_id = ?",
                rs -> new String[] { rs.getString(1), rs.getString(2) }, id);

        Consultation consultation = consultationRow == null
                ? null
                : new Consultation(
                        time(consultationRow[0]), time(consultationRow[1]));

        Appointment appointment = Appointment.restore(
                id,
                patients.find(c, (Long) row[0]),
                professionals.find(c, (Long) row[1]),
                slots.find(c, (Long) row[2]),
                AppointmentStatus.valueOf((String) row[5]),
                (String) row[7],
                referralId == null ? null : referrals.find(c, referralId),
                row[6] == null ? null : time((String) row[6]),
                consultation,
                serviceTypeId == null
                        ? null : serviceTypes.find(c, serviceTypeId));

        for (Object[] a : queryList(c,
                "SELECT resource_id, start_time, end_time"
                + " FROM appointment_resource_allocation"
                + " WHERE appointment_id = ? ORDER BY allocation_id",
                rs -> new Object[] {
                        rs.getLong(1), rs.getString(2), rs.getString(3) },
                id)) {

            appointment.addResourceAllocation(new ResourceAllocation(
                    resources.find(c, (Long) a[0]),
                    time((String) a[1]), time((String) a[2])));
        }

        return appointment;
    }

    @Override
    protected String allIdsSql() {
        return "SELECT appointment_id FROM appointment ORDER BY appointment_id";
    }
}
