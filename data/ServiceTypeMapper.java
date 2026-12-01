package data;

import AppointmentAndAvailability.Resource;
import AppointmentAndAvailability.ResourceRequirement;
import AppointmentAndAvailability.ServiceType;

import java.sql.Connection;
import java.sql.SQLException;
import java.util.IdentityHashMap;
import java.util.Map;

/**
 * Maps ServiceType to service_type. Dependent Mapping: its resource
 * requirements are saved with the service type. A ServiceType object has no
 * id of its own (its code is unique), so the mapper keeps the database id.
 */
public class ServiceTypeMapper extends AbstractMapper<ServiceType> {

    private final ResourceMapper resources;
    private final Map<ServiceType, Long> ids = new IdentityHashMap<>();

    public ServiceTypeMapper(ResourceMapper resources) {
        this.resources = resources;
    }

    /** Returns the database id of the service type, saving it first when needed. */
    public Long idOf(Connection c, ServiceType serviceType)
            throws SQLException {
        Long id = ids.get(serviceType);
        if (id == null) {
            save(c, serviceType);
            id = ids.get(serviceType);
        }
        return id;
    }

    @Override
    public void save(Connection c, ServiceType serviceType)
            throws SQLException {

        Long id = ids.get(serviceType);

        if (id == null) {
            id = queryOne(c,
                    "SELECT service_type_id FROM service_type"
                    + " WHERE code = ? COLLATE NOCASE",
                    rs -> rs.getLong(1), serviceType.getCode());
        }

        if (id == null) {
            execute(c,
                    "INSERT INTO service_type(code, name, requires_referral)"
                    + " VALUES (?,?,?)",
                    serviceType.getCode(), serviceType.getName(),
                    serviceType.isRequiresReferral());
            id = queryOne(c, "SELECT last_insert_rowid()",
                    rs -> rs.getLong(1));
        } else {
            execute(c,
                    "UPDATE service_type SET code = ?, name = ?,"
                    + " requires_referral = ? WHERE service_type_id = ?",
                    serviceType.getCode(), serviceType.getName(),
                    serviceType.isRequiresReferral(), id);
        }

        execute(c,
                "DELETE FROM service_resource_requirement"
                + " WHERE service_type_id = ?", id);

        for (ResourceRequirement requirement
                : serviceType.getResourceRequirements()) {

            execute(c,
                    "INSERT INTO service_resource_requirement("
                    + "service_type_id, resource_id, quantity)"
                    + " VALUES (?,?,?)"
                    + " ON CONFLICT(service_type_id, resource_id)"
                    + " DO UPDATE SET quantity = quantity + excluded.quantity",
                    id, resources.idOf(c, requirement.getResource()),
                    requirement.getQuantity());
        }

        ids.put(serviceType, id);
        identityMap.put(id, serviceType);
    }

    @Override
    protected ServiceType load(Connection c, Long id) throws SQLException {

        Object[] row = queryOne(c,
                "SELECT code, name, requires_referral FROM service_type"
                + " WHERE service_type_id = ?",
                rs -> new Object[] {
                        rs.getString(1), rs.getString(2), rs.getInt(3) },
                id);

        if (row == null) {
            return null;
        }

        ServiceType serviceType = new ServiceType(
                (String) row[0], (String) row[1], ((Integer) row[2]) == 1);

        for (Object[] requirement : queryList(c,
                "SELECT resource_id, quantity FROM service_resource_requirement"
                + " WHERE service_type_id = ? ORDER BY resource_id",
                rs -> new Object[] { rs.getLong(1), rs.getInt(2) }, id)) {

            Resource resource = resources.find(c, (Long) requirement[0]);
            serviceType.addResourceRequirement(
                    resource, (Integer) requirement[1]);
        }

        ids.put(serviceType, id);
        return serviceType;
    }

    @Override
    protected String allIdsSql() {
        return "SELECT service_type_id FROM service_type"
                + " ORDER BY service_type_id";
    }
}
