package AppointmentAndAvailability;

public class Referral {

    private final Long referralId;
    private final HealthcareProfessional referringProfessional;
    private final String requestedSpecialty;
    private final HealthcareProfessional requestedProfessional;

    public Referral(
            Long referralId,
            HealthcareProfessional referringProfessional,
            String requestedSpecialty,
            HealthcareProfessional requestedProfessional) {

        if (referralId == null) {
            throw new IllegalArgumentException(
                    "Referral ID is required.");
        }

        if (referringProfessional == null) {
            throw new IllegalArgumentException(
                    "Referring professional is required.");
        }

        if ((requestedSpecialty == null
                || requestedSpecialty.isBlank())
                && requestedProfessional == null) {

            throw new IllegalArgumentException(
                    "A requested specialty or professional is required.");
        }

        this.referralId = referralId;
        this.referringProfessional = referringProfessional;

        this.requestedSpecialty =
                requestedSpecialty == null
                        ? "" : requestedSpecialty.trim();

        this.requestedProfessional = requestedProfessional;
    }

    public Long getReferralId() {
        return referralId;
    }

    public HealthcareProfessional getReferringProfessional() {
        return referringProfessional;
    }

    public String getRequestedSpecialty() {
        return requestedSpecialty;
    }

    public HealthcareProfessional getRequestedProfessional() {
        return requestedProfessional;
    }

    public String getReferralType() {

        if (!requestedSpecialty.isBlank()) {
            return requestedSpecialty;
        }

        return requestedProfessional.getSpecialty();
    }
}
