package com.shiftswap.repository;

import com.shiftswap.entity.Availability;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface AvailabilityRepository extends JpaRepository<Availability, Long> {

    List<Availability> findByUserEmailOrderByDayOfWeekAscFromTimeAsc(String email);

    void deleteByUserId(Long userId);
}
