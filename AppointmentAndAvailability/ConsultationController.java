package AppointmentAndAvailability;

import data.ClinicDataStore;

import java.time.LocalDateTime;
import java.util.Objects;

/** Operations for patient arrival, consultation recording, and record viewing. */
public class ConsultationController {
    private final ClinicDataStore dataStore;

    public ConsultationController(ClinicDataStore dataStore) {
        this.dataStore = Objects.requireNonNull(dataStore, "Data store cannot be null.");
    }

    public void registerPatientArrival(Long appointmentId) {
        synchronized (dataStore) {
            Appointment appointment = requireAppointment(appointmentId);
            appointment.registerArrival();
        }
    }

    public ClinicalEntry recordConsultation(Long appointmentId,
            String observations, String diagnosis, String treatment,
            boolean followUpRequired) {
        ClinicalEntry entry = new ClinicalEntry(
                observations, diagnosis, treatment, followUpRequired);
        synchronized (dataStore) {
            Appointment appointment = requireAppointment(appointmentId);
            if (!"ARRIVED".equals(appointment.getStatus())) {
                throw new IllegalStateException(
                        "Register the patient's arrival before recording a consultation.");
            }
            if (appointment.getConsultation() != null) {
                throw new IllegalStateException(
                        "A consultation is already recorded for this appointment.");
            }

            Patient patient = appointment.getPatient();
            ClinicalRecord record = patient.getClinicalRecord();
            boolean newRecord = record == null;
            if (newRecord) record = new ClinicalRecord(patient.getPatientId(), patient);

            LocalDateTime start = appointment.getArrivalTime();
            LocalDateTime end = LocalDateTime.now();
            if (!end.isAfter(start)) end = start.plusNanos(1);
            appointment.setConsultation(new Consultation(start, end));
            record.addEntry(entry);
            if (newRecord) patient.setClinicalRecord(record);
            return entry;
        }
    }

    /** Returns null when the patient has no recorded consultation entries yet. */
    public ClinicalRecord viewClinicalRecord(Long patientId) {
        if (patientId == null) throw new IllegalArgumentException("Patient ID is required.");
        Patient patient = dataStore.findPatient(patientId);
        if (patient == null) throw new IllegalArgumentException("Patient not found.");
        return patient.getClinicalRecord();
    }

    private Appointment requireAppointment(Long appointmentId) {
        if (appointmentId == null) throw new IllegalArgumentException("Appointment ID is required.");
        Appointment appointment = dataStore.findAppointment(appointmentId);
        if (appointment == null) throw new IllegalArgumentException("Appointment not found.");
        return appointment;
    }
}
