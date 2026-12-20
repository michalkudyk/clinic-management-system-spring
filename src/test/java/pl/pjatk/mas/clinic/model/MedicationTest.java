package pl.pjatk.mas.clinic.model;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class MedicationTest {

    private Medication ibuprofen;
    private Medication paracetamol;

    @BeforeEach
    void setUp() {
        ibuprofen = new Medication("Ibuprofen", new BigDecimal("16.50"));
        paracetamol = new Medication("Paracetamol", new BigDecimal("9.99"));
    }

    @Test
    void addSubstituteUpdatesBothSidesOfAssociation() {
        ibuprofen.addSubstitute(paracetamol);

        assertThat(ibuprofen.getSubstitutes()).containsExactly(paracetamol);
        assertThat(paracetamol.getSubstitutedFor()).containsExactly(ibuprofen);
        assertThat(paracetamol.getSubstitutes()).isEmpty();
        assertThat(ibuprofen.getSubstitutedFor()).isEmpty();
    }

    @Test
    void addingSameSubstituteTwiceIsIdempotent() {
        ibuprofen.addSubstitute(paracetamol);
        ibuprofen.addSubstitute(paracetamol);

        assertThat(ibuprofen.getSubstitutes()).hasSize(1);
        assertThat(paracetamol.getSubstitutedFor()).hasSize(1);
    }

    @Test
    void removeSubstituteUpdatesBothSidesOfAssociation() {
        ibuprofen.addSubstitute(paracetamol);

        ibuprofen.removeSubstitute(paracetamol);

        assertThat(ibuprofen.getSubstitutes()).isEmpty();
        assertThat(paracetamol.getSubstitutedFor()).isEmpty();
    }

    @Test
    void removingNonExistingSubstituteDoesNothing() {
        Medication loratadine = new Medication("Loratadine", new BigDecimal("18.20"));
        loratadine.addSubstitute(paracetamol);

        ibuprofen.removeSubstitute(paracetamol);

        assertThat(paracetamol.getSubstitutedFor()).containsExactly(loratadine);
    }

    @Test
    void medicationCannotBeItsOwnSubstitute() {
        assertThatThrownBy(() -> ibuprofen.addSubstitute(ibuprofen))
            .isInstanceOf(IllegalArgumentException.class)
            .hasMessageContaining("own substitute");
        assertThat(ibuprofen.getSubstitutes()).isEmpty();
    }

    @Test
    void equalMedicationWithSameNormalizedNameCannotBeSubstitute() {
        Medication sameName = new Medication("  IBUPROFEN ", new BigDecimal("20.00"));

        assertThatThrownBy(() -> ibuprofen.addSubstitute(sameName))
            .isInstanceOf(IllegalArgumentException.class);
    }

    @Test
    void nullSubstituteIsRejected() {
        assertThatThrownBy(() -> ibuprofen.addSubstitute(null))
            .isInstanceOf(NullPointerException.class);
        assertThatThrownBy(() -> ibuprofen.removeSubstitute(null))
            .isInstanceOf(NullPointerException.class);
    }

    @Test
    void substituteCollectionsAreReadOnly() {
        assertThatThrownBy(() -> ibuprofen.getSubstitutes().add(paracetamol))
            .isInstanceOf(UnsupportedOperationException.class);
        assertThatThrownBy(() -> ibuprofen.getSubstitutedFor().add(paracetamol))
            .isInstanceOf(UnsupportedOperationException.class);
    }
}
