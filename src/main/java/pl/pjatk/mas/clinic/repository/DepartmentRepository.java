package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Department;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
}
