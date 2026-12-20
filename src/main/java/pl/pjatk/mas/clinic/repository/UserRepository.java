package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.User;
import org.springframework.data.jpa.repository.JpaRepository;

public interface UserRepository extends JpaRepository<User, Long> {
}
