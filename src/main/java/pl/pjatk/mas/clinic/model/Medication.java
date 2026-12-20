package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = "name"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Medication {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    private String name;

    @Positive
    private BigDecimal price;

    @ManyToMany(mappedBy = "medications", fetch = FetchType.LAZY)
    private Set<Prescription> prescriptions = new HashSet<>();

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "medication_substitutes",
            joinColumns = @JoinColumn(name = "medication_id"),
            inverseJoinColumns = @JoinColumn(name = "substitute_id")
    )
    private Set<Medication> substitutes = new LinkedHashSet<>();

    @ManyToMany(mappedBy = "substitutes", fetch = FetchType.LAZY)
    private Set<Medication> substitutedFor = new LinkedHashSet<>();

    public Medication(String name, BigDecimal price) {
        this.name = validateName(name);
        this.price = Objects.requireNonNull(price, "Medication price cannot be null");
        if (this.price.signum() <= 0) {
            throw new IllegalArgumentException("Medication price must be positive");
        }
    }

    private static String validateName(String name) {
        String normalizedName = Objects.requireNonNull(name, "Medication name cannot be null").trim().toLowerCase();
        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException("Medication name cannot be empty");
        }
        return normalizedName;
    }

    public void addPrescription(Prescription prescription) {
        if(prescription != null) {
            if(!prescriptions.contains(prescription)) {
                prescriptions.add(prescription);
                prescription.addMedication(this);
            }
        }
    }

    public void removePrescription(Prescription prescription) {
        if(prescription != null) {
            if(prescriptions.contains(prescription)) {
                prescriptions.remove(prescription);
                prescription.removeMedication(this);
            }
        }
    }

    public void addSubstitute(Medication substitute) {
        Objects.requireNonNull(substitute, "Substitute medication cannot be null");
        if (this == substitute || this.equals(substitute)) {
            throw new IllegalArgumentException("Medication cannot be its own substitute");
        }
        if (substitutes.add(substitute)) {
            substitute.substitutedFor.add(this);
        }
    }

    public void removeSubstitute(Medication substitute) {
        Objects.requireNonNull(substitute, "Substitute medication cannot be null");
        if (substitutes.remove(substitute)) {
            substitute.substitutedFor.remove(this);
        }
    }

    public Set<Prescription> getPrescriptions() {
        return Collections.unmodifiableSet(prescriptions);
    }

    public Set<Medication> getSubstitutes() {
        return Collections.unmodifiableSet(substitutes);
    }

    public Set<Medication> getSubstitutedFor() {
        return Collections.unmodifiableSet(substitutedFor);
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Medication that)) return false;
        return Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name);
    }

    @Override
    public String toString() {
        return "Medication{" +
                "name='" + name + '\'' +
                ", price=" + price +
                ", prescriptionsCount=" + prescriptions.size() +
                '}';
    }
}
