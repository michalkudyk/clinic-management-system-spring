package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Table(
    name = "patient_registration",
    uniqueConstraints = @UniqueConstraint(columnNames = "patient_id")
)
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PatientRegistration {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "receptionist_id", nullable = false)
    @NotNull
    private Receptionist receptionist;

    @OneToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "patient_id", nullable = false, unique = true)
    @NotNull
    private Patient patient;

    @PastOrPresent
    private LocalDate registrationDate;

    @NotNull
    @PositiveOrZero
    private BigDecimal registrationFee;

    private static BigDecimal defaultRegistrationFee = BigDecimal.valueOf(100);

    public PatientRegistration(Receptionist receptionist, Patient patient, LocalDate registrationDate) {
        this(receptionist, patient, registrationDate, defaultRegistrationFee);
    }

    public PatientRegistration(
        Receptionist receptionist,
        Patient patient,
        LocalDate registrationDate,
        BigDecimal registrationFee
    ) {
        this.receptionist = Objects.requireNonNull(receptionist, "Receptionist cannot be null");
        this.patient = Objects.requireNonNull(patient, "Patient cannot be null");
        this.registrationDate = Objects.requireNonNull(registrationDate, "Registration date cannot be null");
        this.registrationFee = Objects.requireNonNull(registrationFee, "Registration fee cannot be null");

        if (this.registrationFee.signum() < 0) {
            throw new IllegalArgumentException("Registration fee cannot be negative");
        }

        if(patient.isRegistered()) {
            throw new IllegalStateException("Patient is already registered");
        }

        this.receptionist.addRegistration(this);
        this.patient.setRegistration(this);
    }

    public void cancelRegistration() {
        patient.removeRegistration(this);
    }

    public Long getEntityId() {
        return id;
    }

    public static void updateRegistrationFee(BigDecimal newFee) {
        Objects.requireNonNull(newFee, "Registration fee cannot be null");
        if (newFee.signum() < 0) {
            throw new IllegalArgumentException("Registration fee cannot be negative");
        }
        defaultRegistrationFee = newFee;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof PatientRegistration that)) return false;
        return receptionist.getId() == that.receptionist.getId() &&
               patient.getId() == that.patient.getId() &&
               Objects.equals(registrationDate, that.registrationDate);
    }

    @Override
    public int hashCode() {
        return Objects.hash(receptionist.getId(), patient.getId(), registrationDate);
    }

    @Override
    public String toString() {
        return "PatientRegistration{" +
                "receptionistId=" + receptionist.getId() +
                ", receptionist='" + receptionist.getName() + " " + receptionist.getSurname() + '\'' +
                ", patientId=" + patient.getId() +
                ", patient='" + patient.getName() + " " + patient.getSurname() + '\'' +
                ", registrationDate=" + registrationDate +
                ", registrationFee=" + registrationFee +
                '}';
    }

}
