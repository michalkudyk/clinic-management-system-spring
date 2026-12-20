package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.validation.constraints.FutureOrPresent;
import jakarta.validation.constraints.NotBlank;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Objects;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PublicInsurance {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    private static final BigDecimal PUBLIC_INSURANCE_PAYMENT_RATE = new BigDecimal("0.20");

    @NotBlank
    private String insuranceNumber;

    @FutureOrPresent
    private LocalDate validUntil;

    @OneToOne(mappedBy = "publicInsurance")
    private Insurance insurance;

    PublicInsurance(Insurance insurance, String insuranceNumber, LocalDate validUntil) {
        this.insurance = Objects.requireNonNull(insurance, "Insurance cannot be null");
        this.insuranceNumber = validateText(insuranceNumber);
        this.validUntil = Objects.requireNonNull(validUntil, "Valid until date cannot be null");
        if (!isValid()) {
            throw new IllegalArgumentException("Valid until date cannot be in the past");
        }
    }

    private static String validateText(String value) {
        Objects.requireNonNull(value, "Insurance number" + " cannot be null");
        String trimmedValue = value.trim();
        if (trimmedValue.isEmpty()) {
            throw new IllegalArgumentException("Insurance number" + " cannot be empty");
        }
        return trimmedValue;
    }

    public boolean isValid() {
        return !validUntil.isBefore(LocalDate.now());
    }

    public String getName() {
        return "Public insurance";
    }

    public BigDecimal getPatientPaymentRate() {
        if (!isValid()) {
            return BigDecimal.ONE;
        }
        return PUBLIC_INSURANCE_PAYMENT_RATE;
    }

    void detachFromInsurance(Insurance insurance) {
        if (Insurance.isSameInsurance(this.insurance, insurance)) {
            this.insurance = null;
        }
    }

    @Override
    public String toString() {
        return "PublicInsurance{" +
                "insuranceNumber='" + insuranceNumber + '\'' +
                ", validUntil=" + validUntil +
                ", valid=" + isValid() +
                ", patientPaymentRate=" + getPatientPaymentRate() +
                '}';
    }
}
