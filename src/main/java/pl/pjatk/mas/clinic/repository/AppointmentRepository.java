package pl.pjatk.mas.clinic.repository;

import org.springframework.data.jpa.repository.JpaRepository;
import pl.pjatk.mas.clinic.model.Appointment;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.Patient;
import pl.pjatk.mas.clinic.model.Status;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByDoctorAndDateBetween(Doctor doctor, LocalDateTime start, LocalDateTime end);

    @Query("""
        select a from Appointment a
        where a.doctor = :doctor
          and a.date >= :start
          and a.date < :end
          and a.status <> :excludedStatus
        """)
    List<Appointment> findActiveForDoctorBetween(
        @Param("doctor") Doctor doctor,
        @Param("start") LocalDateTime start,
        @Param("end") LocalDateTime end,
        @Param("excludedStatus") Status excludedStatus
    );

    List<Appointment> findByPatientOrderByDateDesc(Patient patient);

    @Query("select a.patient.id, count(a) from Appointment a group by a.patient.id")
    List<Object[]> countAppointmentsGroupedByPatientId();

    @EntityGraph(attributePaths = {
        "patient",
        "patient.user",
        "doctor",
        "doctor.user",
        "receptionist",
        "receptionist.user"
    })
    @Query("select a from Appointment a order by a.date asc")
    List<Appointment> findAllOrderedByDate();

    @Query("""
        select count(a) > 0 from Appointment a
        where a.doctor = :doctor
          and a.date = :date
          and a.status <> :excludedStatus
        """)
    boolean existsActiveAt(
        @Param("doctor") Doctor doctor,
        @Param("date") LocalDateTime date,
        @Param("excludedStatus") Status excludedStatus
    );
}
