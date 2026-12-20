package pl.pjatk.mas.clinic.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkSchedule {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @NotNull
    private Staff staff;

    @NotNull
    private LocalDate validFrom;

    private LocalDate validTo;

    @OneToMany(mappedBy = "schedule", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<WorkDay> workDays = new LinkedHashSet<>();

    public WorkSchedule(Staff staff, LocalDate startDate) {
        this.validFrom = Objects.requireNonNull(startDate, "Start date cannot be null");
        this.staff = Objects.requireNonNull(staff, "Member of staff cannot be null");
        staff.addWorkSchedule(this);
    }

    public void addWorkDay(Day day, LocalTime startTime, LocalTime endTime) {
        var workDay =  new WorkDay(this, day, startTime, endTime);
        workDays.add(workDay);
    }

    public void removeWorkDay(WorkDay workDay) {
        if (workDay != null && workDay.getSchedule() == this) {
            workDays.remove(workDay);
        }
    }

    public void invalidateSchedule(LocalDate endDate) {
        Objects.requireNonNull(endDate, "End date cannot be null");
        if (endDate.isBefore(validFrom)) {
            throw new IllegalArgumentException("End date cannot be before start date");
        }
        this.validTo = endDate;
    }

    public Set<WorkDay> getWorkDays() {
        return Collections.unmodifiableSet(workDays);
    }

    public Long getEntityId() {
        return id;
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof WorkSchedule that)) return false;
        return Objects.equals(staff.getId(), that.staff.getId()) && Objects.equals(validFrom, that.validFrom);
    }

    @Override
    public int hashCode() {
        return Objects.hash(staff.getId(), validFrom);
    }

    @Override
    public String toString() {
        return "WorkSchedule{" +
                "staffId=" + staff.getId() +
                ", staff='" + staff.getName() + " " + staff.getSurname() + '\'' +
                ", validFrom=" + validFrom +
                ", validTo=" + validTo +
                ", workDays=" + workDays +
                '}';
    }
}
