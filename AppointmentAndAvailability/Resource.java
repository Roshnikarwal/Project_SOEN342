package AppointmentAndAvailability;

import java.util.Objects;

/** A predefined room, equipment item, or staff role that can be allocated. */
public class Resource {
    private final String name;
    private final ResourceType type;

    public Resource(String name, ResourceType type) {
        if (name == null || name.isBlank() || type == null) {
            throw new IllegalArgumentException("Resource name and type are required.");
        }
        String normalizedName = name.trim();
        if (type == ResourceType.STAFF_ROLE) {
            if (normalizedName.equalsIgnoreCase("nurse")) normalizedName = "Nurse";
            else if (normalizedName.equalsIgnoreCase("assistant")) normalizedName = "Assistant";
            else throw new IllegalArgumentException(
                    "Predefined staff roles are Nurse and Assistant.");
        }
        this.name = normalizedName;
        this.type = type;
    }

    public String getName() { return name; }
    public ResourceType getType() { return type; }

    @Override
    public boolean equals(Object other) {
        if (this == other) return true;
        if (!(other instanceof Resource)) return false;
        Resource resource = (Resource) other;
        return name.equalsIgnoreCase(resource.name) && type == resource.type;
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase(), type);
    }
}
