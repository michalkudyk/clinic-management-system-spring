package pl.pjatk.mas.clinic.model;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class StaffSalaryTest {

    private static final BigDecimal BASE = new BigDecimal("10000.00");

    private static LocalDate yearsAgo(int years) {
        return LocalDate.now().minusYears(years);
    }

    @Nested
    class StaffAndDoctor {

        @Test
        void staffSalaryGrowsFivePercentPerYearOfService() {
            Staff staff = new Staff(TestFixtures.adultUser("Base"), BASE, yearsAgo(4)) {
            };

            assertThat(staff.calculateSalary()).isEqualByComparingTo("12000.00");
        }

        @Test
        void newlyHiredStaffGetsBaseSalary() {
            Staff staff = new Staff(TestFixtures.adultUser("Base"), BASE, LocalDate.now()) {
            };

            assertThat(staff.calculateSalary()).isEqualByComparingTo("10000.00");
        }

        @Test
        void doctorWithoutSpecializationsEarnsLikeStaff() {
            Doctor doctor = TestFixtures.doctor(BASE, yearsAgo(4));

            assertThat(doctor.calculateSalary()).isEqualByComparingTo("12000.00");
        }

        @Test
        void doctorGetsBonusForEverySpecialization() {
            Doctor doctor = TestFixtures.doctor(BASE, yearsAgo(4));
            doctor.addSpecialization(new Specialization("Cardiology"));
            doctor.addSpecialization(new Specialization("Internal medicine"));

            // 10000 * 1.20 + 2 * 500
            assertThat(doctor.calculateSalary()).isEqualByComparingTo("13000.00");
        }

        @Test
        void removingSpecializationRemovesBonus() {
            Doctor doctor = TestFixtures.doctor(BASE, LocalDate.now());
            Specialization cardiology = new Specialization("Cardiology");
            doctor.addSpecialization(cardiology);
            doctor.removeSpecialization(cardiology);

            assertThat(doctor.calculateSalary()).isEqualByComparingTo("10000.00");
            assertThat(cardiology.getDoctors()).isEmpty();
        }
    }

    @Nested
    class ReceptionistCommission {

        private static final BigDecimal REGISTRATION_FEE = new BigDecimal("200.00");

        @Test
        void receptionistWithoutRegistrationsEarnsBaseSalary() {
            Receptionist receptionist = TestFixtures.receptionist(new BigDecimal("5000.00"), LocalDate.now());

            assertThat(receptionist.calculateSalary()).isEqualByComparingTo("5000.00");
        }

        @Test
        void receptionistGetsTenPercentForPrivateAndFivePercentForPublicPatients() {
            Receptionist receptionist = TestFixtures.receptionist(new BigDecimal("5000.00"), LocalDate.now());
            Patient privatePatient = TestFixtures.patientAged(30);
            Patient publicPatient = TestFixtures.patientAged(70);

            new PatientRegistration(receptionist, privatePatient, LocalDate.now(), REGISTRATION_FEE);
            new PatientRegistration(receptionist, publicPatient, LocalDate.now(), REGISTRATION_FEE);

            assertThat(privatePatient.getInsurance().isPrivate()).isTrue();
            assertThat(publicPatient.getInsurance().isPublic()).isTrue();
            // 5000 + 200 * 0.10 + 200 * 0.05
            assertThat(receptionist.calculateSalary()).isEqualByComparingTo("5030.00");
        }

        @Test
        void commissionFollowsCurrentInsuranceOfPatient() {
            Receptionist receptionist = TestFixtures.receptionist(new BigDecimal("5000.00"), LocalDate.now());
            Patient patient = TestFixtures.patientAged(30);
            new PatientRegistration(receptionist, patient, LocalDate.now(), REGISTRATION_FEE);

            patient.changeToPublicInsurance("NFZ-1", LocalDate.now().plusYears(1));

            assertThat(receptionist.calculateSalary()).isEqualByComparingTo("5010.00");
        }

        @Test
        void receptionistWithZeroBaseSalaryGetsNoCommission() {
            Receptionist receptionist = TestFixtures.receptionist(BigDecimal.ZERO, LocalDate.now());
            new PatientRegistration(receptionist, TestFixtures.patientAged(30), LocalDate.now(), REGISTRATION_FEE);

            assertThat(receptionist.calculateSalary()).isEqualByComparingTo("0");
        }
    }

    @Nested
    class Supervisors {

        @Test
        void supervisorGetsPercentageBonusOnTopOfSeniority() {
            Supervisor supervisor = new Supervisor(
                TestFixtures.adultUser("Boss"), BASE, yearsAgo(2), 201, new BigDecimal("0.20")
            );

            // 10000 * 1.10 * 1.20
            assertThat(supervisor.calculateSalary()).isEqualByComparingTo("13200.00");
        }

        @Test
        void supervisorWithoutBonusEarnsLikeStaff() {
            Supervisor supervisor = new Supervisor(TestFixtures.adultUser("Boss"), BASE, yearsAgo(2), 201, null);

            assertThat(supervisor.getBonusPercentage()).isEmpty();
            assertThat(supervisor.calculateSalary()).isEqualByComparingTo("11000.00");
        }

        @Test
        void doctorSupervisorCombinesSpecializationBonusAndSupervisorBonus() {
            DoctorSupervisor doctorSupervisor = new DoctorSupervisor(
                TestFixtures.adultUser("Head"),
                BASE,
                LocalDate.now(),
                103,
                "MED-20001",
                new BigDecimal("260.00"),
                new BigDecimal("0.25")
            );
            doctorSupervisor.addSpecialization(new Specialization("Cardiology"));

            // (10000 + 500) * 1.25
            assertThat(doctorSupervisor.calculateSalary()).isEqualByComparingTo("13125.00");
        }
    }

    @Test
    void calculateSalaryIsResolvedPolymorphically() {
        Doctor doctor = TestFixtures.doctor(BASE, LocalDate.now());
        doctor.addSpecialization(new Specialization("Neurology"));
        Receptionist receptionist = TestFixtures.receptionist(BASE, LocalDate.now());
        Supervisor supervisor = new Supervisor(
            TestFixtures.adultUser("Boss"), BASE, LocalDate.now(), 201, new BigDecimal("0.10")
        );
        DoctorSupervisor doctorSupervisor = new DoctorSupervisor(
            TestFixtures.adultUser("Head"), BASE, LocalDate.now(), 103, "MED-20002",
            new BigDecimal("260.00"), new BigDecimal("0.10")
        );

        List<Staff> staff = List.of(doctor, receptionist, supervisor, doctorSupervisor);

        assertThat(staff)
            .extracting(Staff::calculateSalary)
            .usingComparatorForType(BigDecimal::compareTo, BigDecimal.class)
            .containsExactly(
                new BigDecimal("10500.00"),
                new BigDecimal("10000.00"),
                new BigDecimal("11000.00"),
                new BigDecimal("11000.00")
            );
        assertThat(supervisor).isInstanceOf(SupervisorRole.class);
        assertThat(doctorSupervisor).isInstanceOf(SupervisorRole.class).isInstanceOf(Doctor.class);
    }
}
