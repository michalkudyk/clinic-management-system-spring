package pl.pjatk.mas.clinic.model;

import java.math.BigDecimal;
import java.time.LocalDate;

/**
 * Small factory helpers shared by model unit tests.
 */
final class TestFixtures {

    private static int sequence = 0;

    private TestFixtures() {
    }

    static User user(String name, LocalDate dateOfBirth) {
        int id = ++sequence;
        return new User(
            name,
            "Testowy",
            dateOfBirth,
            name.toLowerCase() + id + "@example.com",
            new Address("Warsaw", "Testowa", 1)
        );
    }

    static User adultUser(String name) {
        return user(name, LocalDate.now().minusYears(30));
    }

    static Patient patientAged(int years) {
        return new Patient(user("Patient", LocalDate.now().minusYears(years)));
    }

    static Doctor doctor(BigDecimal baseSalary, LocalDate hiringDate) {
        return new Doctor(
            adultUser("Doctor"),
            baseSalary,
            hiringDate,
            101,
            "MED-" + (10000 + ++sequence),
            new BigDecimal("200.00")
        );
    }

    static Receptionist receptionist(BigDecimal baseSalary, LocalDate hiringDate) {
        return new Receptionist(adultUser("Receptionist"), baseSalary, hiringDate, 1, "101");
    }
}
