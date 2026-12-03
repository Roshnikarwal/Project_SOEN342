package data;

import AppointmentAndAvailability.HealthcareProfessional;
import AppointmentAndAvailability.Patient;
import AppointmentAndAvailability.Referral;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

/** Maps Referral to referral (the requested specialty is a row of specialty). */
public class ReferralMapper extends AbstractMapper<Referral> {

    private final HealthcareProfessionalMapper professionals;
    private final PatientMapper patients;

    public ReferralMapper(HealthcareProfessionalMapper professionals,
                          PatientMapper patients) {
        this.professionals = professionals;
        this.patients = patients;
    }

    @Override
    public void save(Connection c, Referral referral) throws SQLException {

        String specialty = referral.getRequestedSpecialty();

        Long specialtyId = specialty == null || specialty.isBlank()
                ? null : specialtyId(c, specialty);

        HealthcareProfessional requested = referral.getRequestedProfessional();
        Patient patient = referral.getPatient();

        execute(c,
                "INSERT INTO referral(referral_id, patient_id, referring_id,"
                + " requested_specialty_id, requested_professional_id,"
                + " clinical_reason, priority, status, issue_date)"
                + " VALUES (?,?,?,?,?,?,?,?,?)"
                + " ON CONFLICT(referral_id) DO UPDATE SET"
                + " patient_id = excluded.patient_id,"
                + " referring_id = excluded.referring_id,"
                + " requested_specialty_id = excluded.requested_specialty_id,"
                + " requested_professional_id ="
                + "   excluded.requested_professional_id,"
                + " clinical_reason = excluded.clinical_reason,"
                + " priority = excluded.priority,"
                + " status = excluded.status,"
                + " issue_date = excluded.issue_date",
                referral.getReferralId(),
                patient == null ? null : patient.getPatientId(),
                referral.getReferringProfessional().getProfessionalId(),
                specialtyId,
                requested == null ? null : requested.getProfessionalId(),
                referral.getClinicalReason(),
                referral.getPriority(),
                referral.getStatus(),
                referral.getIssueDate());

        identityMap.put(referral.getReferralId(), referral);
    }

    @Override
    protected Referral load(Connection c, Long id) throws SQLException {

        Object[] row = queryOne(c,
                "SELECT r.patient_id, r.referring_id, s.name,"
                + " r.requested_professional_id, r.clinical_reason,"
                + " r.priority, r.issue_date, r.status"
                + " FROM referral r"
                + " LEFT JOIN specialty s"
                + "   ON s.specialty_id = r.requested_specialty_id"
                + " WHERE r.referral_id = ?",
                rs -> new Object[] {
                        nullableLong(rs, 1), rs.getLong(2), rs.getString(3),
                        nullableLong(rs, 4), rs.getString(5), rs.getInt(6),
                        rs.getString(7), rs.getString(8) },
                id);

        if (row == null) {
            return null;
        }

        Long patientId = (Long) row[0];
        Long requestedId = (Long) row[3];

        return new Referral(
                id,
                patientId == null ? null : patients.find(c, patientId),
                professionals.find(c, (Long) row[1]),
                (String) row[2],
                requestedId == null ? null : professionals.find(c, requestedId),
                (String) row[4],
                (Integer) row[5],
                LocalDate.parse((String) row[6]),
                (String) row[7]);
    }

    @Override
    protected String allIdsSql() {
        return "SELECT referral_id FROM referral ORDER BY referral_id";
    }
}
