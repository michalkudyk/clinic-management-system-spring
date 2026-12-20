package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.MedicalRecord;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {

    @EntityGraph(attributePaths = "prescriptions")
    @Query("select r from MedicalRecord r where r.id = :id")
    Optional<MedicalRecord> findByIdWithPrescriptions(@Param("id") Long id);
}
