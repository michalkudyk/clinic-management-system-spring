package pl.pjatk.mas.clinic.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.*;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.*;

@Entity
@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
public class Doctor extends Staff {

    @Min(1)
    private int officeNumber;

    @NotBlank
    @Size(min = 5, max = 30)
    @Column(unique = true, nullable = false)
    private String medicalLicenseNumber;

    @NotNull
    @Positive
    @Column(nullable = false, precision = 10, scale = 2)
    private BigDecimal consultationFee;

    @Getter
    private static final BigDecimal bonusPerSpecialization = new BigDecimal("500.00");

    @ManyToMany(fetch = FetchType.LAZY)
    @JoinTable(
            name = "doctor_specializations",
            joinColumns = @JoinColumn(name = "doctor_id"),
            inverseJoinColumns = @JoinColumn(name = "specialization_id")
    )
    private Set<Specialization> specializations = new HashSet<>();

    @OneToMany(mappedBy = "doctor", fetch = FetchType.LAZY)
    private Set<Prescription> prescriptions = new HashSet<>();

    @OneToMany(mappedBy = "doctor", fetch = FetchType.LAZY)
    private Set<Appointment> appointments = new HashSet<>();

    public Doctor(
        User user,
        BigDecimal baseSalary,
        LocalDate hiringDate,
        int officeNumber,
        String medicalLicenseNumber,
        BigDecimal consultationFee
    ) {
        super(
            user,
            baseSalary,
            hiringDate
        );
        setOfficeNumber(officeNumber);
        this.medicalLicenseNumber = validateLicenseNumber(medicalLicenseNumber);
        this.consultationFee = validateConsultationFee(consultationFee);
        user.addUserType(this);
    }

    public MedicalRecord addDiagnosis(Patient patient, String diagnosis, Severity severityLevel) {
        Objects.requireNonNull(patient, "Patient cannot be null");
        if (!patient.isRegistered()) {
            throw new IllegalStateException("Patient must be registered before diagnosis");
        }
        return new MedicalRecord(patient, diagnosis, LocalDate.now(), severityLevel);
    }

    public Prescription writePrescription(MedicalRecord medicalRecord, int duration) {
        Objects.requireNonNull(medicalRecord, "Medical record cannot be null");
        if (!medicalRecord.getPatient().isRegistered()) {
            throw new IllegalStateException("Patient must be registered before prescription");
        }
        return new Prescription(this, medicalRecord, LocalDate.now(), duration);
    }

    public void prescribeMedication(Prescription prescription, Medication medication) {
        Objects.requireNonNull(prescription, "Prescription cannot be null");
        Objects.requireNonNull(medication, "Medication cannot be null");

        prescription.addMedication(medication);
    }

    void addPrescription(Prescription prescription) {
        if (prescription != null) {
            prescriptions.add(prescription);
        }
    }

    void addAppointment(Appointment appointment) {
        if (appointment != null) {
            appointments.add(appointment);
        }
    }

    @Override
    public BigDecimal calculateSalary() {
        var baseValue = super.calculateSalary();
        var specCount = new BigDecimal(specializations.size());
        var bonus = bonusPerSpecialization.multiply(specCount);
        return bonus.add(baseValue).setScale(2, RoundingMode.HALF_UP);
    }

    public void addSpecialization(Specialization specialization) {
        Objects.requireNonNull(specialization, "Specialization cannot be null");
        if (specializations.add(specialization)) {
            specialization.addDoctor(this);
        }
    }

    public void removeSpecialization(Specialization specialization) {
        Objects.requireNonNull(specialization, "Specialization cannot be null");
        if(specializations.remove(specialization)) {
            specialization.removeDoctor(this);
        }
    }

    public Long getEntityId() {
        return super.getEntityId();
    }

    public Set<Specialization> getSpecializations() {
        return Collections.unmodifiableSet(specializations);
    }

    public void setOfficeNumber(int officeNumber) {
        if (officeNumber <= 0) {
            throw new IllegalArgumentException("Office number must be positive");
        }
        this.officeNumber = officeNumber;
    }

    private static String validateLicenseNumber(String medicalLicenseNumber) {
        String trimmedLicenseNumber = Objects.requireNonNull(
                medicalLicenseNumber,
                "Medical license number cannot be null"
        ).trim();
        if (trimmedLicenseNumber.length() < 5 || trimmedLicenseNumber.length() > 30) {
            throw new IllegalArgumentException("Medical license number must contain 5 to 30 characters");
        }
        return trimmedLicenseNumber;
    }

    private static BigDecimal validateConsultationFee(BigDecimal consultationFee) {
        Objects.requireNonNull(consultationFee, "Consultation fee cannot be null");
        if (consultationFee.signum() <= 0) {
            throw new IllegalArgumentException("Consultation fee must be positive");
        }
        return consultationFee;
    }

    public Set<Prescription> getPrescriptions() {
        return Collections.unmodifiableSet(prescriptions);
    }

    public Set<Appointment> getAppointments() {
        return Collections.unmodifiableSet(appointments);
    }

    @Override
    public String toString() {
        return "Doctor:\n" +
                "  id: " + getId() + "\n" +
                "  name: " + getName() + " " + getSurname() + "\n" +
                "  age: " + getAge() + "\n" +
                "  office: " + officeNumber + "\n" +
                "  medicalLicenseNumber: " + medicalLicenseNumber + "\n" +
                "  consultationFee: " + consultationFee + "\n" +
                "  specializations: " + specializations + "\n" +
                "  salary: " + calculateSalary() + "\n";
    }
}
