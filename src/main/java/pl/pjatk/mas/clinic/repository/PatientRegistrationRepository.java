package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.PatientRegistration;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface PatientRegistrationRepository extends JpaRepository<PatientRegistration, Long> {

    @EntityGraph(attributePaths = {"patient", "patient.user", "receptionist", "receptionist.user"})
    @Query("select r from PatientRegistration r where r.id = :id")
    Optional<PatientRegistration> findByIdWithPatientAndReceptionist(@Param("id") Long id);

    @EntityGraph(attributePaths = {"patient", "patient.user", "receptionist", "receptionist.user"})
    @Query("select r from PatientRegistration r where r.patient.id = :patientId")
    Optional<PatientRegistration> findByPatientIdWithReceptionist(@Param("patientId") Long patientId);

    @EntityGraph(attributePaths = {"patient", "patient.user", "receptionist", "receptionist.user"})
    @Query("select r from PatientRegistration r where r.receptionist.id = :receptionistId")
    List<PatientRegistration> findByReceptionistIdWithPatients(@Param("receptionistId") Long receptionistId);
}
