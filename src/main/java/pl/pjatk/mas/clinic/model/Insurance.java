package pl.pjatk.mas.clinic.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.AssertTrue;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Insurance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @OneToOne(mappedBy = "insurance")
    private Patient patient;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "private_insurance_id", unique = true)
    private PrivateInsurance privateInsurance;

    @OneToOne(cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    @JoinColumn(name = "public_insurance_id", unique = true)
    private PublicInsurance publicInsurance;

    public String getName() {
        validateExactlyOneInsuranceType();
        return isPrivate() ? "Private insurance" : "Public insurance";
    }

    public BigDecimal getPatientPaymentRate() {
        validateExactlyOneInsuranceType();
        if (isPrivate()) {
            return privateInsurance.getPatientPaymentRate();
        }
        return publicInsurance.getPatientPaymentRate();
    }

    public BigDecimal calculateFee(BigDecimal baseFee) {
        Objects.requireNonNull(baseFee, "Base fee cannot be null");
        if (baseFee.signum() < 0) {
            throw new IllegalArgumentException("Base fee cannot be negative");
        }
        return baseFee.multiply(getPatientPaymentRate())
            .setScale(2, RoundingMode.HALF_UP);
    }

    public void changeToPrivateInsurance(BigDecimal privateDiscountRate, boolean hasEmployeeDiscount) {
        clearCurrentInsuranceType();
        this.privateInsurance = new PrivateInsurance(this, privateDiscountRate, hasEmployeeDiscount);
        this.publicInsurance = null;
        validateExactlyOneInsuranceType();
    }

    public void changeToPublicInsurance(String insuranceNumber, LocalDate validUntil) {
        clearCurrentInsuranceType();
        this.publicInsurance = new PublicInsurance(this, insuranceNumber, validUntil);
        this.privateInsurance = null;
        validateExactlyOneInsuranceType();
    }

    public boolean isPrivate() {
        return privateInsurance != null;
    }

    public boolean isPublic() {
        return publicInsurance != null;
    }

    @Transient
    @AssertTrue(message = "Insurance must contain exactly one insurance type")
    public boolean hasExactlyOneInsuranceType() {
        return privateInsurance != null ^ publicInsurance != null;
    }

    public void validateExactlyOneInsuranceType() {
        if (!hasExactlyOneInsuranceType()) {
            throw new IllegalStateException("Insurance must contain exactly one insurance type");
        }
    }

    public static Insurance createPrivateInsurance(BigDecimal privateDiscountRate, boolean hasEmployeeDiscount) {
        Insurance insurance = new Insurance();
        insurance.changeToPrivateInsurance(privateDiscountRate, hasEmployeeDiscount);
        return insurance;
    }

    public static Insurance createPublicInsurance(String insuranceNumber, LocalDate validUntil) {
        Insurance insurance = new Insurance();
        insurance.changeToPublicInsurance(insuranceNumber, validUntil);
        return insurance;
    }

    public static Insurance createDefaultFor(Patient patient) {
        Objects.requireNonNull(patient, "Patient cannot be null");
        int age = patient.getAge();
        if (age < Patient.getADULT_AGE()) {
            return createPublicInsurance(
                "Minor" + createInsuranceNumber(patient),
                LocalDate.now().plusYears(1)
            );
        } else if (age >= Patient.getSENIOR_AGE()) {
            return createPublicInsurance(
                "SENIOR-" + createInsuranceNumber(patient),
                LocalDate.now().plusYears(1)
            );
        }
        return createPrivateInsurance(BigDecimal.ZERO, false);
    }

    private void clearCurrentInsuranceType() {
        if (privateInsurance != null) {
            privateInsurance.detachFromInsurance(this);
            privateInsurance = null;
        }
        if (publicInsurance != null) {
            publicInsurance.detachFromInsurance(this);
            publicInsurance = null;
        }
    }

    static boolean isSameInsurance(Insurance first, Insurance second) {
        if (first == second) {
            return true;
        }
        if (first == null || second == null || first.getId() == null || second.getId() == null) {
            return false;
        }
        return Objects.equals(first.getId(), second.getId());
    }

    private static String createInsuranceNumber(Patient patient) {
        return patient.getName().replaceAll("\\s+", "") + "-" + patient.getEmail();
    }

    void assignPatient(Patient patient) {
        if (patient != null && this.patient != null && this.patient != patient) {
            throw new IllegalStateException("Insurance is already assigned to another patient");
        }
        this.patient = patient;
    }

    void clearPatient(Patient patient) {
        if (this.patient == patient) {
            this.patient = null;
        }
    }
}
