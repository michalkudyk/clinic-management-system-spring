package pl.pjatk.mas.clinic.repository;

import org.jspecify.annotations.NonNull;
import pl.pjatk.mas.clinic.model.Doctor;
import pl.pjatk.mas.clinic.model.Specialization;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    @Override
    @EntityGraph(attributePaths = "user")
    @NonNull
    List<Doctor> findAll();

    @EntityGraph(attributePaths = "specializations")
    @Query("select d from Doctor d where d.id = :id")
    Optional<Doctor> findByIdWithSpecializations(@Param("id") Long id);

    @EntityGraph(attributePaths = {
        "user",
        "appointments",
        "appointments.patient",
        "appointments.patient.user",
        "appointments.doctor",
        "appointments.doctor.user",
        "appointments.receptionist",
        "appointments.receptionist.user"
    })
    @Query("select d from Doctor d where d.id = :id")
    Optional<Doctor> findByIdWithAppointments(@Param("id") Long id);

    @Query("select s from Doctor d join d.specializations s where d.id = :doctorId")
    List<Specialization> findSpecializationsByDoctorId(@Param("doctorId") Long doctorId);
}
