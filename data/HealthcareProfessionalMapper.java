package data;

import AppointmentAndAvailability.HealthcareProfessional;
import AppointmentAndAvailability.ReferringProfessional;
import AppointmentAndAvailability.Schedule;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalTime;

/**
 * Maps HealthcareProfessional and ReferringProfessional.
 * Class Table Inheritance: every professional has a row in
 * referring_professional (name, licence); a healthcare professional also has
 * a row in healthcare_professional (title, specialty, schedules).
 */
public class HealthcareProfessionalMapper
        extends AbstractMapper<HealthcareProfessional> {

    @Override
    public void save(Connection c, HealthcareProfessional p)
            throws SQLException {

        Long id = p.getProfessionalId();
        boolean referringOnly = p instanceof ReferringProfessional;

        String license = null;
        boolean external = false;

        if (referringOnly) {
            license = ((ReferringProfessional) p).getLicenseNumber();
            external = ((ReferringProfessional) p).isExternal();
        }

        execute(c,
                "INSERT INTO referring_professional(referring_id, first_name,"
                + " last_name, license_number, is_external) VALUES (?,?,?,?,?)"
                + " ON CONFLICT(referring_id) DO UPDATE SET"
                + " first_name = excluded.first_name,"
                + " last_name = excluded.last_name,"
                + " license_number = excluded.license_number,"
                + " is_external = excluded.is_external",
                id, p.getFirstName(), p.getLastName(), license, external);

        if (!referringOnly) {

            execute(c,
                    "INSERT INTO healthcare_professional(professional_id, role)"
                    + " VALUES (?,?)"
                    + " ON CONFLICT(professional_id) DO UPDATE SET"
                    + " role = excluded.role",
                    id, p.getTitle() == null ? "" : p.getTitle());

            execute(c,
                    "DELETE FROM professional_specialty"
                    + " WHERE professional_id = ?", id);

            String specialty = p.getSpecialty();

            if (specialty != null && !specialty.isBlank()) {
                execute(c,
                        "INSERT INTO professional_specialty(professional_id,"
                        + " specialty_id) VALUES (?,?)",
                        id, specialtyId(c, specialty.trim()));
            }

            // Dependent Mapping: the schedules are saved with their professional
            execute(c, "DELETE FROM schedule WHERE professional_id = ?", id);

            for (Schedule schedule : p.getSchedules()) {
                execute(c,
                        "INSERT INTO schedule(professional_id, day_of_week,"
                        + " start_time, end_time) VALUES (?,?,?,?)",
                        id, schedule.getDayOfWeek(),
                        schedule.getStartTime(), schedule.getEndTime());
            }
        }

        identityMap.put(id, p);
    }

    @Override
    protected HealthcareProfessional load(Connection c, Long id)
            throws SQLException {

        Object[] row = queryOne(c,
                "SELECT r.first_name, r.last_name, r.license_number,"
                + " r.is_external, h.role"
                + " FROM referring_professional r"
                + " LEFT JOIN healthcare_professional h"
                + "   ON h.professional_id = r.referring_id"
                + " WHERE r.referring_id = ?",
                rs -> new Object[] {
                        rs.getString(1), rs.getString(2), rs.getString(3),
                        rs.getInt(4), rs.getString(5) },
                id);

        if (row == null) {
            return null;
        }

        if (row[4] == null) {
            return new ReferringProfessional(
                    id, (String) row[0], (String) row[1], (String) row[2],
                    ((Integer) row[3]) == 1);
        }

        String specialty = queryOne(c,
                "SELECT s.name FROM professional_specialty ps"
                + " JOIN specialty s ON s.specialty_id = ps.specialty_id"
                + " WHERE ps.professional_id = ?",
                rs -> rs.getString(1), id);

        HealthcareProfessional professional = new HealthcareProfessional(
                id, (String) row[0], (String) row[1], (String) row[4],
                specialty);

        for (String[] s : queryList(c,
                "SELECT day_of_week, start_time, end_time FROM schedule"
                + " WHERE professional_id = ? ORDER BY schedule_id",
                rs -> new String[] {
                        rs.getString(1), rs.getString(2), rs.getString(3) },
                id)) {

            professional.updateSchedule(new Schedule(
                    s[0], LocalTime.parse(s[1]), LocalTime.parse(s[2])));
        }

        return professional;
    }

    @Override
    protected String allIdsSql() {
        return "SELECT referring_id FROM referring_professional"
                + " ORDER BY referring_id";
    }
}
