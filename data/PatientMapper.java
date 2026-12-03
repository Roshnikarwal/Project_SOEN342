package data;

import AppointmentAndAvailability.Patient;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

/** Maps Patient to the patient table (the RAMQ number is an insurance_policy row). */
public class PatientMapper extends AbstractMapper<Patient> {

    @Override
    public void save(Connection c, Patient patient) throws SQLException {

        execute(c,
                "INSERT INTO patient(patient_id, first_name, last_name,"
                + " date_of_birth, phone) VALUES (?,?,?,?,?)"
                + " ON CONFLICT(patient_id) DO UPDATE SET"
                + " first_name = excluded.first_name,"
                + " last_name = excluded.last_name,"
                + " date_of_birth = excluded.date_of_birth,"
                + " phone = excluded.phone",
                patient.getPatientId(), patient.getFirstName(),
                patient.getLastName(), patient.getDateOfBirth(),
                patient.getPhone());

        execute(c,
                "DELETE FROM insurance_policy"
                + " WHERE patient_id = ? AND type = 'RAMQ'",
                patient.getPatientId());

        String ramq = patient.getRamqNumber();

        if (ramq != null && !ramq.isBlank()) {
            execute(c,
                    "INSERT INTO insurance_policy(patient_id, number, type)"
                    + " VALUES (?,?, 'RAMQ')",
                    patient.getPatientId(), ramq);
        }

        identityMap.put(patient.getPatientId(), patient);
    }

    @Override
    protected Patient load(Connection c, Long id) throws SQLException {

        String[] row = queryOne(c,
                "SELECT first_name, last_name, date_of_birth, phone"
                + " FROM patient WHERE patient_id = ?",
                rs -> new String[] {
                        rs.getString(1), rs.getString(2),
                        rs.getString(3), rs.getString(4) },
                id);

        if (row == null) {
            return null;
        }

        String ramq = queryOne(c,
                "SELECT number FROM insurance_policy"
                + " WHERE patient_id = ? AND type = 'RAMQ'",
                rs -> rs.getString(1), id);

        return new Patient(
                id, row[0], row[1],
                row[2] == null ? null : LocalDate.parse(row[2]),
                row[3], ramq);
    }

    @Override
    protected String allIdsSql() {
        return "SELECT patient_id FROM patient ORDER BY patient_id";
    }
}
