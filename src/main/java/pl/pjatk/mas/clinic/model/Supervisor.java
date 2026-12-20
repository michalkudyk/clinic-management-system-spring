package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Min;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Supervisor extends Staff implements SupervisorRole {

    @Min(1)
    @Column(nullable = false)
    private int officeNumber;

    @DecimalMin("0.0")
    private BigDecimal bonusPercentage;

    public Supervisor(
        User user,
        BigDecimal baseSalary,
        LocalDate hiringDate,
        int officeNumber,
        BigDecimal bonusPercentage
    ) {
        super(user, baseSalary, hiringDate);
        this.officeNumber = validateOfficeNumber(officeNumber);
        this.bonusPercentage = validateBonusPercentage(bonusPercentage);
        user.addUserType(this);
    }

    @Transient
    @Override
    public Optional<BigDecimal> getBonusPercentage() {
        return Optional.ofNullable(bonusPercentage);
    }

    @Override
    public BigDecimal calculateSalary() {
        return applySupervisorBonus(super.calculateSalary());
    }

    private static int validateOfficeNumber(int officeNumber) {
        if (officeNumber <= 0) {
            throw new IllegalArgumentException("Office number must be positive");
        }
        return officeNumber;
    }

    private static BigDecimal validateBonusPercentage(BigDecimal bonusPercentage) {
        if (bonusPercentage == null) {
            return null;
        }
        if (bonusPercentage.signum() < 0) {
            throw new IllegalArgumentException("Bonus percentage cannot be negative");
        }
        return bonusPercentage;
    }
}
