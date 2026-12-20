package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Column;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalTime;
import java.util.Objects;

@Entity
@Table(name = "work_day")
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class WorkDay {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "schedule_id", nullable = false, updatable = false)
    @NotNull
    private WorkSchedule schedule;

    @Enumerated(EnumType.STRING)
    @Column(name = "weekday")
    @NotNull
    private Day dayOfTheWeek;

    @NotNull
    private LocalTime startTime;

    @NotNull
    private LocalTime endTime;

    WorkDay(WorkSchedule schedule, Day dayOfTheWeek, LocalTime startTime, LocalTime endTime) {
        this.schedule = Objects.requireNonNull(schedule);
        this.dayOfTheWeek = Objects.requireNonNull(dayOfTheWeek, "Day cannot be null");
        this.startTime = Objects.requireNonNull(startTime, "Start time cannot be null");
        this.endTime = Objects.requireNonNull(endTime, "End time cannot be null");

        if (!endTime.isAfter(startTime)) {
            throw new IllegalArgumentException("End time must be after start time");
        }
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof WorkDay workDay)) return false;
        return Objects.equals(schedule, workDay.schedule) && dayOfTheWeek == workDay.dayOfTheWeek;
    }

    @Override
    public int hashCode() {
        return Objects.hash(schedule, dayOfTheWeek);
    }

    @Override
    public String toString() {
        return "WorkDay{" +
                "dayOfTheWeek=" + dayOfTheWeek +
                ", startTime=" + startTime +
                ", endTime=" + endTime +
                '}';
    }
}
