package pl.pjatk.mas.clinic.model;

import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapKey;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.PastOrPresent;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.time.LocalDate;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Prescription {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @NotNull
    private Doctor doctor;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @NotNull
    private MedicalRecord medicalRecord;

    @Min(1)
    private int duration;

    @PastOrPresent
    private LocalDate prescribedDate;

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "prescription_medications",
            joinColumns = @JoinColumn(name = "prescription_id"),
            inverseJoinColumns = @JoinColumn(name = "medication_id")
    )
    @MapKey(name = "name")
    private Map<String, Medication> medications = new HashMap<>();

    public Prescription(Doctor doctor, MedicalRecord medicalRecord, LocalDate prescribedDate, int duration) {
        if (duration <= 0) {
            throw new IllegalArgumentException("Duration must be a positive");
        }
        this.duration = duration;
        this.doctor = Objects.requireNonNull(doctor, "Prescription must be assigned to a doctor");
        this.medicalRecord = Objects.requireNonNull(medicalRecord, "Prescription must be assigned to a medical record");
        this.prescribedDate = Objects.requireNonNull(prescribedDate, "Prescribed date cannot be null");

        this.doctor.addPrescription(this);
        this.medicalRecord.addPrescription(this);
    }

    public void addMedication(Medication medication) {
        if (medication != null) {
            String qualifierName = medication.getName();
            if (!medications.containsKey(qualifierName)) {
                medications.put(qualifierName, medication);
                medication.addPrescription(this);
            }
        }
    }

    public void removeMedication(Medication medication) {
        if (medication != null) {
            String qualifierName = medication.getName();
            if (medications.containsKey(qualifierName)) {
                medications.remove(qualifierName);
                medication.removePrescription(this);
            }
        }
    }

    public Medication getMedicationByName(String name) {
        String qualifierName = Objects.requireNonNull(name, "Medication name cannot be null").trim().toLowerCase();
        return medications.get(qualifierName);
    }

    public Long getEntityId() {
        return id;
    }

    public Map<String, Medication> getMedications() {
        return Collections.unmodifiableMap(medications);
    }

    @Override
    public String toString() {
        return "Prescription{" +
                "doctorId=" + doctor.getId() +
                ", doctor='" + doctor.getName() + " " + doctor.getSurname() + '\'' +
                ", patientId=" + medicalRecord.getPatient().getId() +
                ", patient='" + medicalRecord.getPatient().getName() + " " + medicalRecord.getPatient().getSurname() + '\'' +
                ", prescribedDate=" + prescribedDate +
                ", duration=" + duration +
                ", medicationKeys=" + medications.keySet() +
                '}';
    }

}
