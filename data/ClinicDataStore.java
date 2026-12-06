
package data;

import AppointmentAndAvailability.Appointment;
import AppointmentAndAvailability.Patient;
import AppointmentAndAvailability.AvailabilitySlot;
import AppointmentAndAvailability.AvailabilityStatus;
import AppointmentAndAvailability.HealthcareProfessional;
import AppointmentAndAvailability.Referral;
import AppointmentAndAvailability.WaitingListEntry;
import AppointmentAndAvailability.ClinicalRecord;
import AppointmentAndAvailability.Resource;
import AppointmentAndAvailability.ResourceAllocation;
import AppointmentAndAvailability.ResourceRequirement;
import AppointmentAndAvailability.ServiceType;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Keeps the clinic data in memory. When it is created with a
 * DatabaseConnection the saved data is loaded at start-up, and persistAll()
 * writes the current state to SQLite through the data mappers.
 */
public class ClinicDataStore {

    // Store the patients, availability slots, and appointments
    private final List<Patient> patients = new ArrayList<>();
    private final List<AvailabilitySlot> slots = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<Referral> referrals = new ArrayList<>();
    private final List<WaitingListEntry> waitingListEntries = new ArrayList<>();
    private final List<ServiceType> serviceTypes = new ArrayList<>();
    private final List<HealthcareProfessional> professionals = new ArrayList<>();

    // null when the store only lives in memory
    private final DatabaseConnection database;

    private PatientMapper patientMapper;
    private HealthcareProfessionalMapper professionalMapper;
    private AvailabilitySlotMapper slotMapper;
    private ReferralMapper referralMapper;
    private ResourceMapper resourceMapper;
    private ServiceTypeMapper serviceTypeMapper;
    private AppointmentMapper appointmentMapper;
    private WaitingListEntryMapper waitingListMapper;
    private ClinicalRecordMapper clinicalRecordMapper;

    /** In-memory store (nothing is saved to disk). */
    public ClinicDataStore() {
        this.database = null;
    }

    /** SQLite-backed store: loads the saved data when it is created. */
    public ClinicDataStore(DatabaseConnection database) {

        this.database = database;

        patientMapper = new PatientMapper();
        professionalMapper = new HealthcareProfessionalMapper();
        slotMapper = new AvailabilitySlotMapper(professionalMapper);
        referralMapper = new ReferralMapper(professionalMapper, patientMapper);
        resourceMapper = new ResourceMapper();
        serviceTypeMapper = new ServiceTypeMapper(resourceMapper);
        appointmentMapper = new AppointmentMapper(
                patientMapper, professionalMapper, slotMapper,
                referralMapper, serviceTypeMapper, resourceMapper);
        waitingListMapper = new WaitingListEntryMapper(
                patientMapper, professionalMapper, slotMapper);
        clinicalRecordMapper = new ClinicalRecordMapper(patientMapper);

        database.inTransaction(c -> {
            patients.addAll(patientMapper.findAll(c));
            professionals.addAll(professionalMapper.findAll(c));
            resourceMapper.findAll(c);
            serviceTypes.addAll(serviceTypeMapper.findAll(c));
            slots.addAll(slotMapper.findAll(c));
            referrals.addAll(referralMapper.findAll(c));
            appointments.addAll(appointmentMapper.findAll(c));
            waitingListEntries.addAll(waitingListMapper.findAll(c));
            for (ClinicalRecord record : clinicalRecordMapper.findAll(c)) {
                record.getPatient().setClinicalRecord(record);
            }
            return null;
        });
    }

    public boolean isPersistent() {
        return database != null;
    }

    public void close() {
        if (database != null) {
            database.close();
        }
    }

    /**
     * Writes everything to SQLite in one transaction (nothing happens for an
     * in-memory store). Call it after every operation that changes data.
     */
    public synchronized void persistAll() {

        if (database == null) {
            return;
        }

        // every professional that is referred to anywhere
        Map<Long, HealthcareProfessional> everyone = new LinkedHashMap<>();
        for (HealthcareProfessional p : professionals) {
            everyone.put(p.getProfessionalId(), p);
        }
        for (AvailabilitySlot slot : slots) {
            everyone.putIfAbsent(slot.getProfessional().getProfessionalId(),
                    slot.getProfessional());
        }
        for (Appointment a : appointments) {
            everyone.putIfAbsent(a.getProfessional().getProfessionalId(),
                    a.getProfessional());
        }
        for (Referral r : referrals) {
            everyone.putIfAbsent(r.getReferringProfessional().getProfessionalId(),
                    r.getReferringProfessional());
            if (r.getRequestedProfessional() != null) {
                everyone.putIfAbsent(
                        r.getRequestedProfessional().getProfessionalId(),
                        r.getRequestedProfessional());
            }
        }
        for (WaitingListEntry entry : waitingListEntries) {
            HealthcareProfessional requested = entry.getRequestedProfessional();
            if (requested != null) {
                everyone.putIfAbsent(requested.getProfessionalId(), requested);
            }
        }

        database.inTransaction(c -> {
            for (Patient patient : patients) {
                patientMapper.save(c, patient);
            }
            for (HealthcareProfessional p : everyone.values()) {
                professionalMapper.save(c, p);
            }
            for (ServiceType serviceType : serviceTypes) {
                serviceTypeMapper.save(c, serviceType);
            }
            for (AvailabilitySlot slot : slots) {
                slotMapper.save(c, slot);
            }
            for (Referral referral : referrals) {
                referralMapper.save(c, referral);
            }
            for (Appointment appointment : appointments) {
                appointmentMapper.save(c, appointment);
            }
            for (WaitingListEntry entry : waitingListEntries) {
                waitingListMapper.save(c, entry);
            }
            for (Patient patient : patients) {
                if (patient.getClinicalRecord() != null) {
                    clinicalRecordMapper.save(c, patient.getClinicalRecord());
                }
            }
            return null;
        });
    }

