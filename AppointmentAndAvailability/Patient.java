
package AppointmentAndAvailability;

import java.time.LocalDate;

public class Patient {

    private Long patientId;
    private String firstName;
    private String lastName;
    private LocalDate dateOfBirth;
    private String phone;
    private String ramqNumber;
    private ClinicalRecord clinicalRecord;

    public Patient(
            Long patientId,
            String firstName,
            String lastName,
            LocalDate dateOfBirth,
            String phone,
            String ramqNumber) {

        if (patientId == null ||
                firstName == null || firstName.isBlank() ||
                lastName == null || lastName.isBlank()) {
            throw new IllegalArgumentException(
                    "Patient information is invalid.");
        }

        this.patientId = patientId;
        this.firstName = firstName;
        this.lastName = lastName;
        this.dateOfBirth = dateOfBirth;
        this.phone = phone;
        this.ramqNumber = ramqNumber;
    }

    public Long getPatientId() {
        return patientId;
    }

    public String getFirstName() {
        return firstName;
    }

    public String getLastName() {
        return lastName;
    }

    public LocalDate getDateOfBirth() {
        return dateOfBirth;
    }

    public String getPhone() {
        return phone;
    }

    public String getRamqNumber() {
        return ramqNumber;
    }

    public String getFullName() {
        return firstName + " " + lastName;
    }

    public ClinicalRecord getClinicalRecord() {
        return clinicalRecord;
    }

    public void setClinicalRecord(ClinicalRecord clinicalRecord) {
        if (clinicalRecord != null
                && !clinicalRecord.getPatient().getPatientId().equals(patientId)) {
            throw new IllegalArgumentException("Clinical record belongs to a different patient.");
        }
        this.clinicalRecord = clinicalRecord;
    }
}
