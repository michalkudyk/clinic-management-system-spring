package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Transient;
import jakarta.validation.constraints.DecimalMin;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class DoctorSupervisor extends Doctor implements SupervisorRole {

    @DecimalMin("0.0")
    private BigDecimal bonusPercentage;

    public DoctorSupervisor(
        User user,
        BigDecimal baseSalary,
        LocalDate hiringDate,
        int officeNumber,
        String medicalLicenseNumber,
        BigDecimal consultationFee,
        BigDecimal bonusPercentage
    ) {
        super(user, baseSalary, hiringDate, officeNumber, medicalLicenseNumber, consultationFee);
        this.bonusPercentage = validateBonusPercentage(bonusPercentage);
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
