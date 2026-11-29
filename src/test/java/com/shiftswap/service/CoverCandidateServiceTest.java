package com.shiftswap.service;

import com.shiftswap.dto.CoverCandidate;
import com.shiftswap.entity.Availability;
import com.shiftswap.entity.Role;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.repository.AvailabilityRepository;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

// baza testowa może zawierać inne dane, więc sprawdzamy tylko własnych użytkowników
@SpringBootTest
@ActiveProfiles("test")
@Transactional
class CoverCandidateServiceTest {

    private static final LocalDateTime MONDAY =
            LocalDate.of(2099, 3, 1).with(TemporalAdjusters.nextOrSame(DayOfWeek.MONDAY)).atTime(8, 0);

    @Autowired
    private CoverCandidateService coverCandidateService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ShiftRepository shiftRepository;

    @Autowired
    private AvailabilityRepository availabilityRepository;

    private User owner;
    private Shift shift;

    @BeforeEach
    void setUp() {
        owner = availableOnMonday("cover-owner", 6, 18);
        shift = saveShift(owner, MONDAY, 8);
    }

    @Test
    void availableAndFreeColleagueIsCandidate() {
        User jan = availableOnMonday("cover-jan", 6, 18);

        assertTrue(candidates().contains(candidate(jan)));
    }

    @Test
    void ownerIsNotCandidate() {
        assertFalse(candidates().contains(candidate(owner)));
    }

    @Test
    void colleagueWithOverlappingShiftIsNotCandidate() {
        User piotr = availableOnMonday("cover-piotr", 6, 18);
        saveShift(piotr, MONDAY.plusHours(6), 8);

        assertFalse(candidates().contains(candidate(piotr)));
    }

    @Test
    void colleagueAvailableOnlyForPartOfShiftIsNotCandidate() {
        User ewa = availableOnMonday("cover-ewa", 10, 18);

        assertFalse(candidates().contains(candidate(ewa)));
    }

    @Test
    void cannotLookForCoverOfSomeoneElsesShift() {
        User jan = availableOnMonday("cover-jan", 6, 18);

        assertThrows(BusinessException.class,
                () -> coverCandidateService.findCoverCandidates(shift.getId(), jan.getEmail()));
    }

    private List<CoverCandidate> candidates() {
        return coverCandidateService.findCoverCandidates(shift.getId(), owner.getEmail());
    }

    private CoverCandidate candidate(User user) {
        return new CoverCandidate(user.getId(), user.getName());
    }

    private User availableOnMonday(String name, int fromHour, int toHour) {
        User user = userRepository.save(new User(name + "@test.dev", "hash", name, Role.EMPLOYEE));
        availabilityRepository.save(
                new Availability(user, DayOfWeek.MONDAY, LocalTime.of(fromHour, 0), LocalTime.of(toHour, 0)));
        return user;
    }

    private Shift saveShift(User employee, LocalDateTime startsAt, int hours) {
        Shift saved = new Shift();
        saved.setEmployee(employee);
        saved.setStartsAt(startsAt);
        saved.setEndsAt(startsAt.plusHours(hours));
        return shiftRepository.save(saved);
    }
}
