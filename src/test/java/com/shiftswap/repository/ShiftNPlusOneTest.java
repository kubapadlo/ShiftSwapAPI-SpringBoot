package com.shiftswap.repository;

import com.shiftswap.entity.Role;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import jakarta.persistence.EntityManager;
import org.hibernate.SessionFactory;
import org.hibernate.stat.Statistics;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

@SpringBootTest(properties = "spring.jpa.properties.hibernate.generate_statistics=true")
@ActiveProfiles("test")
@Transactional
class ShiftNPlusOneTest {

    @Autowired
    private ShiftRepository shiftRepository;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private EntityManager entityManager;

    private final List<Long> shiftIds = new ArrayList<>();
    private Statistics statistics;

    @BeforeEach
    void createThreeShiftsForThreeEmployees() {
        for (int i = 1; i <= 3; i++) {
            User employee = new User();
            employee.setEmail("n-plus-one-" + i + "@test.dev");
            employee.setPasswordHash("hash");
            employee.setName("Employee " + i);
            employee.setRole(Role.EMPLOYEE);
            userRepository.save(employee);

            Shift shift = new Shift();
            shift.setEmployee(employee);
            shift.setStartsAt(LocalDateTime.of(2099, 1, i, 8, 0));
            shift.setEndsAt(LocalDateTime.of(2099, 1, i, 16, 0));
            shiftRepository.save(shift);
            shiftIds.add(shift.getId());
        }
        entityManager.flush();
        entityManager.clear();

        statistics = entityManager.getEntityManagerFactory().unwrap(SessionFactory.class).getStatistics();
        statistics.clear();
    }

    @Test
    void withoutJoinFetchEveryEmployeeNeedsExtraQuery() {
        List<Shift> shifts = shiftRepository.findAllById(shiftIds);
        for (Shift shift : shifts) {
            shift.getEmployee().getName();
        }

        assertEquals(1 + 3, statistics.getPrepareStatementCount());
    }

    @Test
    void joinFetchLoadsShiftsWithEmployeesInOneQuery() {
        List<Shift> shifts = shiftRepository.findAllWithEmployee(
                LocalDateTime.of(2099, 1, 1, 0, 0), LocalDateTime.of(2099, 1, 31, 23, 59));
        for (Shift shift : shifts) {
            shift.getEmployee().getName();
        }

        assertEquals(3, shifts.size());
        assertEquals(1, statistics.getPrepareStatementCount());
    }
}
