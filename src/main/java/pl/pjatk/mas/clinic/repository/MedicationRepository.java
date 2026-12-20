package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Medication;
import org.springframework.data.jpa.repository.JpaRepository;

public interface MedicationRepository extends JpaRepository<Medication, Long> {
}
