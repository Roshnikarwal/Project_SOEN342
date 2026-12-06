package data;

import AppointmentAndAvailability.AvailabilitySlot;
import AppointmentAndAvailability.HealthcareProfessional;
import AppointmentAndAvailability.WaitingListEntry;
import AppointmentAndAvailability.WaitingListStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

/** Maps waiting-list requests, matching criteria, offers, and status. */
public class WaitingListEntryMapper extends AbstractMapper<WaitingListEntry> {

    private final PatientMapper patients;
    private final HealthcareProfessionalMapper professionals;
    private final AvailabilitySlotMapper slots;

    public WaitingListEntryMapper(PatientMapper patients,
            HealthcareProfessionalMapper professionals, AvailabilitySlotMapper slots) {
        this.patients = patients;
        this.professionals = professionals;
        this.slots = slots;
    }

    @Override
    public void save(Connection c, WaitingListEntry entry) throws SQLException {
        AvailabilitySlot offered = entry.getOfferedSlot();
        HealthcareProfessional requested = entry.getRequestedProfessional();
        String specialty = entry.getRequestedSpecialty();
        Long specialtyId = specialty == null || specialty.isBlank()
                ? null : ensureSpecialtyId(c, specialty);

        execute(c,
                "INSERT INTO waiting_list_entry(entry_id, patient_id,"
                + " professional_id, specialty_id, offered_slot_id,"
                + " requested_from, requested_to, priority, status, created_at)"
                + " VALUES (?,?,?,?,?,?,?,?,?,?)"
                + " ON CONFLICT(entry_id) DO UPDATE SET"
                + " professional_id = excluded.professional_id,"
                + " specialty_id = excluded.specialty_id,"
                + " offered_slot_id = excluded.offered_slot_id,"
                + " requested_from = excluded.requested_from,"
                + " requested_to = excluded.requested_to,"
                + " priority = excluded.priority, status = excluded.status",
                entry.getEntryId(), entry.getPatient().getPatientId(),
                requested == null ? null : requested.getProfessionalId(),
                specialtyId, offered == null ? null : offered.getSlotId(),
                entry.getRequestedFrom(), entry.getRequestedTo(),
                entry.getPriority(), entry.getStatus().name(),
                text(java.time.LocalDateTime.now()));
        identityMap.put(entry.getEntryId(), entry);
    }

    @Override
    protected WaitingListEntry load(Connection c, Long id) throws SQLException {
        Object[] row = queryOne(c,
                "SELECT w.patient_id, w.professional_id, s.name, w.offered_slot_id,"
                + " w.requested_from, w.requested_to, w.priority, w.status"
                + " FROM waiting_list_entry w LEFT JOIN specialty s"
                + " ON s.specialty_id = w.specialty_id WHERE w.entry_id = ?",
                rs -> new Object[] {
                        rs.getLong(1), nullableLong(rs, 2), rs.getString(3),
                        nullableLong(rs, 4), rs.getString(5), rs.getString(6),
                        rs.getInt(7), rs.getString(8) }, id);
        if (row == null) return null;

        Long professionalId = (Long) row[1];
        Long slotId = (Long) row[3];
        return WaitingListEntry.restore(id,
                patients.find(c, (Long) row[0]),
                professionalId == null ? null : professionals.find(c, professionalId),
                (String) row[2], (Integer) row[6],
                row[4] == null ? null : LocalDate.parse((String) row[4]),
                row[5] == null ? null : LocalDate.parse((String) row[5]),
                WaitingListStatus.valueOf((String) row[7]),
                slotId == null ? null : slots.find(c, slotId));
    }

    private Long ensureSpecialtyId(Connection c, String name) throws SQLException {
        Long id = queryOne(c,
                "SELECT specialty_id FROM specialty WHERE name = ? COLLATE NOCASE",
                rs -> rs.getLong(1), name.trim());
        if (id == null) {
            execute(c, "INSERT INTO specialty(name) VALUES (?)", name.trim());
            id = queryOne(c, "SELECT last_insert_rowid()", rs -> rs.getLong(1));
        }
        return id;
    }

    @Override
    protected String allIdsSql() {
        return "SELECT entry_id FROM waiting_list_entry ORDER BY entry_id";
    }
}
