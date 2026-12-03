package AppointmentAndAvailability;

/** Number of units of a resource needed by a service type. */
public class ResourceRequirement {
    private final Resource resource;
    private final int quantity;

    public ResourceRequirement(Resource resource, int quantity) {
        if (resource == null) throw new IllegalArgumentException("Resource is required.");
        if (quantity < 1) throw new IllegalArgumentException("Resource quantity must be positive.");
        this.resource = resource;
        this.quantity = quantity;
    }

    public Resource getResource() { return resource; }
    public int getQuantity() { return quantity; }
}
