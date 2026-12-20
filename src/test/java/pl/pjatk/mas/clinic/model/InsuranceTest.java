package pl.pjatk.mas.clinic.model;

import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class InsuranceTest {

    @Nested
    @DisplayName("{XOR} constraint")
    class XorConstraint {

        @Test
        void insuranceWithoutAnyTypeViolatesXor() {
            Insurance insurance = new Insurance();

            assertThat(insurance.hasExactlyOneInsuranceType()).isFalse();
            assertThatThrownBy(insurance::validateExactlyOneInsuranceType)
                .isInstanceOf(IllegalStateException.class);
            assertThatThrownBy(insurance::getName)
                .isInstanceOf(IllegalStateException.class);
        }

        @Test
        void privateInsuranceHasExactlyOneType() {
            Insurance insurance = Insurance.createPrivateInsurance(BigDecimal.ZERO, false);

            assertThat(insurance.hasExactlyOneInsuranceType()).isTrue();
            assertThat(insurance.isPrivate()).isTrue();
            assertThat(insurance.isPublic()).isFalse();
            assertThat(insurance.getPublicInsurance()).isNull();
            assertThat(insurance.getName()).isEqualTo("Private insurance");
        }

        @Test
        void publicInsuranceHasExactlyOneType() {
            Insurance insurance = Insurance.createPublicInsurance("NFZ-1", LocalDate.now().plusYears(1));

            assertThat(insurance.hasExactlyOneInsuranceType()).isTrue();
            assertThat(insurance.isPublic()).isTrue();
            assertThat(insurance.isPrivate()).isFalse();
            assertThat(insurance.getPrivateInsurance()).isNull();
            assertThat(insurance.getName()).isEqualTo("Public insurance");
        }
    }

    @Nested
    class ChangingInsuranceType {

        @Test
        void changeToPrivateReplacesPublicAndDetachesOldPart() {
            Insurance insurance = Insurance.createPublicInsurance("NFZ-1", LocalDate.now().plusYears(1));
            PublicInsurance oldPublic = insurance.getPublicInsurance();

            insurance.changeToPrivateInsurance(new BigDecimal("0.15"), true);

            assertThat(insurance.isPrivate()).isTrue();
            assertThat(insurance.getPublicInsurance()).isNull();
            assertThat(insurance.getPrivateInsurance().getInsurance()).isSameAs(insurance);
            assertThat(insurance.getPrivateInsurance().hasEmployeeDiscount()).isTrue();
            assertThat(oldPublic.getInsurance()).isNull();
            assertThat(insurance.hasExactlyOneInsuranceType()).isTrue();
        }

        @Test
        void changeToPublicReplacesPrivateAndDetachesOldPart() {
            Insurance insurance = Insurance.createPrivateInsurance(new BigDecimal("0.10"), false);
            PrivateInsurance oldPrivate = insurance.getPrivateInsurance();

            insurance.changeToPublicInsurance("NFZ-2", LocalDate.now().plusMonths(6));

            assertThat(insurance.isPublic()).isTrue();
            assertThat(insurance.getPrivateInsurance()).isNull();
            assertThat(insurance.getPublicInsurance().getInsuranceNumber()).isEqualTo("NFZ-2");
            assertThat(insurance.getPublicInsurance().getInsurance()).isSameAs(insurance);
            assertThat(oldPrivate.getInsurance()).isNull();
        }

        @Test
        void invalidPrivateDiscountRateIsRejected() {
            Insurance insurance = Insurance.createPublicInsurance("NFZ-1", LocalDate.now().plusYears(1));

            assertThatThrownBy(() -> insurance.changeToPrivateInsurance(new BigDecimal("1.5"), false))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void publicInsuranceValidInThePastIsRejected() {
            assertThatThrownBy(() -> Insurance.createPublicInsurance("NFZ-1", LocalDate.now().minusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
        }

        @Test
        void blankPublicInsuranceNumberIsRejected() {
            assertThatThrownBy(() -> Insurance.createPublicInsurance("   ", LocalDate.now().plusDays(1)))
                .isInstanceOf(IllegalArgumentException.class);
        }
    }

    @Nested
    class CalculateFee {

        private static final BigDecimal BASE_FEE = new BigDecimal("200.00");

        @Test
        void publicInsurancePatientPays20Percent() {
            Insurance insurance = Insurance.createPublicInsurance("NFZ-1", LocalDate.now().plusYears(1));

            assertThat(insurance.calculateFee(BASE_FEE)).isEqualByComparingTo("40.00");
        }

        @Test
        void privateInsuranceAppliesPrivateDiscount() {
            Insurance insurance = Insurance.createPrivateInsurance(new BigDecimal("0.15"), false);

            assertThat(insurance.calculateFee(BASE_FEE)).isEqualByComparingTo("170.00");
        }

        @Test
        void privateInsuranceAppliesEmployeeDiscountOnTop() {
            Insurance insurance = Insurance.createPrivateInsurance(new BigDecimal("0.15"), true);

            assertThat(insurance.calculateFee(BASE_FEE)).isEqualByComparingTo("110.00");
        }

        @Test
        void totalPrivateDiscountIsCappedAt100Percent() {
            Insurance insurance = Insurance.createPrivateInsurance(new BigDecimal("0.90"), true);

            assertThat(insurance.calculateFee(BASE_FEE)).isEqualByComparingTo("0.00");
        }

        @Test
        void feeIsRoundedToTwoDecimalPlaces() {
            Insurance insurance = Insurance.createPrivateInsurance(new BigDecimal("0.333"), false);

            assertThat(insurance.calculateFee(new BigDecimal("10.00")).scale()).isEqualTo(2);
            assertThat(insurance.calculateFee(new BigDecimal("10.00"))).isEqualByComparingTo("6.67");
        }

        @Test
        void negativeBaseFeeIsRejected() {
            Insurance insurance = Insurance.createPrivateInsurance(BigDecimal.ZERO, false);

            assertThatThrownBy(() -> insurance.calculateFee(new BigDecimal("-1")))
                .isInstanceOf(IllegalArgumentException.class);
            assertThatThrownBy(() -> insurance.calculateFee(null))
                .isInstanceOf(NullPointerException.class);
        }
    }

    @Nested
    class CreateDefaultFor {

        @Test
        void minorGetsPublicInsurance() {
            Patient minor = TestFixtures.patientAged(10);

            Insurance insurance = Insurance.createDefaultFor(minor);

            assertThat(insurance.isPublic()).isTrue();
            assertThat(insurance.getPublicInsurance().getInsuranceNumber()).startsWith("Minor");
            assertThat(insurance.getPublicInsurance().getValidUntil()).isEqualTo(LocalDate.now().plusYears(1));
        }

        @Test
        void adultGetsPrivateInsuranceWithoutDiscounts() {
            Patient adult = TestFixtures.patientAged(30);

            Insurance insurance = Insurance.createDefaultFor(adult);

            assertThat(insurance.isPrivate()).isTrue();
            assertThat(insurance.getPrivateInsurance().getPrivateDiscountRate()).isEqualByComparingTo("0");
            assertThat(insurance.getPrivateInsurance().hasEmployeeDiscount()).isFalse();
        }

        @Test
        void seniorGetsPublicInsurance() {
            Patient senior = TestFixtures.patientAged(70);

            Insurance insurance = Insurance.createDefaultFor(senior);

            assertThat(insurance.isPublic()).isTrue();
            assertThat(insurance.getPublicInsurance().getInsuranceNumber()).startsWith("SENIOR-");
        }

        @Test
        void ageBoundariesAreRespected() {
            assertThat(Insurance.createDefaultFor(TestFixtures.patientAged(17)).isPublic()).isTrue();
            assertThat(Insurance.createDefaultFor(TestFixtures.patientAged(18)).isPrivate()).isTrue();
            assertThat(Insurance.createDefaultFor(TestFixtures.patientAged(64)).isPrivate()).isTrue();
            assertThat(Insurance.createDefaultFor(TestFixtures.patientAged(65)).isPublic()).isTrue();
        }

        @Test
        void patientConstructorAssignsDefaultInsurance() {
            Patient minor = TestFixtures.patientAged(5);

            assertThat(minor.getInsurance().isPublic()).isTrue();
            assertThat(minor.getInsurance().getPatient()).isSameAs(minor);
        }

        @Test
        void nullPatientIsRejected() {
            assertThatThrownBy(() -> Insurance.createDefaultFor(null))
                .isInstanceOf(NullPointerException.class);
        }
    }
}
