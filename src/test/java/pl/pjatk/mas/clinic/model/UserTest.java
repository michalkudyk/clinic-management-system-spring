package pl.pjatk.mas.clinic.model;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class UserTest {

    @Test
    void newUserHasNoRoles() {
        User user = TestFixtures.adultUser("Jan");

        assertThat(user.hasUserType(UserRole.PATIENT)).isFalse();
        assertThat(user.hasUserType(UserRole.STAFF)).isFalse();
        assertThat(user.getPatientRole()).isEmpty();
        assertThat(user.getStaffRole()).isEmpty();
    }

    @Test
    void userCanBePatientAndStaffAtTheSameTime() {
        User user = TestFixtures.adultUser("Jan");

        Patient patient = new Patient(user);
        Receptionist receptionist = new Receptionist(user, new BigDecimal("5000"), LocalDate.now(), 2, "202");

        assertThat(user.hasUserType(UserRole.PATIENT)).isTrue();
        assertThat(user.hasUserType(UserRole.STAFF)).isTrue();
        assertThat(user.getPatientRole()).containsSame(patient);
        assertThat(user.getStaffRole()).containsSame(receptionist);
        assertThat(patient.getUser()).isSameAs(user);
        assertThat(receptionist.getUser()).isSameAs(user);
        assertThat(patient.getName()).isEqualTo(receptionist.getName());
        assertThat(patient.getId()).isEqualTo(receptionist.getId());
    }

    @Test
    void userCannotHaveTwoPatientRoles() {
        User user = TestFixtures.adultUser("Jan");
        Patient first = new Patient(user);

        assertThatThrownBy(() -> new Patient(user))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("PATIENT");
        assertThat(user.getPatientRole()).containsSame(first);
    }

    @Test
    void userCannotHaveTwoStaffRolesEvenOfDifferentSubclasses() {
        User user = TestFixtures.adultUser("Jan");
        Receptionist receptionist = new Receptionist(user, new BigDecimal("5000"), LocalDate.now(), 2, "202");

        assertThatThrownBy(() -> new Doctor(
            user, new BigDecimal("9000"), LocalDate.now(), 10, "MED-99999", new BigDecimal("150")
        ))
            .isInstanceOf(IllegalStateException.class)
            .hasMessageContaining("STAFF");
        assertThat(user.getStaffRole()).containsSame(receptionist);
    }

    @Test
    void userTypeOfAnotherUserIsRejected() {
        User owner = TestFixtures.adultUser("Jan");
        User other = TestFixtures.adultUser("Adam");
        Patient patient = new Patient(owner);

        assertThatThrownBy(() -> other.addUserType(patient))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @ParameterizedTest
    @ValueSource(strings = {"123456789", "+48123456789", "123456789012345"})
    void validPhoneNumbersAreAccepted(String phoneNumber) {
        User user = TestFixtures.adultUser("Jan");

        user.addPhoneNumber(phoneNumber);

        assertThat(user.getPhoneNumbers()).containsExactly(phoneNumber);
    }

    @Test
    void phoneNumberIsTrimmed() {
        User user = TestFixtures.adultUser("Jan");

        user.addPhoneNumber("  +48600700800  ");

        assertThat(user.getPhoneNumbers()).containsExactly("+48600700800");
    }

    @ParameterizedTest
    @ValueSource(strings = {"12345678", "1234567890123456", "48-600-700-800", "abc123456789", "++48600700800", "   "})
    void invalidPhoneNumbersAreRejected(String phoneNumber) {
        User user = TestFixtures.adultUser("Jan");

        assertThatThrownBy(() -> user.addPhoneNumber(phoneNumber))
            .isInstanceOf(IllegalArgumentException.class);
        assertThat(user.getPhoneNumbers()).isEmpty();
    }

    @Test
    void nullPhoneNumberIsRejected() {
        User user = TestFixtures.adultUser("Jan");

        assertThatThrownBy(() -> user.addPhoneNumber(null))
            .isInstanceOf(NullPointerException.class);
    }

    @Test
    void phoneNumbersAreUniqueAndRemovable() {
        User user = TestFixtures.adultUser("Jan");
        user.addPhoneNumber("600700800");
        user.addPhoneNumber("600700800");

        assertThat(user.getPhoneNumbers()).hasSize(1);

        user.removePhoneNumber(" 600700800 ");

        assertThat(user.getPhoneNumbers()).isEmpty();
    }

    @Test
    void phoneNumbersCollectionIsReadOnly() {
        User user = TestFixtures.adultUser("Jan");

        assertThatThrownBy(() -> user.getPhoneNumbers().add("600700800"))
            .isInstanceOf(UnsupportedOperationException.class);
    }
}
