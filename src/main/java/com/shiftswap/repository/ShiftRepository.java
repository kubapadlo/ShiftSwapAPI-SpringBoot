package com.shiftswap.repository;

import com.shiftswap.entity.Shift;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface ShiftRepository extends JpaRepository<Shift, Long> {

    // ------n+1------
    @Query("select s from Shift s join fetch s.employee where s.startsAt between :from and :to order by s.startsAt")
    List<Shift> findAllWithEmployee(@Param("from") LocalDateTime from, @Param("to") LocalDateTime to);

    List<Shift> findByEmployeeEmailAndStartsAtAfterOrderByStartsAt(String email, LocalDateTime startsAt);

    List<Shift> findByEmployeeEmailAndStartsAtBetween(String email, LocalDateTime from, LocalDateTime to);
}
