package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Insurance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface InsuranceRepository extends JpaRepository<Insurance, Long> {
}
