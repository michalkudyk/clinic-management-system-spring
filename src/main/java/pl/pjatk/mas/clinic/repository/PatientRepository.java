package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Patient;
import pl.pjatk.mas.clinic.model.PatientRegistration;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientRepository extends JpaRepository<Patient, Long> {

    @Override
    @EntityGraph(attributePaths = "user")
    List<Patient> findAll();

    @EntityGraph(attributePaths = "medicalRecords")
    @Query("select p from Patient p where p.id = :id")
    Optional<Patient> findByIdWithMedicalRecords(@Param("id") Long id);

    @EntityGraph(attributePaths = {
        "user",
        "registration",
        "registration.receptionist",
        "registration.receptionist.user"
    })
    @Query("select p from Patient p where p.id = :id")
    Optional<Patient> findByIdWithRegistrations(@Param("id") Long id);

    @Query("""
        select p from Patient p
        join fetch p.user u
        join fetch p.insurance i
        left join fetch i.privateInsurance
        left join fetch i.publicInsurance
        left join fetch p.registration
        order by u.surname, u.name
        """)
    List<Patient> findAllForOverview();

    @Query("select p.registration from Patient p where p.id = :patientId")
    Optional<PatientRegistration> findRegistrationByPatientId(@Param("patientId") Long patientId);
}
