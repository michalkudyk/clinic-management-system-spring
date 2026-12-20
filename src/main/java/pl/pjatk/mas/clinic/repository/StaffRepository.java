package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Staff;
import org.springframework.data.jpa.repository.JpaRepository;

public interface StaffRepository extends JpaRepository<Staff, Long> {
}
