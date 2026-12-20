package pl.pjatk.mas.clinic.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class WorkScheduleTest {

    private static final LocalDate START = LocalDate.now().minusMonths(1);

    private Doctor doctor;
    private WorkSchedule schedule;

    @BeforeEach
    void setUp() {
        doctor = TestFixtures.doctor(new BigDecimal("10000.00"), LocalDate.now().minusYears(1));
        schedule = new WorkSchedule(doctor, START);
    }

    @Test
    void newScheduleIsOpenEndedAndRegisteredInStaff() {
        assertThat(schedule.getValidFrom()).isEqualTo(START);
        assertThat(schedule.getValidTo()).isNull();
        assertThat(schedule.getStaff()).isSameAs(doctor);
        assertThat(doctor.getSchedules()).containsExactly(schedule);
    }

    @Test
    void scheduleRequiresStartDateAndStaff() {
        assertThatThrownBy(() -> new WorkSchedule(doctor, null))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> new WorkSchedule(null, START))
            .isInstanceOf(NullPointerException.class);
    }

    @Nested
    class InvalidateSchedule {

        @Test
        void endDateAfterStartDateIsAccepted() {
            LocalDate end = START.plusDays(10);

            schedule.invalidateSchedule(end);

            assertThat(schedule.getValidTo()).isEqualTo(end);
        }

        @Test
        void endDateEqualToStartDateIsAccepted() {
            schedule.invalidateSchedule(START);

            assertThat(schedule.getValidTo()).isEqualTo(START);
        }

        @Test
        void endDateBeforeStartDateIsRejected() {
            assertThatThrownBy(() -> schedule.invalidateSchedule(START.minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
            assertThat(schedule.getValidTo()).isNull();
        }

        @Test
        void nullEndDateIsRejected() {
            assertThatThrownBy(() -> schedule.invalidateSchedule(null))
                .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class WorkDays {

        @Test
        void validWorkDayIsAdded() {
            schedule.addWorkDay(Day.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0));

            assertThat(schedule.getWorkDays()).hasSize(1);
            WorkDay workDay = schedule.getWorkDays().iterator().next();
            assertThat(workDay.getDayOfTheWeek()).isEqualTo(Day.MONDAY);
            assertThat(workDay.getStartTime()).isEqualTo(LocalTime.of(8, 0));
            assertThat(workDay.getEndTime()).isEqualTo(LocalTime.of(16, 0));
            assertThat(workDay.getSchedule()).isSameAs(schedule);
        }

        @Test
        void endTimeBeforeStartTimeIsRejected() {
            assertThatThrownBy(() -> schedule.addWorkDay(Day.MONDAY, LocalTime.of(16, 0), LocalTime.of(8, 0)))
                .isInstanceOf(IllegalArgumentException.class);
            assertThat(schedule.getWorkDays()).isEmpty();
        }

        @Test
        void endTimeEqualToStartTimeIsRejected() {
            assertThatThrownBy(() -> schedule.addWorkDay(Day.TUESDAY, LocalTime.NOON, LocalTime.NOON))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void missingDayOrHoursAreRejected() {
            assertThatThrownBy(() -> schedule.addWorkDay(null, LocalTime.of(8, 0), LocalTime.of(16, 0)))
                .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> schedule.addWorkDay(Day.MONDAY, null, LocalTime.of(16, 0)))
                .isInstanceOf(NullPointerException.class);
            assertThatThrownBy(() -> schedule.addWorkDay(Day.MONDAY, LocalTime.of(8, 0), null))
                .isInstanceOf(NullPointerException.class);
        }

        @Test
        void onlyOneWorkDayPerWeekdayIsKept() {
            schedule.addWorkDay(Day.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0));
            schedule.addWorkDay(Day.MONDAY, LocalTime.of(10, 0), LocalTime.of(12, 0));
            schedule.addWorkDay(Day.FRIDAY, LocalTime.of(10, 0), LocalTime.of(12, 0));

            assertThat(schedule.getWorkDays()).hasSize(2);
            assertThat(schedule.getWorkDays())
                .filteredOn(workDay -> workDay.getDayOfTheWeek() == Day.MONDAY)
                .singleElement()
                .extracting(WorkDay::getStartTime)
                .isEqualTo(LocalTime.of(8, 0));
        }

        @Test
        void workDayCanBeRemoved() {
            schedule.addWorkDay(Day.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0));
            WorkDay monday = schedule.getWorkDays().iterator().next();

            schedule.removeWorkDay(monday);

            assertThat(schedule.getWorkDays()).isEmpty();
        }

        @Test
        void workDaysCollectionIsReadOnly() {
            schedule.addWorkDay(Day.MONDAY, LocalTime.of(8, 0), LocalTime.of(16, 0));
            WorkDay monday = schedule.getWorkDays().iterator().next();

            assertThatThrownBy(() -> schedule.getWorkDays().remove(monday))
                .isInstanceOf(UnsupportedOperationException.class);
        }
    }
}
