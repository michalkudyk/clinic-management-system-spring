package pl.pjatk.mas.clinic.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.Inheritance;
import jakarta.persistence.InheritanceType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import jakarta.validation.constraints.PositiveOrZero;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.Period;
import java.util.*;

@Entity
@Inheritance(strategy = InheritanceType.JOINED)
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public abstract class Staff implements UserType {

    @Id
    private Long id;

    @OneToOne(optional = false, fetch = FetchType.LAZY, cascade = {CascadeType.PERSIST, CascadeType.MERGE})
    @MapsId
    @JoinColumn(name = "id", nullable = false)
    @NotNull
    private User user;

    @Getter
    @PositiveOrZero
    private BigDecimal baseSalary;

    @Getter
    @PastOrPresent
    private LocalDate hiringDate;

    @Getter
    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "department_id")
    private Department department;

    @OneToMany(mappedBy = "staff", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<WorkSchedule> schedules = new HashSet<>();

    protected Staff(
        User user,
        BigDecimal baseSalary,
        LocalDate hiringDate
    ) {
        this.user = Objects.requireNonNull(user, "User cannot be null");
        this.baseSalary = validateSalary(baseSalary);
        this.hiringDate = Objects.requireNonNull(hiringDate);
        if (this.hiringDate.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Hiring date cannot be in the future");
        }
    }

    @Override
    public User getUser() {
        return user;
    }

    @Override
    public UserRole getUserRole() {
        return UserRole.STAFF;
    }

    void addWorkSchedule(WorkSchedule schedule) {
        if (schedule != null) {
            schedules.add(schedule);
        }
    }

    public Set<WorkSchedule> getSchedules() {
        return Collections.unmodifiableSet(schedules);
    }

    public Long getEntityId() {
        return id;
    }

    void changeBaseSalary(BigDecimal baseSalary) {
        this.baseSalary = validateSalary(baseSalary);
    }

    void assignDepartment(Department department) {
        this.department = department;
    }

    public BigDecimal calculateSalary() {
        var yearsWorked = Period.between(hiringDate, LocalDate.now()).getYears();
        var bonus = BigDecimal.ONE.add(new BigDecimal("0.05").multiply(BigDecimal.valueOf(yearsWorked)));
        return baseSalary.multiply(bonus).setScale(2, RoundingMode.HALF_UP);
    }

    private static BigDecimal validateSalary(BigDecimal salary) {
        Objects.requireNonNull(salary, "Base salary cannot be null");
        if (salary.signum() < 0) {
            throw new IllegalArgumentException("Base salary cannot be negative");
        }
        return salary;
    }

}
