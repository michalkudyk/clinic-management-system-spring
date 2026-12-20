package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.PublicInsurance;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PublicInsuranceRepository extends JpaRepository<PublicInsurance, Long> {
}
