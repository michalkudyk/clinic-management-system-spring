package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Table(uniqueConstraints = @UniqueConstraint(columnNames = "name"))
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Specialization {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank
    @Size(max = 100)
    private String name;

    @ManyToMany(mappedBy = "specializations", fetch = FetchType.LAZY)
    private Set<Doctor> doctors = new HashSet<>();

    public Specialization(String name) {
        this.name = validateName(name);
    }

    private static String validateName(String name) {
        String normalizedName = Objects.requireNonNull(name, "Specialization name cannot be null").trim().toLowerCase();
        if (normalizedName.isEmpty()) {
            throw new IllegalArgumentException("Specialization name cannot be empty");
        }
        return normalizedName;
    }

    public Set<Doctor> getDoctors() {
        return Collections.unmodifiableSet(doctors);
    }

    void addDoctor(Doctor doctor) {
        Objects.requireNonNull(doctor, "Doctor cannot be null");
        if(doctors.add(doctor)) {
            doctor.addSpecialization(this);
        }
    }

    void removeDoctor(Doctor doctor) {
         Objects.requireNonNull(doctor, "Doctor cannot be null");
        if(doctors.remove(doctor)) {
            doctor.removeSpecialization(this);
        }
    }

    @Override
    public boolean equals(Object o) {
        if (!(o instanceof Specialization that)) return false;
        return Objects.equals(name, that.name);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(name);
    }

    @Override
    public String toString() {
        return name;
    }
}
