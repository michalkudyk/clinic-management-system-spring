package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Prescription;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {

    @EntityGraph(attributePaths = "medications")
    @Query("select p from Prescription p where p.id = :id")
    Optional<Prescription> findByIdWithMedications(@Param("id") Long id);
}
