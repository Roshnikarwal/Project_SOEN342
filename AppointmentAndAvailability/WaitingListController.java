package AppointmentAndAvailability;

import data.ClinicDataStore;

import java.time.LocalDate;
import java.util.Comparator;
import java.util.List;

/** Coordinates staff actions on the patient waiting list. */
public class WaitingListController {
    private final ClinicDataStore dataStore;

    public WaitingListController(ClinicDataStore dataStore) {
        if (dataStore == null) throw new IllegalArgumentException("Data store is required.");
        this.dataStore = dataStore;
    }

    public WaitingListEntry addRequest(Long patientId,
            HealthcareProfessional requestedProfessional, String requestedSpecialty,
            LocalDate requestedFrom, LocalDate requestedTo, int priority) {
        Patient patient = dataStore.findPatient(patientId);
        if (patient == null) throw new IllegalArgumentException("Patient not found.");
        String specialty = requestedSpecialty == null || requestedSpecialty.isBlank()
                ? null : requestedSpecialty.trim();
        if (requestedProfessional == null && specialty == null
                && requestedFrom == null && requestedTo == null) {
            throw new IllegalArgumentException(
                    "Specify a professional, specialty, or date range for the request.");
        }
        long nextId = dataStore.getWaitingListEntries().stream()
                .mapToLong(WaitingListEntry::getEntryId).max().orElse(0L) + 1L;
        WaitingListEntry entry = new WaitingListEntry(nextId, patient,
                requestedProfessional, specialty, priority, requestedFrom, requestedTo);
        dataStore.addWaitingListEntry(entry);
        return entry;
    }

    /** Offers a newly freed slot to the highest-priority matching request. */
    public WaitingListEntry offerFreedSlot(AvailabilitySlot slot) {
        if (slot == null || slot.getStatus() != AvailabilityStatus.AVAILABLE
                || dataStore.isSlotOffered(slot.getSlotId())) {
            return null;
        }
        List<WaitingListEntry> candidates = dataStore.getWaitingListEntries().stream()
                .filter(entry -> entry.getStatus() == WaitingListStatus.WAITING)
                .filter(entry -> matches(entry, slot))
                .sorted(Comparator.comparingInt(WaitingListEntry::getPriority)
                        .thenComparing(WaitingListEntry::getEntryId))
                .toList();
        if (candidates.isEmpty()) return null;
        WaitingListEntry selected = candidates.get(0);
        selected.offer(slot);
        return selected;
    }

    public Appointment acceptOffer(Long entryId, AppointmentController appointments) {
        WaitingListEntry entry = find(entryId);
        if (entry.getStatus() != WaitingListStatus.OFFERED) {
            throw new IllegalStateException("This entry has no offered slot.");
        }
        return appointments.acceptWaitingListOffer(entryId);
    }

    public void declineOffer(Long entryId) {
        find(entryId).declineOffer();
    }

    public void remove(Long entryId) {
        WaitingListEntry entry = find(entryId);
        AvailabilitySlot freed = entry.getOfferedSlot();
        entry.remove();
        if (freed != null) offerFreedSlot(freed);
    }

    public void changePriority(Long entryId, int priority) {
        find(entryId).changePriority(priority);
    }

    public List<WaitingListEntry> getEntries() {
        return dataStore.getWaitingListEntries().stream()
                .sorted(Comparator.comparingInt(WaitingListEntry::getPriority)
                        .thenComparing(WaitingListEntry::getEntryId))
                .toList();
    }

    private WaitingListEntry find(Long entryId) {
        WaitingListEntry entry = dataStore.findWaitingListEntry(entryId);
        if (entry == null) throw new IllegalArgumentException("Waiting-list entry not found.");
        return entry;
    }

    private boolean matches(WaitingListEntry entry, AvailabilitySlot slot) {
        LocalDate date = slot.getStartTime().toLocalDate();
        if (entry.getRequestedFrom() != null && date.isBefore(entry.getRequestedFrom())) return false;
        if (entry.getRequestedTo() != null && date.isAfter(entry.getRequestedTo())) return false;
        if (entry.getRequestedProfessional() != null
                && !entry.getRequestedProfessional().getProfessionalId().equals(
                        slot.getProfessional().getProfessionalId())) return false;
        String specialty = entry.getRequestedSpecialty();
        return specialty == null || specialty.isBlank()
                || (slot.getProfessional().getSpecialty() != null
                    && specialty.equalsIgnoreCase(slot.getProfessional().getSpecialty()));
    }
}
