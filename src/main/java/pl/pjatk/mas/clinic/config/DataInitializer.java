package pl.pjatk.mas.clinic.config;

import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import pl.pjatk.mas.clinic.model.Address;
import pl.pjatk.mas.clinic.model.Day;
import pl.pjatk.mas.clinic.model.Department;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.DoctorSupervisor;
import pl.pjatk.mas.clinic.model.MedicalRecord;
import pl.pjatk.mas.clinic.model.Medication;
import pl.pjatk.mas.clinic.model.Patient;
import pl.pjatk.mas.clinic.model.Prescription;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.Severity;
import pl.pjatk.mas.clinic.model.Specialization;
import pl.pjatk.mas.clinic.model.Supervisor;
import pl.pjatk.mas.clinic.model.User;
import pl.pjatk.mas.clinic.model.WorkSchedule;
import pl.pjatk.mas.clinic.repository.DepartmentRepository;
import pl.pjatk.mas.clinic.repository.DoctorSupervisorRepository;
import pl.pjatk.mas.clinic.repository.DoctorRepository;
import pl.pjatk.mas.clinic.repository.MedicalRecordRepository;
import pl.pjatk.mas.clinic.repository.MedicationRepository;
import pl.pjatk.mas.clinic.repository.PatientRegistrationRepository;
import pl.pjatk.mas.clinic.repository.PatientRepository;
import pl.pjatk.mas.clinic.repository.ReceptionistRepository;
import pl.pjatk.mas.clinic.repository.SpecializationRepository;
import pl.pjatk.mas.clinic.repository.SupervisorRepository;
import pl.pjatk.mas.clinic.repository.WorkScheduleRepository;
import pl.pjatk.mas.clinic.service.AppointmentService;

