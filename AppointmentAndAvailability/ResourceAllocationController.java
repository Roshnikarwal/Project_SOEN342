package AppointmentAndAvailability;

import java.util.ArrayList;
import java.util.List;

/** Allocates the quantities declared by a service type to an appointment. */
public class ResourceAllocationController {

    public List<ResourceAllocation> allocateResources(
            Appointment appointment, ServiceType serviceType) {
        if (appointment == null || serviceType == null) {
            throw new IllegalArgumentException("Appointment and service type are required.");
        }

        List<ResourceAllocation> allocations = new ArrayList<>();
        for (ResourceRequirement requirement : serviceType.getResourceRequirements()) {
            for (int unit = 0; unit < requirement.getQuantity(); unit++) {
                allocations.add(new ResourceAllocation(
                        requirement.getResource(),
                        appointment.getSlot().getStartTime(),
                        appointment.getSlot().getEndTime()));
            }
        }
        for (ResourceAllocation allocation : allocations) {
            appointment.addResourceAllocation(allocation);
        }
        return appointment.getResourceAllocations();
    }
}
