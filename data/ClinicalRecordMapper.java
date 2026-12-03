package data;

import AppointmentAndAvailability.ClinicalEntry;
import AppointmentAndAvailability.ClinicalRecord;

import java.sql.Connection;
import java.sql.SQLException;

/** Maps ClinicalRecord to clinical_record. Dependent Mapping: its entries are saved with it. */
public class ClinicalRecordMapper extends AbstractMapper<ClinicalRecord> {

    private final PatientMapper patients;

    public ClinicalRecordMapper(PatientMapper patients) {
        this.patients = patients;
    }

    @Override
    public void save(Connection c, ClinicalRecord record)
            throws SQLException {

        Long id = record.getRecordId();

        execute(c,
                "INSERT INTO clinical_record(record_id, patient_id)"
                + " VALUES (?,?) ON CONFLICT(record_id) DO NOTHING",
                id, record.getPatient().getPatientId());

        execute(c, "DELETE FROM clinical_entry WHERE record_id = ?", id);

        for (ClinicalEntry entry : record.getEntries()) {
            execute(c,
                    "INSERT INTO clinical_entry(record_id, observations,"
                    + " diagnosis, treatment, follow_up_required,"
                    + " entry_timestamp) VALUES (?,?,?,?,?,?)",
                    id, entry.getObservations(), entry.getDiagnosis(),
                    entry.getTreatment(), entry.isFollowUpRequired(),
                    text(entry.getTimestamp()));
        }

        identityMap.put(id, record);
    }

    @Override
    protected ClinicalRecord load(Connection c, Long id) throws SQLException {

        Long patientId = queryOne(c,
                "SELECT patient_id FROM clinical_record WHERE record_id = ?",
                rs -> rs.getLong(1), id);

        if (patientId == null) {
            return null;
        }

        ClinicalRecord record =
                new ClinicalRecord(id, patients.find(c, patientId));

        for (Object[] e : queryList(c,
                "SELECT observations, diagnosis, treatment,"
                + " follow_up_required, entry_timestamp FROM clinical_entry"
                + " WHERE record_id = ? ORDER BY entry_id",
                rs -> new Object[] {
                        rs.getString(1), rs.getString(2), rs.getString(3),
                        rs.getInt(4), rs.getString(5) },
                id)) {

            record.addEntry(new ClinicalEntry(
                    (String) e[0], (String) e[1], (String) e[2],
                    ((Integer) e[3]) == 1, time((String) e[4])));
        }

        return record;
    }

    @Override
    protected String allIdsSql() {
        return "SELECT record_id FROM clinical_record ORDER BY record_id";
    }
}
