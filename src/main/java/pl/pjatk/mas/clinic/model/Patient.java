package pl.pjatk.mas.clinic.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(name = "patient")
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Patient implements UserType {

    @Getter
    private static final int ADULT_AGE = 18;
    @Getter
    private static final int SENIOR_AGE = 65;
    private static final BigDecimal MINOR_DISCOUNT_RATE = new BigDecimal("0.10");
    private static final BigDecimal SENIOR_DISCOUNT_RATE = new BigDecimal("0.20");

    @Id
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @MapsId
    @JoinColumn(name = "id", nullable = false)
    @NotNull
    private User user;

    @PositiveOrZero
    private BigDecimal financialBalance;

    @Getter
    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "insurance_id", nullable = false, unique = true)
    @NotNull
    private Insurance insurance;

    @Getter
    @OneToOne(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true)
    private PatientRegistration registration;

    @OneToMany(mappedBy = "patient", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<MedicalRecord> medicalRecords = new HashSet<>();

    @OneToMany(mappedBy = "patient", fetch = FetchType.LAZY)
    private Set<Appointment> appointments = new HashSet<>();

    public Patient(User user) {
        this.user = Objects.requireNonNull(user);
        this.financialBalance = BigDecimal.ZERO;
        setInsurance(Insurance.createDefaultFor(this));
        user.addUserType(this);
    }

    @Override
    public User getUser() {
        return user;
    }

    @Override
    public UserRole getUserRole() {
        return UserRole.PATIENT;
    }

    public void changeToPrivateInsurance() {
        changeToPrivateInsurance(BigDecimal.ZERO, false);
    }

    public void changeToPrivateInsurance(BigDecimal privateDiscountRate, boolean hasEmployeeDiscount) {
        insurance.changeToPrivateInsurance(privateDiscountRate, hasEmployeeDiscount);
    }

    public void changeToPublicInsurance(String insuranceNumber, LocalDate validUntil) {
        insurance.changeToPublicInsurance(insuranceNumber, validUntil);
    }

    public void resetInsuranceToDefault() {
        setInsurance(Insurance.createDefaultFor(this));
    }

    public void setInsurance(Insurance insurance) {
        Insurance newInsurance = Objects.requireNonNull(insurance, "Insurance cannot be null");
        newInsurance.validateExactlyOneInsuranceType();
        if (this.insurance == newInsurance) {
            newInsurance.assignPatient(this);
            return;
        }
        if (this.insurance != null) {
            this.insurance.clearPatient(this);
        }
        this.insurance = newInsurance;
        newInsurance.assignPatient(this);
    }

    public BigDecimal calculateRegistrationFee(BigDecimal baseFee) {
        Objects.requireNonNull(baseFee, "Base fee cannot be null");
        if (baseFee.signum() < 0) {
            throw new IllegalArgumentException("Base fee cannot be negative");
        }

        BigDecimal feeAfterAgeDiscount = baseFee.multiply(BigDecimal.ONE.subtract(getAgeDiscountRate()));
        return insurance.calculateFee(feeAfterAgeDiscount.setScale(2, RoundingMode.HALF_UP));
    }

    public boolean isMinor() {
        return getAge() < ADULT_AGE;
    }

    public boolean isSenior() {
        return getAge() >= SENIOR_AGE;
    }

    private BigDecimal getAgeDiscountRate() {
        if (isMinor()) {
            return MINOR_DISCOUNT_RATE;
        }
        if (isSenior()) {
            return SENIOR_DISCOUNT_RATE;
        }
        return BigDecimal.ZERO;
    }

    void addMedicalRecord(MedicalRecord record) {
        if(record != null) {
            medicalRecords.add(record);
        }
    }

    void addAppointment(Appointment appointment) {
        if (appointment != null) {
            appointments.add(appointment);
        }
    }

    void setRegistration(PatientRegistration registration) {
        if (registration != null) {
            if (this.registration != null && this.registration != registration) {
                throw new IllegalStateException("Patient is already registered");
            }
            this.registration = registration;
        }
    }

    void removeRegistration(PatientRegistration registration) {
        if (this.registration == registration) {
            this.registration = null;
            registration.getReceptionist().removeRegistration(registration);
        }
    }

    public boolean isRegistered() {
        return registration != null;
    }

    public Long getEntityId() {
        return id;
    }

    public BigDecimal getFinancialBalance() {
        return new BigDecimal(String.valueOf(financialBalance));
    }

   public void changeBalance(BigDecimal change) {
        Objects.requireNonNull(change, "Balance change cannot be null");
        this.financialBalance = this.financialBalance.add(change);
   }

    public Set<MedicalRecord> getMedicalRecords() {
        return Collections.unmodifiableSet(medicalRecords);
    }

    public Set<Appointment> getAppointments() {
        return Collections.unmodifiableSet(appointments);
    }

    @Override
    public String toString() {
        return "Patient" +
                "\n id=" + getId() +
                "\n name='" + getName() + " " + getSurname() + '\'' +
                "\n age=" + getAge() +
                "\n balance=" + financialBalance +
                "\n registered=" + isRegistered() +
                "\n medicalRecordsCount=" + medicalRecords.size();
    }

}
