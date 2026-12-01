package data;

import AppointmentAndAvailability.AvailabilitySlot;
import AppointmentAndAvailability.WaitingListEntry;
import AppointmentAndAvailability.WaitingListStatus;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;

/** Maps WaitingListEntry to waiting_list_entry. */
public class WaitingListEntryMapper extends AbstractMapper<WaitingListEntry> {

    private final PatientMapper patients;
    private final AvailabilitySlotMapper slots;

    public WaitingListEntryMapper(
            PatientMapper patients, AvailabilitySlotMapper slots) {
        this.patients = patients;
        this.slots = slots;
    }

    @Override
    public void save(Connection c, WaitingListEntry entry)
            throws SQLException {

        AvailabilitySlot offered = entry.getOfferedSlot();

        execute(c,
                "INSERT INTO waiting_list_entry(entry_id, patient_id,"
                + " offered_slot_id, requested_from, requested_to, priority,"
                + " status, created_at) VALUES (?,?,?,?,?,?,?,?)"
                + " ON CONFLICT(entry_id) DO UPDATE SET"
                + " offered_slot_id = excluded.offered_slot_id,"
                + " priority = excluded.priority,"
                + " status = excluded.status",
                entry.getEntryId(), entry.getPatient().getPatientId(),
                offered == null ? null : offered.getSlotId(),
                entry.getRequestedFrom(), entry.getRequestedTo(),
                entry.getPriority(), entry.getStatus().name(),
                text(java.time.LocalDateTime.now()));

        identityMap.put(entry.getEntryId(), entry);
    }

    @Override
    protected WaitingListEntry load(Connection c, Long id)
            throws SQLException {

        Object[] row = queryOne(c,
                "SELECT patient_id, offered_slot_id, requested_from,"
                + " requested_to, priority, status"
                + " FROM waiting_list_entry WHERE entry_id = ?",
                rs -> new Object[] {
                        rs.getLong(1), nullableLong(rs, 2), rs.getString(3),
                        rs.getString(4), rs.getInt(5), rs.getString(6) },
                id);

        if (row == null) {
            return null;
        }

        Long slotId = (Long) row[1];

        return WaitingListEntry.restore(
                id,
                patients.find(c, (Long) row[0]),
                (Integer) row[4],
                row[2] == null ? null : LocalDate.parse((String) row[2]),
                row[3] == null ? null : LocalDate.parse((String) row[3]),
                WaitingListStatus.valueOf((String) row[5]),
                slotId == null ? null : slots.find(c, slotId));
    }

    @Override
    protected String allIdsSql() {
        return "SELECT entry_id FROM waiting_list_entry ORDER BY entry_id";
    }
}
