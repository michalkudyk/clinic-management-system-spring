package pl.pjatk.mas.clinic.model;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class MedicalRecord {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @NotNull
    private Patient patient;

    @NotBlank
    private String prognosis;

    @PastOrPresent
    private LocalDate diagnosisDate;

    @Enumerated(EnumType.STRING)
    @NotNull
    private Severity severityLevel;

    @OneToMany(mappedBy = "medicalRecord", cascade = CascadeType.ALL, orphanRemoval = true, fetch = FetchType.LAZY)
    private Set<Prescription> prescriptions = new HashSet<>();

    public MedicalRecord(Patient patient, String prognosis, LocalDate diagnosisDate, Severity severityLevel) {
        this.patient = Objects.requireNonNull(patient, "Medical record must be assigned to a patient");
        this.diagnosisDate = Objects.requireNonNull(diagnosisDate, "Diagnosis date cannot be null");
        this.severityLevel = Objects.requireNonNull(severityLevel, "Severity level cannot be null");
        this.prognosis = Objects.requireNonNull(prognosis, "Prognosis cannot be null");

        this.patient.addMedicalRecord(this);
    }

    void addPrescription(Prescription prescription) {
        if (prescription != null) {
            prescriptions.add(prescription);
        }
    }

    public Set<Prescription> getPrescriptions() {
        return Collections.unmodifiableSet(prescriptions);
    }

    public void setPrognosis(String prognosis) {
        this.prognosis = Objects.requireNonNull(prognosis);
    }

    public void setSeverityLevel(Severity severityLevel) {
        this.severityLevel = Objects.requireNonNull(severityLevel);
    }

    @Override
    public String toString() {
        return "MedicalRecord{" +
                "patientId=" + patient.getId() +
                ", patient='" + patient.getName() + " " + patient.getSurname() + '\'' +
                ", prognosis='" + prognosis + '\'' +
                ", diagnosisDate=" + diagnosisDate +
                ", severityLevel=" + severityLevel +
                ", prescriptionsCount=" + prescriptions.size() +
                '}';
    }
}
