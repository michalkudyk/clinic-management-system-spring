package pl.pjatk.mas.clinic.service;

import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;
import pl.pjatk.mas.clinic.model.PatientRegistration;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.repository.ReceptionistRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/**
 * Deliberately NOT @Transactional on the outer class: the summaries are consumed outside of a transaction,
 * exactly like in PatientListView, so any lazy-loading problem would surface here.
 * Relies on demo data created by DataInitializer.
 */
@SpringBootTest
class PatientServiceIntegrationTest {

    @Autowired
    private PatientService patientService;

    @Autowired
    private ReceptionistRepository receptionistRepository;

    @Test
    void summariesContainInsuranceRegistrationAndAppointmentCount() {
        List<PatientSummary> summaries = patientService.getPatientSummaries();

        PatientSummary anna = findByEmail(summaries, "anna.nowak@example.com");
        assertThat(anna.fullName()).isEqualTo("Anna Nowak");
        assertThat(anna.privateInsurance()).isFalse();
        assertThat(anna.registered()).isTrue();
        assertThat(anna.appointmentCount()).isEqualTo(1);

        PatientSummary piotr = findByEmail(summaries, "piotr.zielinski@example.com");
        assertThat(piotr.fullName()).isEqualTo("Piotr Zielinski");
        assertThat(piotr.privateInsurance()).isTrue();
        assertThat(piotr.registered()).isTrue();
        assertThat(piotr.appointmentCount()).isEqualTo(1);
    }

    @Nested
    @Transactional
    class RegisterPatient {

        @Test
        void registersPatientWithPublicInsurance() {
            Receptionist receptionist = receptionistRepository.findAll().get(0);

            RegisterPatientRequest request = new RegisterPatientRequest(
                "Marek",
                "Kowalczyk",
                LocalDate.of(1992, 6, 15),
                "marek.kowalczyk@example.com",
                "+48500600700",
                "Warsaw",
                "Marszalkowska",
                45,
                12,
                false,
                "NFZ-MAREK-001",
                LocalDate.now().plusYears(1),
                null,
                false
            );

            PatientRegistration registration = patientService.registerPatient(receptionist.getEntityId(), request);

            assertThat(registration.getEntityId()).isNotNull();
            assertThat(registration.getRegistrationDate()).isEqualTo(LocalDate.now());
            assertThat(registration.getPatient().isRegistered()).isTrue();
            assertThat(registration.getPatient().getInsurance().isPublic()).isTrue();
            assertThat(registration.getPatient().getUser().getPhoneNumbers()).contains("+48500600700");
        }

        @Test
        void registersPatientWithPrivateInsurance() {
            Receptionist receptionist = receptionistRepository.findAll().get(0);

            RegisterPatientRequest request = new RegisterPatientRequest(
                "Zofia",
                "Lewandowska",
                LocalDate.of(1985, 3, 22),
                "zofia.lewandowska@example.com",
                null,
                "Krakow",
                "Florianska",
                8,
                null,
                true,
                null,
                null,
                new BigDecimal("0.15"),
                true
            );

            PatientRegistration registration = patientService.registerPatient(receptionist.getEntityId(), request);

            assertThat(registration.getEntityId()).isNotNull();
            assertThat(registration.getPatient().getInsurance().isPrivate()).isTrue();
            assertThat(registration.getPatient().getInsurance().getPrivateInsurance().hasEmployeeDiscount()).isTrue();
        }

        @Test
        void rejectsFutureDateOfBirth() {
            Receptionist receptionist = receptionistRepository.findAll().get(0);

            RegisterPatientRequest request = new RegisterPatientRequest(
                "Jan",
                "Testowy",
                LocalDate.now().plusDays(1),
                "jan.testowy@example.com",
                null,
                "Warsaw",
                "Prosta",
                1,
                null,
                true,
                null,
                null,
                BigDecimal.ZERO,
                false
            );

            assertThatThrownBy(() -> patientService.registerPatient(receptionist.getEntityId(), request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("past");
        }

        @Test
        void rejectsUnknownReceptionist() {
            RegisterPatientRequest request = new RegisterPatientRequest(
                "Jan",
                "Testowy",
                LocalDate.of(1990, 1, 1),
                "jan.testowy@example.com",
                null,
                "Warsaw",
                "Prosta",
                1,
                null,
                true,
                null,
                null,
                BigDecimal.ZERO,
                false
            );

            assertThatThrownBy(() -> patientService.registerPatient(-999L, request))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessageContaining("Receptionist not found");
        }
    }

    private static PatientSummary findByEmail(List<PatientSummary> summaries, String email) {
        return summaries.stream()
                        .filter(summary -> summary.email().equals(email))
                        .findFirst()
                        .orElseThrow(() -> new AssertionError("Missing patient " + email));
    }
}
