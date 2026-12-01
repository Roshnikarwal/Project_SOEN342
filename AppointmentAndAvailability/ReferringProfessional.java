package AppointmentAndAvailability;

/** A clinic or external professional who issues a referral. */
public class ReferringProfessional extends HealthcareProfessional {
    private final String licenseNumber;
    private final boolean external;

    public ReferringProfessional(Long professionalId, String firstName,
            String lastName, String licenseNumber, boolean external) {
        super(professionalId, firstName, lastName, "Referring Professional", null);
        if (licenseNumber == null || licenseNumber.isBlank()) {
            throw new IllegalArgumentException("Professional license number is required.");
        }
        this.licenseNumber = licenseNumber.trim();
        this.external = external;
    }

    public String getLicenseNumber() { return licenseNumber; }
    public boolean isExternal() { return external; }
}
