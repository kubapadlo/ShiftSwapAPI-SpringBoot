package com.shiftswap.repository;

import com.shiftswap.dto.EmployeeHours;
import com.shiftswap.entity.Role;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class ShiftHoursQueryTest {

    @Autowired
    private ShiftRepository shiftRepository;

    @Autowired
    private UserRepository userRepository;

    @Test
    void sumsMinutesPerEmployeeWithinRange() {
        User anna = userRepository.save(new User("hours-anna@test.dev", "hash", "Anna", Role.EMPLOYEE));
        User bob = userRepository.save(new User("hours-bob@test.dev", "hash", "Bob", Role.EMPLOYEE));
        saveShift(anna, LocalDateTime.of(2099, 3, 2, 8, 0), LocalDateTime.of(2099, 3, 2, 16, 0));
        saveShift(anna, LocalDateTime.of(2099, 3, 3, 8, 0), LocalDateTime.of(2099, 3, 3, 12, 30));
        saveShift(bob, LocalDateTime.of(2099, 3, 4, 22, 0), LocalDateTime.of(2099, 3, 5, 6, 0));
        saveShift(bob, LocalDateTime.of(2099, 4, 1, 8, 0), LocalDateTime.of(2099, 4, 1, 16, 0));

        List<EmployeeHours> result = shiftRepository.sumMinutesByEmployee(
                LocalDateTime.of(2099, 3, 1, 0, 0), LocalDateTime.of(2099, 3, 31, 23, 59));

        assertEquals(List.of(
                new EmployeeHours("Anna", "hours-anna@test.dev", 750),
                new EmployeeHours("Bob", "hours-bob@test.dev", 480)), result);
    }

    private void saveShift(User employee, LocalDateTime startsAt, LocalDateTime endsAt) {
        Shift shift = new Shift();
        shift.setEmployee(employee);
        shift.setStartsAt(startsAt);
        shift.setEndsAt(endsAt);
        shiftRepository.save(shift);
    }
}
