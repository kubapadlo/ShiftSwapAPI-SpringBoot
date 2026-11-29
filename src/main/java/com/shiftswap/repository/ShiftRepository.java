package com.shiftswap.repository;

import com.shiftswap.dto.EmployeeHours;
import com.shiftswap.entity.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Set;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    // ------n+1------
    @Query("select s from Shift s join fetch s.employee where s.startsAt between :from and :to order by s.startsAt")
    List<Shift> findAllWithEmployee(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    @Query("""
            select new com.shiftswap.dto.EmployeeHours(e.name, e.email, sum((s.endsAt - s.startsAt) by minute))
            from Shift s join s.employee e
            where s.startsAt between :from and :to
            group by e.id, e.name, e.email
            order by e.name
            """)
    List<EmployeeHours> sumMinutesByEmployee(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<Shift> findByEmployeeEmailAndStartsAtAfterOrderByStartsAt(String email, LocalDateTime startsAt);

    @Query("select distinct s.employee.id from Shift s where s.startsAt < :to and s.endsAt > :from")
    Set<Long> findEmployeeIdsWorkingBetween(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);
}