    /** Registers a professional who has no availability slot yet. */
    public void addHealthcareProfessional(HealthcareProfessional professional) {
        if (!professionals.contains(professional)) {
            professionals.add(professional);
        }
    }

    // Add a patient
    public void addPatient(Patient patient) {
        patients.add(patient);
    }

    // Find a patient by ID
    public Patient findPatient(Long patientId) {
        for (Patient patient : patients) {
            if (patient.getPatientId().equals(patientId)) {
                return patient;
            }
        }
        return null;
    }

    // Add an availability slot
    public void addAvailabilitySlot(AvailabilitySlot slot) {
        slots.add(slot);
    }

    public HealthcareProfessional findHealthcareProfessional(Long professionalId) {
        for (AvailabilitySlot slot : slots) {
            HealthcareProfessional professional = slot.getProfessional();
            if (professional.getProfessionalId().equals(professionalId)) {
                return professional;
            }
        }
        for (HealthcareProfessional professional : professionals) {
            if (professional.getProfessionalId().equals(professionalId)) {
                return professional;
            }
        }
        return null;
    }

    // Find an availability slot by ID
    public AvailabilitySlot findAvailabilitySlot(Long slotId) {
        for (AvailabilitySlot slot : slots) {
            if (slot.getSlotId().equals(slotId)) {
                return slot;
            }
        }
        return null;
    }

    // Save an appointment
    public void saveAppointment(Appointment appointment) {

        // Resource double-booking prevention (the database trigger checks it again)
        List<Resource> busy = new ArrayList<>();

        for (ResourceAllocation allocation
                : appointment.getResourceAllocations()) {
            if (!isResourceFree(allocation.getResource(),
                    allocation.getStartTime(), allocation.getEndTime())
                    && !busy.contains(allocation.getResource())) {
                busy.add(allocation.getResource());
            }
        }

        if (!busy.isEmpty()) {
            throw new IllegalStateException(
                    "Resource is double booked: " + names(busy));
        }

        appointments.add(appointment);

        try {
            persistAll();
        } catch (RuntimeException e) {
            appointments.remove(appointment);
            throw e;
        }
    }

    public long maxAppointmentId() {
        long max = 0;
        for (Appointment appointment : appointments) {
            max = Math.max(max, appointment.getAppointmentId());
        }
        return max;
    }

    // ---------------- resources ----------------

    /** Every resource used by a service type or allocated to an appointment. */
    public List<Resource> getResources() {
        List<Resource> resources = new ArrayList<>();
        for (ServiceType serviceType : serviceTypes) {
            for (ResourceRequirement requirement
                    : serviceType.getResourceRequirements()) {
                if (!resources.contains(requirement.getResource())) {
                    resources.add(requirement.getResource());
                }
            }
        }
        for (Appointment appointment : appointments) {
            for (ResourceAllocation allocation
                    : appointment.getResourceAllocations()) {
                if (!resources.contains(allocation.getResource())) {
                    resources.add(allocation.getResource());
                }
            }
        }
        return resources;
    }

    /**
     * A resource is free for a period when no active (not cancelled)
     * appointment holds it during an overlapping period. Periods that only
     * touch (9:00-9:30 and 9:30-10:00) do not overlap.
     */
    public boolean isResourceFree(
            Resource resource, LocalDateTime start, LocalDateTime end) {

        for (Appointment appointment : appointments) {
            if (!appointment.holdsResources()) {
                continue;
            }
            for (ResourceAllocation allocation
                    : appointment.getResourceAllocations()) {
                if (allocation.getResource().equals(resource)
                        && allocation.overlaps(start, end)) {
                    return false;
                }
            }
        }
        return true;
    }

    /** Returns the required resources that are not free for the period. */
    public List<Resource> findUnavailableResources(
            List<ResourceRequirement> requirements,
            LocalDateTime start, LocalDateTime end) {

        List<Resource> unavailable = new ArrayList<>();

        for (ResourceRequirement requirement : requirements) {
            Resource resource = requirement.getResource();
            if (!unavailable.contains(resource)
                    && !isResourceFree(resource, start, end)) {
                unavailable.add(resource);
            }
        }
        return unavailable;
    }

