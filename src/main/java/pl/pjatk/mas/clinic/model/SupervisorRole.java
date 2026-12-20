package pl.pjatk.mas.clinic.model;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

public interface SupervisorRole {

    int getOfficeNumber();

    Optional<BigDecimal> getBonusPercentage();

    BigDecimal calculateSalary();

    default void hireStaff(Staff staff, BigDecimal salary) {
        Objects.requireNonNull(staff, "Staff cannot be null").changeBaseSalary(salary);
    }

    default void assignStaffToDept(Staff staff, Department department) {
        Objects.requireNonNull(department, "Department cannot be null")
            .addStaff(Objects.requireNonNull(staff, "Staff cannot be null"));
    }

    default void removeStaffFromDept(Staff staff, Department department) {
        Objects.requireNonNull(department, "Department cannot be null")
            .removeStaff(Objects.requireNonNull(staff, "Staff cannot be null"));
    }

    default void terminateEmployment(Staff staff) {
        Staff terminatedStaff = Objects.requireNonNull(staff, "Staff cannot be null");
        Department department = terminatedStaff.getDepartment();
        if (department != null) {
            department.removeStaff(terminatedStaff);
        }
        terminatedStaff.getSchedules()
                       .forEach(schedule -> schedule.invalidateSchedule(LocalDate.now()));
        terminatedStaff.changeBaseSalary(BigDecimal.ZERO);
    }

    default BigDecimal applySupervisorBonus(BigDecimal baseSalary) {
        BigDecimal salary = Objects.requireNonNull(baseSalary, "Base salary cannot be null");
        return getBonusPercentage()
            .map(percent -> salary.multiply(BigDecimal.ONE.add(percent)).setScale(2, RoundingMode.HALF_UP))
            .orElse(salary);
    }
}
