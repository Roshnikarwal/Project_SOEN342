package AppointmentAndAvailability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A patient's longitudinal collection of clinical entries. */
public class ClinicalRecord {
    private final Long recordId;
    private final Patient patient;
    private final List<ClinicalEntry> entries = new ArrayList<>();

    public ClinicalRecord(Long recordId, Patient patient) {
        if (recordId == null || patient == null) {
            throw new IllegalArgumentException("Clinical record ID and patient are required.");
        }
        this.recordId = recordId;
        this.patient = patient;
    }

    public Long getRecordId() { return recordId; }
    public Patient getPatient() { return patient; }
    public List<ClinicalEntry> getEntries() {
        return Collections.unmodifiableList(new ArrayList<>(entries));
    }

    public void addEntry(ClinicalEntry entry) {
        if (entry == null) throw new IllegalArgumentException("Clinical entry is required.");
        entries.add(entry);
    }
}