    private static String names(List<Resource> list) {
        StringBuilder text = new StringBuilder();
        for (Resource resource : list) {
            if (text.length() > 0) {
                text.append(", ");
            }
            text.append(resource.getName());
        }
        return text.toString();
    }

    // Check whether a slot has already been booked
    public boolean isSlotBooked(Long slotId) {
     AvailabilitySlot slot = findAvailabilitySlot(slotId);
     if (slot != null && slot.getStatus() == AvailabilityStatus.BOOKED) {
        return true;
     }
     if (isSlotOffered(slotId)) return true;
     for (Appointment appointment : appointments) {
        if (appointment.getSlot().getSlotId().equals(slotId)
                && !appointment.getStatus().equals("CANCELLED")) {
            return true;
        }
    }
     return false;
}

public boolean isSlotOffered(Long slotId) {
    for (WaitingListEntry entry : waitingListEntries) {
        if (entry.getStatus() == AppointmentAndAvailability.WaitingListStatus.OFFERED
                && entry.getOfferedSlot() != null
                && entry.getOfferedSlot().getSlotId().equals(slotId)) {
            return true;
        }
    }
    return false;
}

public boolean isSlotOfferedTo(Long slotId, Long entryId) {
    WaitingListEntry entry = findWaitingListEntry(entryId);
    return entry != null
            && entry.getStatus() == AppointmentAndAvailability.WaitingListStatus.OFFERED
            && entry.getOfferedSlot() != null
            && entry.getOfferedSlot().getSlotId().equals(slotId);
}

    // Retrieve all availability slots for CSV export
    public List<AvailabilitySlot> getAvailabilitySlots() {
        return new ArrayList<>(slots);
    }

    // Find an appointment by ID
     public Appointment findAppointment(Long appointmentId) {
      for (Appointment appointment : appointments) {
        if (appointment.getAppointmentId().equals(appointmentId)) {
            return appointment;
        }
    }
    return null;
}

    // Retrieve all appointments
     public List<Appointment> getAppointments() {
     return new ArrayList<>(appointments);
}

public void addReferral(Referral referral) {
    if (referral == null) throw new IllegalArgumentException("Referral cannot be null.");
    if (findReferral(referral.getReferralId()) != null) {
        throw new IllegalArgumentException("Referral ID already exists.");
    }
    referrals.add(referral);
}

public Referral findReferral(Long referralId) {
    if (referralId == null) return null;
    for (Referral referral : referrals) {
        if (referral.getReferralId().equals(referralId)) return referral;
    }
    return null;
}

public List<Referral> getReferrals() {
    return new ArrayList<>(referrals);
}

public void addWaitingListEntry(WaitingListEntry entry) {
    if (entry == null) throw new IllegalArgumentException("Waiting-list entry cannot be null.");
    if (findWaitingListEntry(entry.getEntryId()) != null) {
        throw new IllegalArgumentException("Waiting-list entry ID already exists.");
    }
    waitingListEntries.add(entry);
}

public WaitingListEntry findWaitingListEntry(Long entryId) {
    if (entryId == null) return null;
    for (WaitingListEntry entry : waitingListEntries) {
        if (entry.getEntryId().equals(entryId)) return entry;
    }
    return null;
}

public List<WaitingListEntry> getWaitingListEntries() {
    return new ArrayList<>(waitingListEntries);
}

public void addServiceType(ServiceType serviceType) {
    if (serviceType == null) throw new IllegalArgumentException("Service type cannot be null.");
    if (findServiceType(serviceType.getCode()) != null) {
        throw new IllegalArgumentException("Service code already exists.");
    }
    serviceTypes.add(serviceType);
}

public ServiceType findServiceType(String code) {
    if (code == null) return null;
    for (ServiceType serviceType : serviceTypes) {
        if (serviceType.getCode().equalsIgnoreCase(code.trim())) return serviceType;
    }
    return null;
}

public List<ServiceType> getServiceTypes() {
    return new ArrayList<>(serviceTypes);
}

// Check whether a professional has an overlapping appointment
public boolean hasOverlappingAppointment(AvailabilitySlot requestedSlot) {

    for (Appointment appointment : appointments) {

        // Cancelled appointments do not block availability
        if ("CANCELLED".equals(appointment.getStatus())) {
            continue;
        }

        AvailabilitySlot existingSlot = appointment.getSlot();

        boolean sameProfessional =
                existingSlot.getProfessional().getProfessionalId()
                        .equals(requestedSlot.getProfessional()
                                .getProfessionalId());

        boolean overlaps =
                requestedSlot.getStartTime()
                        .isBefore(existingSlot.getEndTime())
                && requestedSlot.getEndTime()
                        .isAfter(existingSlot.getStartTime());

        if (sameProfessional && overlaps) {
            return true;
        }
    }

    return false;
}
}
