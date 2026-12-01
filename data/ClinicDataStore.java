
package data;

import AppointmentAndAvailability.Appointment;
import AppointmentAndAvailability.Patient;
import AppointmentAndAvailability.AvailabilitySlot;
import AppointmentAndAvailability.AvailabilityStatus;
import AppointmentAndAvailability.HealthcareProfessional;
import AppointmentAndAvailability.Referral;
import AppointmentAndAvailability.WaitingListEntry;
import AppointmentAndAvailability.ServiceType;

import java.util.ArrayList;
import java.util.List;

public class ClinicDataStore {

    // Store the patients, availability slots, and appointments
    private final List<Patient> patients = new ArrayList<>();
    private final List<AvailabilitySlot> slots = new ArrayList<>();
    private final List<Appointment> appointments = new ArrayList<>();
    private final List<Referral> referrals = new ArrayList<>();
    private final List<WaitingListEntry> waitingListEntries = new ArrayList<>();
    private final List<ServiceType> serviceTypes = new ArrayList<>();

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
        appointments.add(appointment);
    }

    // Check whether a slot has already been booked
    public boolean isSlotBooked(Long slotId) {
     AvailabilitySlot slot = findAvailabilitySlot(slotId);
     if (slot != null && slot.getStatus() == AvailabilityStatus.BOOKED) {
        return true;
     }
     for (Appointment appointment : appointments) {
        if (appointment.getSlot().getSlotId().equals(slotId)
                && !appointment.getStatus().equals("CANCELLED")) {
            return true;
        }
    }
     return false;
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
