package pl.pjatk.mas.clinic.repository;

import pl.pjatk.mas.clinic.model.WorkDay;
import pl.pjatk.mas.clinic.model.WorkSchedule;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface WorkScheduleRepository extends JpaRepository<WorkSchedule, Long> {

    @EntityGraph(attributePaths = "workDays")
    @Query("select s from WorkSchedule s where s.id = :id")
    Optional<WorkSchedule> findByIdWithWorkDays(@Param("id") Long id);

    @Query("select wd from WorkSchedule ws join ws.workDays wd where ws.id = :scheduleId")
    List<WorkDay> findWorkDaysByScheduleId(@Param("scheduleId") Long scheduleId);
}
