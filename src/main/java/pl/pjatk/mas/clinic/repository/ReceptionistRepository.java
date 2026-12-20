package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.PatientRegistration;
import pl.pjatk.mas.clinic.model.Receptionist;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ReceptionistRepository extends JpaRepository<Receptionist, Long> {

    @Override
    @EntityGraph(attributePaths = "user")
    List<Receptionist> findAll();

    @EntityGraph(attributePaths = {"user", "registrations", "registrations.patient", "registrations.patient.user"})
    @Query("select r from Receptionist r where r.id = :id")
    Optional<Receptionist> findByIdWithRegistrations(@Param("id") Long id);

    @Query("select pr from Receptionist r join r.registrations pr where r.id = :receptionistId")
    List<PatientRegistration> findRegistrationsByReceptionistId(@Param("receptionistId") Long receptionistId);
}
