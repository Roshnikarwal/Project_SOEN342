package data;

import AppointmentAndAvailability.AvailabilitySlot;
import AppointmentAndAvailability.AvailabilityStatus;

import java.sql.Connection;
import java.sql.SQLException;

/** Maps AvailabilitySlot to availability_slot (Foreign Key Mapping to its professional). */
public class AvailabilitySlotMapper extends AbstractMapper<AvailabilitySlot> {

    private final HealthcareProfessionalMapper professionals;

    public AvailabilitySlotMapper(HealthcareProfessionalMapper professionals) {
        this.professionals = professionals;
    }

    @Override
    public void save(Connection c, AvailabilitySlot slot)
            throws SQLException {

        execute(c,
                "INSERT INTO availability_slot(slot_id, professional_id,"
                + " start_time, end_time, status) VALUES (?,?,?,?,?)"
                + " ON CONFLICT(slot_id) DO UPDATE SET"
                + " professional_id = excluded.professional_id,"
                + " start_time = excluded.start_time,"
                + " end_time = excluded.end_time,"
                + " status = excluded.status",
                slot.getSlotId(), slot.getProfessional().getProfessionalId(),
                text(slot.getStartTime()), text(slot.getEndTime()),
                slot.getStatus().name());

        identityMap.put(slot.getSlotId(), slot);
    }

    @Override
    protected AvailabilitySlot load(Connection c, Long id)
            throws SQLException {

        Object[] row = queryOne(c,
                "SELECT professional_id, start_time, end_time, status"
                + " FROM availability_slot WHERE slot_id = ?",
                rs -> new Object[] {
                        rs.getLong(1), rs.getString(2), rs.getString(3),
                        rs.getString(4) },
                id);

        if (row == null) {
            return null;
        }

        AvailabilitySlot slot = new AvailabilitySlot(
                id,
                professionals.find(c, (Long) row[0]),
                time((String) row[1]),
                time((String) row[2]));

        if (AvailabilityStatus.BOOKED.name().equals(row[3])) {
            slot.markBooked();
        }

        return slot;
    }

    @Override
    protected String allIdsSql() {
        return "SELECT slot_id FROM availability_slot ORDER BY slot_id";
    }
}