import java.math.BigDecimal;
import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final String DEMO_PASSWORD = "demo";

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorSupervisorRepository doctorSupervisorRepository;
    private final ReceptionistRepository receptionistRepository;
    private final SupervisorRepository supervisorRepository;
    private final DepartmentRepository departmentRepository;
    private final SpecializationRepository specializationRepository;
    private final WorkScheduleRepository workScheduleRepository;
    private final PatientRegistrationRepository patientRegistrationRepository;
    private final MedicalRecordRepository medicalRecordRepository;
    private final MedicationRepository medicationRepository;
    private final AppointmentService appointmentService;

    public DataInitializer(
        PatientRepository patientRepository,
        DoctorRepository doctorRepository,
        DoctorSupervisorRepository doctorSupervisorRepository,
        ReceptionistRepository receptionistRepository,
        SupervisorRepository supervisorRepository,
        DepartmentRepository departmentRepository,
        SpecializationRepository specializationRepository,
        WorkScheduleRepository workScheduleRepository,
        PatientRegistrationRepository patientRegistrationRepository,
        MedicalRecordRepository medicalRecordRepository,
        MedicationRepository medicationRepository,
        AppointmentService appointmentService
    ) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.doctorSupervisorRepository = doctorSupervisorRepository;
        this.receptionistRepository = receptionistRepository;
        this.supervisorRepository = supervisorRepository;
        this.departmentRepository = departmentRepository;
        this.specializationRepository = specializationRepository;
        this.workScheduleRepository = workScheduleRepository;
        this.patientRegistrationRepository = patientRegistrationRepository;
        this.medicalRecordRepository = medicalRecordRepository;
        this.medicationRepository = medicationRepository;
        this.appointmentService = appointmentService;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (patientRepository.count() > 0 || doctorRepository.count() > 0 || receptionistRepository.count() > 0) {
            return;
        }

        Receptionist receptionist = receptionistRepository.save(createReceptionist());

        Patient anna = createPatient(
            "Anna",
            "Nowak",
            LocalDate.of(1990, 4, 12),
            "anna.nowak@example.com",
            "Warsaw",
            "Prosta",
            10,
            14,
            "+48900111222"
        );
        anna.changeToPublicInsurance("NFZ-ANNA-001", LocalDate.now().plusYears(1));

        Patient piotr = createPatient(
            "Piotr",
            "Zielinski",
            LocalDate.of(1984, 9, 3),
            "piotr.zielinski@example.com",
            "Warsaw",
            "Mokotowska",
            21,
            6,
            "+48900111223"
        );
        piotr.changeToPrivateInsurance(new BigDecimal("0.15"), false);

        anna = patientRepository.save(anna);
        piotr = patientRepository.save(piotr);

        patientRegistrationRepository.save(receptionist.registerPatient(anna, LocalDate.now().minusMonths(8)));
        patientRegistrationRepository.save(receptionist.registerPatient(piotr, LocalDate.now().minusMonths(2)));

        Specialization cardiology = specializationRepository.save(new Specialization("Cardiology"));
        Specialization internalMedicine = specializationRepository.save(new Specialization("Internal medicine"));

        Doctor doctorKowalski = createDoctor(
            "Jan",
            "Kowalski",
            "jan.kowalski@example.com",
            101,
            "MED-10001",
            new BigDecimal("220.00"),
            "+48900222333"
        );
        doctorKowalski.addSpecialization(cardiology);
        doctorKowalski.addSpecialization(internalMedicine);
        doctorKowalski = doctorRepository.save(doctorKowalski);
        createWeekdaySchedule(doctorKowalski, LocalTime.of(8, 0), LocalTime.of(16, 0));

        Doctor doctorWisniewska = createDoctor(
            "Maria",
            "Wisniewska",
            "maria.wisniewska@example.com",
            102,
            "MED-10002",
            new BigDecimal("200.00"),
            "+48900222334"
        );
        doctorWisniewska.addSpecialization(internalMedicine);
        doctorWisniewska = doctorRepository.save(doctorWisniewska);
        createWeekdaySchedule(doctorWisniewska, LocalTime.of(10, 0), LocalTime.of(14, 0));

        Supervisor supervisor = supervisorRepository.save(createSupervisor());
        DoctorSupervisor doctorSupervisor = createDoctorSupervisor();
        doctorSupervisor.addSpecialization(cardiology);
        doctorSupervisor = doctorSupervisorRepository.save(doctorSupervisor);
        createWeekdaySchedule(doctorSupervisor, LocalTime.of(9, 0), LocalTime.of(15, 0));

        Department cardiologyDepartment = new Department("Cardiology Department", "+48221234567");
        cardiologyDepartment.addStaff(receptionist);
        cardiologyDepartment.addStaff(doctorKowalski);
        cardiologyDepartment.addStaff(doctorWisniewska);
        cardiologyDepartment.addStaff(doctorSupervisor);
        cardiologyDepartment.assignSupervisor(supervisor);
        departmentRepository.save(cardiologyDepartment);

        LocalDate demoDate = nextWeekday(LocalDate.now().plusDays(1));
        appointmentService.scheduleAppointment(
            anna.getEntityId(),
            doctorKowalski.getEntityId(),
            receptionist.getEntityId(),
            demoDate,
            LocalTime.of(9, 0),
            "Demo appointment occupying the 09:00 slot"
        );

        appointmentService.scheduleAppointment(
            piotr.getEntityId(),
            doctorWisniewska.getEntityId(),
            receptionist.getEntityId(),
            demoDate,
            LocalTime.of(10, 0),
            "Demo consultation"
        );

        Medication amoxicillin = medicationRepository.save(new Medication("Amoxicillin", new BigDecimal("28.90")));
        Medication ibuprofen = medicationRepository.save(new Medication("Ibuprofen", new BigDecimal("16.50")));
        Medication loratadine = medicationRepository.save(new Medication("Loratadine", new BigDecimal("18.20")));
        ibuprofen.addSubstitute(loratadine);

        MedicalRecord allergyRecord = doctorKowalski.addDiagnosis(
            anna,
            "Seasonal allergy requiring short-term medication",
            Severity.MINOR
        );
        Prescription prescription = doctorKowalski.writePrescription(allergyRecord, 14);
        doctorKowalski.prescribeMedication(prescription, loratadine);
        doctorKowalski.prescribeMedication(prescription, ibuprofen);
        medicalRecordRepository.save(allergyRecord);

        MedicalRecord infectionRecord = doctorWisniewska.addDiagnosis(
            piotr,
            "Upper respiratory tract infection",
            Severity.MODERATE
        );
        Prescription infectionPrescription = doctorWisniewska.writePrescription(infectionRecord, 7);
        doctorWisniewska.prescribeMedication(infectionPrescription, amoxicillin);
        medicalRecordRepository.save(infectionRecord);
    }

    private static Receptionist createReceptionist() {
        User user = new User(
            "Ewa",
            "Recepcjonistka",
            LocalDate.of(1988, 5, 20),
            "ewa.recepcja@example.com",
            new Address("Warsaw", "Kliniczna", 1)
        );
        user.setPassword(DEMO_PASSWORD);
        user.addPhoneNumber("+48123123123");
        return new Receptionist(user, new BigDecimal("5200.00"), LocalDate.now().minusYears(3), 1, "101");
    }

    private static Patient createPatient(
        String name,
        String surname,
        LocalDate dateOfBirth,
        String email,
        String city,
        String street,
        int buildingNumber,
        Integer apartmentNumber,
        String phoneNumber
    ) {
        User user = new User(name, surname, dateOfBirth, email, new Address(city, street, buildingNumber, apartmentNumber));
        user.addPhoneNumber(phoneNumber);
        return new Patient(user);
    }

    private static Doctor createDoctor(
        String name,
        String surname,
        String email,
        int officeNumber,
        String licenseNumber,
        BigDecimal consultationFee,
        String phoneNumber
    ) {
        User user = new User(
            name,
            surname,
            LocalDate.of(1978, 1, 15),
            email,
            new Address("Warsaw", "Lekarska", officeNumber)
        );
        user.setPassword(DEMO_PASSWORD);
        user.addPhoneNumber(phoneNumber);
        return new Doctor(
            user,
            new BigDecimal("12000.00"),
            LocalDate.now().minusYears(5),
            officeNumber,
            licenseNumber,
            consultationFee
        );
    }

    private static Supervisor createSupervisor() {
        User user = new User(
            "Tomasz",
            "Kierownik",
            LocalDate.of(1975, 11, 8),
            "tomasz.kierownik@example.com",
            new Address("Warsaw", "Organizacyjna", 3)
        );
        user.setPassword(DEMO_PASSWORD);
        user.addPhoneNumber("+48900333444");
        return new Supervisor(
            user,
            new BigDecimal("14000.00"),
            LocalDate.now().minusYears(7),
            201,
            new BigDecimal("0.20")
        );
    }

    private static DoctorSupervisor createDoctorSupervisor() {
        User user = new User(
            "Katarzyna",
            "Ordynator",
            LocalDate.of(1972, 2, 17),
            "katarzyna.ordynator@example.com",
            new Address("Warsaw", "Lekarska", 103)
        );
        user.setPassword(DEMO_PASSWORD);
        user.addPhoneNumber("+48900444555");
        return new DoctorSupervisor(
            user,
            new BigDecimal("15000.00"),
            LocalDate.now().minusYears(10),
            103,
            "MED-20001",
            new BigDecimal("260.00"),
            new BigDecimal("0.25")
        );
    }

    private void createWeekdaySchedule(Doctor doctor, LocalTime startTime, LocalTime endTime) {
        WorkSchedule schedule = new WorkSchedule(doctor, LocalDate.now().minusMonths(1));
        schedule.addWorkDay(Day.MONDAY, startTime, endTime);
        schedule.addWorkDay(Day.TUESDAY, startTime, endTime);
        schedule.addWorkDay(Day.WEDNESDAY, startTime, endTime);
        schedule.addWorkDay(Day.THURSDAY, startTime, endTime);
        schedule.addWorkDay(Day.FRIDAY, startTime, endTime);
        workScheduleRepository.save(schedule);
    }

    private static LocalDate nextWeekday(LocalDate date) {
        LocalDate result = date;
        while (result.getDayOfWeek() == DayOfWeek.SATURDAY || result.getDayOfWeek() == DayOfWeek.SUNDAY) {
            result = result.plusDays(1);
        }
        return result;
    }
}
