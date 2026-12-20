package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Receptionist extends Staff {

    private final static BigDecimal bonusPerPrivate = new BigDecimal("0.1");
    private final static BigDecimal bonusPerPublic = new BigDecimal("0.05");

    @Positive
    @Column(nullable = false)
    private int deskNumber;

    @NotBlank
    @Pattern(regexp = "\\d{3,5}")
    @Column(nullable = false)
    private String extensionNumber;

    @OneToMany(mappedBy = "receptionist", fetch = FetchType.LAZY)
    private Set<PatientRegistration> registrations = new LinkedHashSet<>();

    @OneToMany(mappedBy = "receptionist", fetch = FetchType.LAZY)
    private Set<Appointment> appointments = new LinkedHashSet<>();

    public Receptionist(
        User user,
        BigDecimal baseSalary,
        LocalDate hiringDate,
        int deskNumber,
        String extensionNumber
    ) {
        super(
            user,
            baseSalary,
            hiringDate
        );
        this.deskNumber = validateDeskNumber(deskNumber);
        this.extensionNumber = validateExtensionNumber(extensionNumber);
        user.addUserType(this);
    }

    @Override
    public BigDecimal calculateSalary() {
        var result = super.calculateSalary();
        if(result.signum() == 0) {
            return result;
        }

        for(var registration : registrations) {
            var patient = registration.getPatient();
            var registrationFee = registration.getRegistrationFee();
            var insurance = patient.getInsurance();
            if(insurance.isPrivate()) {
                registrationFee = registrationFee.multiply(bonusPerPrivate);
            } else {
                registrationFee = registrationFee.multiply(bonusPerPublic);
            }
            result = result.add(registrationFee);
        }
        return result.setScale(2, RoundingMode.HALF_UP);
    }

    public PatientRegistration registerPatient(Patient patient, LocalDate date) {
        return new PatientRegistration(this, patient, date);
    }

    void addRegistration(PatientRegistration registration) {
        if (registration != null) {
            registrations.add(registration);
        }
    }

    void addAppointment(Appointment appointment) {
        if (appointment != null) {
            appointments.add(appointment);
        }
    }

    void removeRegistration(PatientRegistration registration) {
        if(registration != null && registrations.remove(registration)) {
            registration.getPatient().removeRegistration(registration);
        }
    }

    public Set<PatientRegistration> getRegistrations() {
        return Collections.unmodifiableSet(registrations);
    }

    public Set<Appointment> getAppointments() {
        return Collections.unmodifiableSet(appointments);
    }

    private static int validateDeskNumber(int deskNumber) {
        if (deskNumber <= 0) {
            throw new IllegalArgumentException("Desk number must be positive");
        }
        return deskNumber;
    }

    private static String validateExtensionNumber(String extensionNumber) {
        String trimmedExtension = Objects.requireNonNull(
                extensionNumber,
                "Extension number cannot be null"
        ).trim();
        if (!trimmedExtension.matches("\\d{3,5}")) {
            throw new IllegalArgumentException("Extension number must contain 3 to 5 digits");
        }
        return trimmedExtension;
    }

    @Override
    public String toString() {
        return "Receptionist: " +
                "\n id=" + getId() +
                "\n name='" + getName() + " " + getSurname() + '\'' +
                "\n age=" + getAge() +
                "\n deskNumber=" + deskNumber +
                "\n extensionNumber='" + extensionNumber + '\'' +
                "\n salary=" + calculateSalary() +
                "\n registrationsCount=" + registrations.size();
    }
}
