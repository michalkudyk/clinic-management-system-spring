package pl.pjatk.mas.clinic.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import pl.pjatk.mas.clinic.model.Appointment;
import pl.pjatk.mas.clinic.model.Day;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.Patient;
import pl.pjatk.mas.clinic.model.Receptionist;
import pl.pjatk.mas.clinic.model.Status;
import pl.pjatk.mas.clinic.model.WorkDay;
import pl.pjatk.mas.clinic.model.WorkSchedule;
import pl.pjatk.mas.clinic.repository.AppointmentRepository;
import pl.pjatk.mas.clinic.repository.DoctorRepository;
import pl.pjatk.mas.clinic.repository.PatientRepository;
import pl.pjatk.mas.clinic.repository.ReceptionistRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.*;

@Service
public class AppointmentService {

    private static final int APPOINTMENT_DURATION_MINUTES = 30;

    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final ReceptionistRepository receptionistRepository;
    private final AppointmentRepository appointmentRepository;

    public AppointmentService(
        PatientRepository patientRepository,
        DoctorRepository doctorRepository,
        ReceptionistRepository receptionistRepository,
        AppointmentRepository appointmentRepository
    ) {
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.receptionistRepository = receptionistRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public List<Patient> getPatients() {
        return patientRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Doctor> getDoctors() {
        return doctorRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Receptionist> getReceptionists() {
        return receptionistRepository.findAll();
    }

    @Transactional(readOnly = true)
    public List<Appointment> getAllAppointments() {
        return appointmentRepository.findAllOrderedByDate();
    }

    @Transactional(readOnly = true)
    public List<Appointment> getAppointmentsForDoctor(Long doctorId) {
        return getAppointmentsForDoctorThroughAssociation(doctorId);
    }

    @Transactional(readOnly = true)
    public List<Appointment> getAppointmentsForDoctorThroughAssociation(Long doctorId) {
        Doctor doctor = doctorRepository.findByIdWithAppointments(
                Objects.requireNonNull(doctorId, "Doctor id cannot be null")
        ).orElseThrow(() -> new IllegalArgumentException("Doctor not found: " + doctorId));

        return doctor.getAppointments()
                     .stream()
                     .sorted(Comparator.comparing(Appointment::getDate))
                     .toList();
    }

    @Transactional(readOnly = true)
    public List<LocalTime> findAvailableHours(Long doctorId, LocalDate date) {
        Doctor doctor = findDoctor(doctorId);
        LocalDate appointmentDate = requireDate(date);
        validateNotPastDate(appointmentDate);

        WorkDay workDay = findWorkDayForDate(doctor, appointmentDate);
        List<LocalTime> slots = generateSlots(workDay, appointmentDate);
        if (slots.isEmpty()) {
            return slots;
        }

        Set<LocalTime> occupiedTimes = findOccupiedTimes(doctor, appointmentDate);
        return slots.stream()
                    .filter(slot -> !occupiedTimes.contains(slot))
                    .sorted()
                    .toList();
    }

    @Transactional
    public Appointment scheduleAppointment(
        Long patientId,
        Long doctorId,
        Long receptionistId,
        LocalDate date,
        LocalTime time,
        String description
    ) {
        Patient patient = findPatient(patientId);
        Doctor doctor = findDoctor(doctorId);
        Receptionist receptionist = findReceptionist(receptionistId);
        LocalDate appointmentDate = requireDate(date);
        LocalTime appointmentTime = requireTime(time);
        LocalDateTime appointmentDateTime = LocalDateTime.of(appointmentDate, appointmentTime);

        validateNotPastDateTime(appointmentDateTime);
        WorkDay workDay = findWorkDayForDate(doctor, appointmentDate);
        validateTimeWithinWorkDay(appointmentTime, workDay);
        validateTimeIsGeneratedSlot(appointmentTime, workDay, appointmentDate);
        validateNoCollision(doctor, appointmentDateTime);

        Appointment appointment = new Appointment(patient, doctor, receptionist, appointmentDateTime, description);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment cancelAppointment(Long appointmentId) {
        Appointment appointment = appointmentRepository.findById(
            Objects.requireNonNull(appointmentId, "Appointment id cannot be null")
        ).orElseThrow(() -> new IllegalArgumentException("Appointment not found: " + appointmentId));

        if (appointment.getStatus() == Status.COMPLETED) {
            throw new IllegalStateException("Completed appointment cannot be canceled");
        }
        if (appointment.getStatus() == Status.CANCELED) {
            throw new IllegalStateException("Appointment is already canceled");
        }

        appointment.cancel();
        return appointmentRepository.save(appointment);
    }

    private Patient findPatient(Long patientId) {
        return patientRepository.findById(Objects.requireNonNull(patientId, "Patient id cannot be null"))
            .orElseThrow(() -> new IllegalArgumentException("Patient not found: " + patientId));
    }

    private Doctor findDoctor(Long doctorId) {
        return doctorRepository.findById(Objects.requireNonNull(doctorId, "Doctor id cannot be null"))
            .orElseThrow(() -> new IllegalArgumentException("Doctor not found: " + doctorId));
    }

    private Receptionist findReceptionist(Long receptionistId) {
        return receptionistRepository.findById(Objects.requireNonNull(receptionistId, "Receptionist id cannot be null"))
            .orElseThrow(() -> new IllegalArgumentException("Receptionist not found: " + receptionistId));
    }

    private static LocalDate requireDate(LocalDate date) {
        return Objects.requireNonNull(date, "Appointment date cannot be null");
    }

    private static LocalTime requireTime(LocalTime time) {
        return Objects.requireNonNull(time, "Appointment time cannot be null");
    }

    private static void validateNotPastDate(LocalDate date) {
        if (date.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException("Appointment date cannot be in the past");
        }
    }

    private static void validateNotPastDateTime(LocalDateTime dateTime) {
        if (dateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment date and time cannot be in the past");
        }
    }

    private WorkDay findWorkDayForDate(Doctor doctor, LocalDate date) {
        Day day = toClinicDay(date);
        WorkSchedule schedule = doctor.getSchedules()
                .stream()
                .filter(candidate -> isScheduleValidForDate(candidate, date))
                .max(Comparator.comparing(WorkSchedule::getValidFrom))
                .orElseThrow(() -> new IllegalStateException("Doctor has no valid work schedule for selected date"));

        return schedule.getWorkDays()
                       .stream()
                       .filter(workDay -> workDay.getDayOfTheWeek() == day)
                       .findFirst()
                       .orElseThrow(() -> new IllegalStateException("Doctor does not work on selected day"));
    }

    private static boolean isScheduleValidForDate(WorkSchedule schedule, LocalDate date) {
        return !schedule.getValidFrom().isAfter(date)
            && (schedule.getValidTo() == null || !schedule.getValidTo().isBefore(date));
    }

    private static Day toClinicDay(LocalDate date) {
        try {
            return Day.valueOf(date.getDayOfWeek().name());
        } catch (IllegalArgumentException exception) {
            throw new IllegalStateException("Doctor does not work on selected day", exception);
        }
    }

    private List<LocalTime> generateSlots(WorkDay workDay, LocalDate date) {
        List<LocalTime> slots = new ArrayList<>();
        LocalTime latestStart = workDay.getEndTime().minusMinutes(APPOINTMENT_DURATION_MINUTES);
        for (LocalTime slot = workDay.getStartTime();
             !slot.isAfter(latestStart);
             slot = slot.plusMinutes(APPOINTMENT_DURATION_MINUTES)
        ) {
            if (!LocalDateTime.of(date, slot).isBefore(LocalDateTime.now())) {
                slots.add(slot);
            }
        }
        return slots;
    }

    private Set<LocalTime> findOccupiedTimes(Doctor doctor, LocalDate date) {
        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
        List<Appointment> appointments = appointmentRepository.findActiveForDoctorBetween(
            doctor,
            dayStart,
            dayEnd,
            Status.CANCELED
        );

        Set<LocalTime> occupiedTimes = new HashSet<>();
        for (Appointment appointment : appointments) {
            occupiedTimes.add(appointment.getDate().toLocalTime());
        }
        return occupiedTimes;
    }

    private static void validateTimeWithinWorkDay(LocalTime time, WorkDay workDay) {
        LocalTime latestStart = workDay.getEndTime().minusMinutes(APPOINTMENT_DURATION_MINUTES);
        if (time.isBefore(workDay.getStartTime()) || time.isAfter(latestStart)) {
            throw new IllegalArgumentException("Selected time is outside doctor's working hours");
        }
    }

    private void validateTimeIsGeneratedSlot(LocalTime time, WorkDay workDay, LocalDate date) {
        if (!generateSlots(workDay, date).contains(time)) {
            throw new IllegalArgumentException("Selected time is not an available appointment slot");
        }
    }

    private void validateNoCollision(Doctor doctor, LocalDateTime dateTime) {
        boolean collisionExists = appointmentRepository.existsActiveAt(
            doctor,
            dateTime,
            Status.CANCELED
        );
        if (collisionExists) {
            throw new IllegalStateException("Selected appointment time is already occupied");
        }
    }
}
