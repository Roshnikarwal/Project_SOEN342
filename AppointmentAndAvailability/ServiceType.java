package AppointmentAndAvailability;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A bookable service and the resources it requires. */
public class ServiceType {
    private final String code;
    private final String name;
    private final boolean requiresReferral;
    private final List<ResourceRequirement> resourceRequirements = new ArrayList<>();

    public ServiceType(String code, String name, boolean requiresReferral) {
        if (code == null || code.isBlank() || name == null || name.isBlank()) {
            throw new IllegalArgumentException("Service code and name are required.");
        }
        this.code = code.trim();
        this.name = name.trim();
        this.requiresReferral = requiresReferral;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public boolean isRequiresReferral() { return requiresReferral; }
    public List<ResourceRequirement> getResourceRequirements() {
        return Collections.unmodifiableList(new ArrayList<>(resourceRequirements));
    }

    public void addResourceRequirement(Resource resource, int quantity) {
        resourceRequirements.add(new ResourceRequirement(resource, quantity));
    }
}
