package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.Supervisor;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface SupervisorRepository extends JpaRepository<Supervisor, Long> {

    @Override
    @EntityGraph(attributePaths = "user")
    List<Supervisor> findAll();
}
