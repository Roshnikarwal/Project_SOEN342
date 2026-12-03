package data;

import AppointmentAndAvailability.Resource;
import AppointmentAndAvailability.ResourceType;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;

/**
 * Maps Resource to the resource table. A Resource object has no id of its
 * own (it is identified by name and type), so the mapper keeps the database
 * id of every resource it has seen.
 */
public class ResourceMapper extends AbstractMapper<Resource> {

    private final Map<Resource, Long> ids = new HashMap<>();

    /** Returns the database id of the resource, inserting the row when needed. */
    public Long idOf(Connection c, Resource resource) throws SQLException {

        Long id = ids.get(resource);

        if (id != null) {
            return id;
        }

        id = queryOne(c,
                "SELECT resource_id FROM resource"
                + " WHERE name = ? COLLATE NOCASE AND kind = ?",
                rs -> rs.getLong(1),
                resource.getName(), resource.getType().name());

        if (id == null) {
            execute(c, "INSERT INTO resource(name, kind) VALUES (?,?)",
                    resource.getName(), resource.getType().name());
            id = queryOne(c, "SELECT last_insert_rowid()",
                    rs -> rs.getLong(1));
        }

        ids.put(resource, id);
        identityMap.put(id, resource);
        return id;
    }

    @Override
    public void save(Connection c, Resource resource) throws SQLException {
        idOf(c, resource);
    }

    @Override
    protected Resource load(Connection c, Long id) throws SQLException {

        String[] row = queryOne(c,
                "SELECT name, kind FROM resource WHERE resource_id = ?",
                rs -> new String[] { rs.getString(1), rs.getString(2) },
                id);

        if (row == null) {
            return null;
        }

        Resource resource = new Resource(row[0], ResourceType.valueOf(row[1]));
        ids.put(resource, id);
        return resource;
    }

    @Override
    protected String allIdsSql() {
        return "SELECT resource_id FROM resource ORDER BY resource_id";
    }
}
