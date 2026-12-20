package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Specialization;
import org.springframework.data.jpa.repository.JpaRepository;

public interface SpecializationRepository extends JpaRepository<Specialization, Long> {
}
