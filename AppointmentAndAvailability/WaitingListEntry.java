package AppointmentAndAvailability;

import java.time.LocalDate;

/** A patient's request to be considered for matching availability. */
public class WaitingListEntry {
    private final Long entryId;
    private final Patient patient;
    private final HealthcareProfessional requestedProfessional;
    private final String requestedSpecialty;
    private int priority;
    private final LocalDate requestedFrom;
    private final LocalDate requestedTo;
    private WaitingListStatus status;
    private AvailabilitySlot offeredSlot;

    public WaitingListEntry(Long entryId, Patient patient, int priority,
                            LocalDate requestedFrom, LocalDate requestedTo) {
        this(entryId, patient, null, null, priority, requestedFrom, requestedTo);
    }

    public WaitingListEntry(Long entryId, Patient patient,
                            HealthcareProfessional requestedProfessional,
                            String requestedSpecialty, int priority,
                            LocalDate requestedFrom, LocalDate requestedTo) {
        if (entryId == null || patient == null) {
            throw new IllegalArgumentException("Entry ID and patient are required.");
        }
        if (priority < 1) {
            throw new IllegalArgumentException("Priority must be at least 1; 1 is highest.");
        }
        if (requestedFrom != null && requestedTo != null
                && requestedTo.isBefore(requestedFrom)) {
            throw new IllegalArgumentException("Requested end date must not precede start date.");
        }
        this.entryId = entryId;
        this.patient = patient;
        this.requestedProfessional = requestedProfessional;
        this.requestedSpecialty = requestedSpecialty == null
                ? null : requestedSpecialty.trim();
        this.priority = priority;
        this.requestedFrom = requestedFrom;
        this.requestedTo = requestedTo;
        this.status = WaitingListStatus.WAITING;
    }

    public Long getEntryId() { return entryId; }
    public Patient getPatient() { return patient; }
    public HealthcareProfessional getRequestedProfessional() { return requestedProfessional; }
    public String getRequestedSpecialty() { return requestedSpecialty; }
    public int getPriority() { return priority; }
    public LocalDate getRequestedFrom() { return requestedFrom; }
    public LocalDate getRequestedTo() { return requestedTo; }
    public WaitingListStatus getStatus() { return status; }
    public AvailabilitySlot getOfferedSlot() { return offeredSlot; }

    /** Rebuilds an entry that was saved in the database. */
    public static WaitingListEntry restore(Long entryId, Patient patient,
            int priority, LocalDate requestedFrom, LocalDate requestedTo,
            WaitingListStatus status, AvailabilitySlot offeredSlot) {
        WaitingListEntry entry = new WaitingListEntry(
                entryId, patient, priority, requestedFrom, requestedTo);
        entry.status = status;
        entry.offeredSlot = offeredSlot;
        return entry;
    }

    public static WaitingListEntry restore(Long entryId, Patient patient,
            HealthcareProfessional requestedProfessional, String requestedSpecialty,
            int priority, LocalDate requestedFrom, LocalDate requestedTo,
            WaitingListStatus status, AvailabilitySlot offeredSlot) {
        WaitingListEntry entry = new WaitingListEntry(entryId, patient,
                requestedProfessional, requestedSpecialty, priority,
                requestedFrom, requestedTo);
        entry.status = status;
        entry.offeredSlot = offeredSlot;
        return entry;
    }

    public void changePriority(int priority) {
        if (status == WaitingListStatus.REMOVED || status == WaitingListStatus.BOOKED) {
            throw new IllegalStateException("Priority cannot be changed for a closed entry.");
        }
        if (priority < 1) throw new IllegalArgumentException("Priority must be at least 1.");
        this.priority = priority;
    }

    public void offer(AvailabilitySlot slot) {
        if (status != WaitingListStatus.WAITING) {
            throw new IllegalStateException("Only waiting entries can be offered a slot.");
        }
        if (slot == null || slot.getStatus() != AvailabilityStatus.AVAILABLE) {
            throw new IllegalArgumentException("An available slot is required.");
        }
        LocalDate slotDate = slot.getStartTime().toLocalDate();
        if ((requestedFrom != null && slotDate.isBefore(requestedFrom))
                || (requestedTo != null && slotDate.isAfter(requestedTo))) {
            throw new IllegalArgumentException("Slot date is outside the requested date range.");
        }
        if (requestedProfessional != null
                && !requestedProfessional.getProfessionalId().equals(
                        slot.getProfessional().getProfessionalId())) {
            throw new IllegalArgumentException("Slot is for a different professional.");
        }
        if (requestedSpecialty != null && !requestedSpecialty.isBlank()
                && (slot.getProfessional().getSpecialty() == null
                    || !requestedSpecialty.equalsIgnoreCase(
                            slot.getProfessional().getSpecialty()))) {
            throw new IllegalArgumentException("Slot does not match the requested specialty.");
        }
        this.offeredSlot = slot;
        this.status = WaitingListStatus.OFFERED;
    }

    public void markBooked() {
        if (status != WaitingListStatus.OFFERED || offeredSlot == null) {
            throw new IllegalStateException("Only an offered slot can be accepted.");
        }
        if (offeredSlot.getStatus() != AvailabilityStatus.BOOKED) {
            throw new IllegalStateException("Book the offered slot before marking the entry booked.");
        }
        this.status = WaitingListStatus.BOOKED;
    }

    public void declineOffer() {
        if (status != WaitingListStatus.OFFERED) {
            throw new IllegalStateException("Only an offered slot can be declined.");
        }
        offeredSlot = null;
        status = WaitingListStatus.WAITING;
    }

    public void remove() {
        if (status == WaitingListStatus.BOOKED) {
            throw new IllegalStateException("A booked waiting-list entry cannot be removed.");
        }
        offeredSlot = null;
        status = WaitingListStatus.REMOVED;
    }
}
