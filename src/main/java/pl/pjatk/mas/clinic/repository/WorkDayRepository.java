package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.WorkDay;
import org.springframework.data.jpa.repository.JpaRepository;

public interface WorkDayRepository extends JpaRepository<WorkDay, Long> {
}
