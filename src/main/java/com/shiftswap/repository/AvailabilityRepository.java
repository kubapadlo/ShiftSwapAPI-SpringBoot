package com.shiftswap.repository;

import com.shiftswap.entity.Availability;
import com.shiftswap.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalTime;
import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    List<Availability> findByUserEmailOrderByDayOfWeekAscFromTimeAsc(String email);

    void deleteByUserId(Long userId);

    @Query("""
            select distinct u from Availability a join a.user u
            where a.dayOfWeek = :dayOfWeek and a.fromTime <= :from and a.toTime >= :to
            order by u.name
            """)
    List<User> findUsersAvailable(@Param("dayOfWeek") int dayOfWeek, @Param("from") LocalTime from,
                                  @Param("to") LocalTime to);
}
