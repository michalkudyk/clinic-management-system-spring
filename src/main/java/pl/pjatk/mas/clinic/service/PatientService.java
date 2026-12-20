package pl.pjatk.mas.clinic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.pjatk.mas.clinic.model.Address;
import pl.pjatk.mas.clinic.model.Patient;
import pl.pjatk.mas.clinic.model.PatientRegistration;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.User;
import pl.pjatk.mas.clinic.repository.AppointmentRepository;
import pl.pjatk.mas.clinic.repository.PatientRegistrationRepository;
import pl.pjatk.mas.clinic.repository.PatientRepository;
import pl.pjatk.mas.clinic.repository.ReceptionistRepository;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;

@Service
public class PatientService {

    private final PatientRepository patientRepository;
    private final AppointmentRepository appointmentRepository;
    private final ReceptionistRepository receptionistRepository;
    private final PatientRegistrationRepository patientRegistrationRepository;

    public PatientService(
        PatientRepository patientRepository,
        AppointmentRepository appointmentRepository,
        ReceptionistRepository receptionistRepository,
        PatientRegistrationRepository patientRegistrationRepository
    ) {
        this.patientRepository = patientRepository;
        this.appointmentRepository = appointmentRepository;
        this.receptionistRepository = receptionistRepository;
        this.patientRegistrationRepository = patientRegistrationRepository;
    }

    /**
     * Two lightweight queries: patients with user/insurance/registration fetched in one JOIN FETCH
     * and appointment counts aggregated in the database (no loading of appointment collections).
     */
    @Transactional(readOnly = true)
    public List<PatientSummary> getPatientSummaries() {
        Map<Long, Long> appointmentCounts = new HashMap<>();
        for (Object[] row : appointmentRepository.countAppointmentsGroupedByPatientId()) {
            appointmentCounts.put((Long) row[0], (Long) row[1]);
        }

        return patientRepository.findAllForOverview()
                                .stream()
                                .map(patient -> toSummary(patient, appointmentCounts))
                                .toList();
    }

    @Transactional
    public PatientRegistration registerPatient(Long receptionistId, RegisterPatientRequest request) {
        Objects.requireNonNull(request, "Registration request cannot be null");
        Receptionist receptionist = receptionistRepository.findById(
            Objects.requireNonNull(receptionistId, "Receptionist id cannot be null")
        ).orElseThrow(() -> new IllegalArgumentException("Receptionist not found: " + receptionistId));

        LocalDate dateOfBirth = Objects.requireNonNull(request.dateOfBirth(), "Date of birth cannot be null");
        if (!dateOfBirth.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth must be in the past");
        }
        Integer buildingNumber = Objects.requireNonNull(request.buildingNumber(), "Building number cannot be null");

        Address address = new Address(
            request.city(),
            request.street(),
            buildingNumber,
            request.apartmentNumber()
        );
        User user = new User(
            request.name(),
            request.surname(),
            dateOfBirth,
            request.email(),
            address
        );
        if (request.phoneNumber() != null && !request.phoneNumber().isBlank()) {
            user.addPhoneNumber(request.phoneNumber());
        }

        Patient patient = new Patient(user);
        if (request.privateInsurance()) {
            BigDecimal discountRate = request.privateDiscountRate() == null
                ? BigDecimal.ZERO
                : request.privateDiscountRate();
            patient.changeToPrivateInsurance(discountRate, request.hasEmployeeDiscount());
        } else {
            patient.changeToPublicInsurance(
                request.publicInsuranceNumber(),
                request.publicInsuranceValidUntil()
            );
        }

        Patient savedPatient = patientRepository.save(patient);
        PatientRegistration registration = receptionist.registerPatient(savedPatient, LocalDate.now());
        return patientRegistrationRepository.save(registration);
    }

    private static PatientSummary toSummary(Patient patient, Map<Long, Long> appointmentCounts) {
        PatientRegistration registration = patient.getRegistration();
        return new PatientSummary(
            patient.getEntityId(),
            patient.getName() + " " + patient.getSurname(),
            patient.getEmail(),
            patient.getInsurance().isPrivate(),
            registration == null ? null : registration.getRegistrationDate(),
            appointmentCounts.getOrDefault(patient.getEntityId(), 0L)
        );
    }
}
