package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.OneToOne;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.math.BigDecimal;
import java.util.Objects;

@Entity
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class PrivateInsurance {

    @Getter
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Setter
    private boolean hasEmployeeDiscount;
    private static final BigDecimal PRIVATE_PAYMENT_RATE = BigDecimal.ONE;
    private static final BigDecimal EMPLOYEE_DISCOUNT_RATE = new BigDecimal("0.30");

    @Getter
    @DecimalMin("0.0")
    @DecimalMax("1.0")
    private BigDecimal privateDiscountRate;

    @Getter
    @OneToOne(mappedBy = "privateInsurance")
    private Insurance insurance;

    PrivateInsurance(Insurance insurance, BigDecimal privateDiscountRate, boolean hasEmployeeDiscount) {
        this.insurance = Objects.requireNonNull(insurance, "Insurance cannot be null");
        this.privateDiscountRate = validateDiscountRate(privateDiscountRate);
        this.hasEmployeeDiscount = hasEmployeeDiscount;
    }

    private static BigDecimal validateDiscountRate(BigDecimal privateDiscountRate) {
        Objects.requireNonNull(privateDiscountRate, "Private discount rate cannot be null");
        if (privateDiscountRate.compareTo(BigDecimal.ZERO) < 0 ||
            privateDiscountRate.compareTo(BigDecimal.ONE) > 0) {
            throw new IllegalArgumentException("Private discount rate must be between 0 and 1");
        }
        return privateDiscountRate;
    }

    public String getName() {
        return "Private insurance";
    }

    public BigDecimal getPatientPaymentRate() {
        BigDecimal totalDiscountRate = getTotalDiscountRate();
        return PRIVATE_PAYMENT_RATE.subtract(totalDiscountRate);
    }

    public BigDecimal getEmployeeDiscountRate() {
        if (hasEmployeeDiscount()) {
            return EMPLOYEE_DISCOUNT_RATE;
        }
        return BigDecimal.ZERO;
    }

    public BigDecimal getTotalDiscountRate() {
        BigDecimal total = privateDiscountRate.add(getEmployeeDiscountRate());
        if (total.compareTo(BigDecimal.ONE) > 0) {
            return BigDecimal.ONE;
        }
        return total;
    }

    public boolean hasEmployeeDiscount() {
        return hasEmployeeDiscount;
    }

    void detachFromInsurance(Insurance insurance) {
        if (Insurance.isSameInsurance(this.insurance, insurance)) {
            this.insurance = null;
        }
    }

    @Override
    public String toString() {
        return "PrivateInsurance{" +
                "patientPaymentRate=" + getPatientPaymentRate() +
                ", privateDiscountRate=" + privateDiscountRate +
                ", employeeDiscount=" + hasEmployeeDiscount() +
                ", employeeDiscountRate=" + getEmployeeDiscountRate() +
                '}';
    }
}
