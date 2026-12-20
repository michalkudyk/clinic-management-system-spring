package pl.pjatk.mas.clinic.service;

import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pl.pjatk.mas.clinic.model.Address;
import pl.pjatk.mas.clinic.model.Appointment;
import pl.pjatk.mas.clinic.model.Day;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.Patient;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.Status;
import pl.pjatk.mas.clinic.model.User;
import pl.pjatk.mas.clinic.model.WorkSchedule;
import pl.pjatk.mas.clinic.repository.AppointmentRepository;
import pl.pjatk.mas.clinic.repository.DoctorRepository;
import pl.pjatk.mas.clinic.repository.PatientRepository;
import pl.pjatk.mas.clinic.repository.ReceptionistRepository;
import pl.pjatk.mas.clinic.repository.WorkScheduleRepository;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Integration tests on the in-memory H2 database (src/test/resources/application.properties).
 * Every test runs in its own transaction which is rolled back afterwards.
 */
@SpringBootTest
@Transactional
class AppointmentServiceIntegrationTest {

    private static final LocalTime WORK_START = LocalTime.of(8, 0);
    private static final LocalTime WORK_END = LocalTime.of(10, 0);

    /** Always strictly in the future, so slot generation is not affected by the current time. */
    private static final LocalDate NEXT_MONDAY = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY));
    private static final LocalDate NEXT_SATURDAY = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SATURDAY));
    private static final LocalDate NEXT_SUNDAY = LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.SUNDAY));
    /** Start of a future schedule which replaces the current one. */
    private static final LocalDate FUTURE_SCHEDULE_START = NEXT_MONDAY.plusWeeks(1);

    @Autowired
    private AppointmentService appointmentService;
    @Autowired
    private DoctorRepository doctorRepository;
    @Autowired
    private PatientRepository patientRepository;
    @Autowired
    private ReceptionistRepository receptionistRepository;
    @Autowired
    private WorkScheduleRepository workScheduleRepository;
    @Autowired
    private AppointmentRepository appointmentRepository;
    @Autowired
    private EntityManager entityManager;

    private Long doctorId;
    private Long patientId;
    private Long secondPatientId;
    private Long receptionistId;

    @BeforeEach
    void setUp() {
        Doctor doctor = doctorRepository.save(new Doctor(
            user("Test", "Doctor", "test.doctor@example.com"),
            new BigDecimal("10000.00"),
            LocalDate.now().minusYears(2),
            301,
            "MED-TEST-301",
            new BigDecimal("150.00")
        ));

        WorkSchedule expired = new WorkSchedule(doctor, LocalDate.now().minusDays(90));
        addWeekdays(expired, LocalTime.of(14, 0), LocalTime.of(18, 0));
        expired.invalidateSchedule(LocalDate.now().minusDays(31));
        workScheduleRepository.save(expired);

        WorkSchedule current = new WorkSchedule(doctor, LocalDate.now().minusDays(30));
        addWeekdays(current, WORK_START, WORK_END);
        workScheduleRepository.save(current);

        WorkSchedule future = new WorkSchedule(doctor, FUTURE_SCHEDULE_START);
        future.addWorkDay(Day.MONDAY, LocalTime.of(12, 0), LocalTime.of(13, 0));
        workScheduleRepository.save(future);

        Patient patient = patientRepository.save(new Patient(user("Test", "Patient", "test.patient@example.com")));
        Patient secondPatient = patientRepository.save(new Patient(user("Other", "Patient", "other.patient@example.com")));
        Receptionist receptionist = receptionistRepository.save(new Receptionist(
            user("Test", "Receptionist", "test.receptionist@example.com"),
            new BigDecimal("5000.00"),
            LocalDate.now().minusYears(1),
            9,
            "909"
        ));

        entityManager.flush();

        doctorId = doctor.getEntityId();
        patientId = patient.getEntityId();
        secondPatientId = secondPatient.getEntityId();
        receptionistId = receptionist.getEntityId();
    }

    @Nested
    class FindAvailableHours {

        @Test
        void returnsThirtyMinuteSlotsFromActiveSchedule() {
            assertThat(appointmentService.findAvailableHours(doctorId, NEXT_MONDAY))
                .containsExactly(
                    LocalTime.of(8, 0),
                    LocalTime.of(8, 30),
                    LocalTime.of(9, 0),
                    LocalTime.of(9, 30)
                );
        }

        @Test
        void skipsOccupiedSlots() {
            book(patientId, NEXT_MONDAY, LocalTime.of(8, 30));

            assertThat(appointmentService.findAvailableHours(doctorId, NEXT_MONDAY))
                .containsExactly(LocalTime.of(8, 0), LocalTime.of(9, 0), LocalTime.of(9, 30));
        }

        @Test
        void slotsOfOtherDaysAreNotAffected() {
            book(patientId, NEXT_MONDAY, LocalTime.of(8, 30));

            assertThat(appointmentService.findAvailableHours(doctorId, NEXT_MONDAY.plusDays(1)))
                .contains(LocalTime.of(8, 30))
                .hasSize(4);
        }

        @Test
        void newestValidScheduleWinsOverOlderOne() {
            assertThat(appointmentService.findAvailableHours(doctorId, FUTURE_SCHEDULE_START))
                .containsExactly(LocalTime.of(12, 0), LocalTime.of(12, 30));
        }

        @Test
        void dayMissingInActiveScheduleIsRejected() {
            assertThatThrownBy(() -> appointmentService.findAvailableHours(doctorId, FUTURE_SCHEDULE_START.plusDays(1)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does not work");
        }

        @Test
        void doctorsDayOffIsRejected() {
            assertThatThrownBy(() -> appointmentService.findAvailableHours(doctorId, NEXT_SATURDAY))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does not work");
            assertThatThrownBy(() -> appointmentService.findAvailableHours(doctorId, NEXT_SUNDAY))
                .isInstanceOf(IllegalStateException.class);
        }

        @Test
        void pastDateIsRejected() {
            assertThatThrownBy(() -> appointmentService.findAvailableHours(doctorId, LocalDate.now().minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("past");
        }

        @Test
        void unknownDoctorIsRejected() {
            assertThatThrownBy(() -> appointmentService.findAvailableHours(-1L, NEXT_MONDAY))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Doctor not found");
        }
    }

    @Nested
    class ScheduleAppointment {

        @Test
        void validAppointmentIsSavedAsScheduled() {
            Appointment appointment = appointmentService.scheduleAppointment(
                patientId, doctorId, receptionistId, NEXT_MONDAY, LocalTime.of(9, 30), "  Kontrola  "
            );
            entityManager.flush();
            entityManager.clear();

            Appointment saved = appointmentRepository.findById(appointment.getEntityId()).orElseThrow();
            assertThat(saved.getStatus()).isEqualTo(Status.SCHEDULED);
            assertThat(saved.getDate()).isEqualTo(NEXT_MONDAY.atTime(9, 30));
            assertThat(saved.getDescription()).isEqualTo("Kontrola");
            assertThat(saved.getDoctor().getEntityId()).isEqualTo(doctorId);
            assertThat(saved.getPatient().getEntityId()).isEqualTo(patientId);
            assertThat(saved.getReceptionist().getEntityId()).isEqualTo(receptionistId);
        }

        @Test
        void appointmentInThePastIsRejected() {
            LocalDate lastMonday = LocalDate.now().with(TemporalAdjusters.previous(DayOfWeek.MONDAY));

            assertThatThrownBy(() -> book(patientId, lastMonday, LocalTime.of(8, 0)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("past");
        }

        @Test
        void appointmentOnDoctorsDayOffIsRejected() {
            assertThatThrownBy(() -> book(patientId, NEXT_SATURDAY, LocalTime.of(8, 0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("does not work");
        }

        @Test
        void appointmentBeforeWorkingHoursIsRejected() {
            assertThatThrownBy(() -> book(patientId, NEXT_MONDAY, LocalTime.of(7, 30)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("outside");
        }

        @Test
        void appointmentEndingAfterWorkingHoursIsRejected() {
            assertThatThrownBy(() -> book(patientId, NEXT_MONDAY, WORK_END))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("outside");
        }

        @Test
        void appointmentOutsideThirtyMinuteGridIsRejected() {
            assertThatThrownBy(() -> book(patientId, NEXT_MONDAY, LocalTime.of(8, 15)))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("not an available appointment slot");
        }

        @Test
        void collisionWithActiveAppointmentIsRejected() {
            book(patientId, NEXT_MONDAY, LocalTime.of(9, 0));

            assertThatThrownBy(() -> book(secondPatientId, NEXT_MONDAY, LocalTime.of(9, 0)))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already occupied");
            assertThat(appointmentRepository.findActiveForDoctorBetween(
                doctorRepository.getReferenceById(doctorId),
                NEXT_MONDAY.atStartOfDay(),
                NEXT_MONDAY.plusDays(1).atStartOfDay(),
                Status.CANCELED
            )).hasSize(1);
        }
    }

    @Nested
    class CancelAppointment {

        @Test
        void cancelChangesStatusToCanceled() {
            Long appointmentId = book(patientId, NEXT_MONDAY, LocalTime.of(8, 30)).getEntityId();

            Appointment canceled = appointmentService.cancelAppointment(appointmentId);
            entityManager.flush();
            entityManager.clear();

            assertThat(canceled.getStatus()).isEqualTo(Status.CANCELED);
            assertThat(appointmentRepository.findById(appointmentId).orElseThrow().getStatus())
                .isEqualTo(Status.CANCELED);
        }

        @Test
        void cancelReleasesSlotWhichCanBeBookedAgain() {
            LocalTime slot = LocalTime.of(8, 30);
            Long canceledId = book(patientId, NEXT_MONDAY, slot).getEntityId();
            assertThat(appointmentService.findAvailableHours(doctorId, NEXT_MONDAY)).doesNotContain(slot);

            appointmentService.cancelAppointment(canceledId);

            assertThat(appointmentService.findAvailableHours(doctorId, NEXT_MONDAY)).contains(slot);

            Appointment rebooked = book(secondPatientId, NEXT_MONDAY, slot);
            entityManager.flush();
            entityManager.clear();

            assertThat(rebooked.getEntityId()).isNotEqualTo(canceledId);
            assertThat(appointmentRepository.findById(rebooked.getEntityId()).orElseThrow().getStatus())
                .isEqualTo(Status.SCHEDULED);
            assertThat(appointmentRepository.findById(canceledId).orElseThrow().getStatus())
                .isEqualTo(Status.CANCELED);
            assertThat(appointmentService.findAvailableHours(doctorId, NEXT_MONDAY)).doesNotContain(slot);
        }

        @Test
        void cancelingAlreadyCanceledAppointmentFails() {
            Long appointmentId = book(patientId, NEXT_MONDAY, LocalTime.of(8, 0)).getEntityId();
            appointmentService.cancelAppointment(appointmentId);

            assertThatThrownBy(() -> appointmentService.cancelAppointment(appointmentId))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("already canceled");
        }

        @Test
        void cancelingCompletedAppointmentFails() {
            Appointment appointment = book(patientId, NEXT_MONDAY, LocalTime.of(8, 0));
            appointment.complete();
            entityManager.flush();

            assertThatThrownBy(() -> appointmentService.cancelAppointment(appointment.getEntityId()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("Completed");
            assertThat(appointmentRepository.findById(appointment.getEntityId()).orElseThrow().getStatus())
                .isEqualTo(Status.COMPLETED);
        }

        @Test
        void cancelingUnknownAppointmentFails() {
            assertThatThrownBy(() -> appointmentService.cancelAppointment(-1L))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Appointment not found");
        }
    }

    private Appointment book(Long patient, LocalDate date, LocalTime time) {
        return appointmentService.scheduleAppointment(patient, doctorId, receptionistId, date, time, "Test");
    }

    private static void addWeekdays(WorkSchedule schedule, LocalTime start, LocalTime end) {
        schedule.addWorkDay(Day.MONDAY, start, end);
        schedule.addWorkDay(Day.TUESDAY, start, end);
        schedule.addWorkDay(Day.WEDNESDAY, start, end);
        schedule.addWorkDay(Day.THURSDAY, start, end);
        schedule.addWorkDay(Day.FRIDAY, start, end);
    }

    private static User user(String name, String surname, String email) {
        User user = new User(name, surname, LocalDate.of(1985, 6, 15), email, new Address("Warsaw", "Testowa", 5));
        user.addPhoneNumber("+48500600700");
        return user;
    }
}
