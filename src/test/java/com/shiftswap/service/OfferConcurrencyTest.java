package com.shiftswap.service;

import com.shiftswap.entity.*;
import com.shiftswap.repository.RefreshTokenRepository;
import com.shiftswap.repository.ShiftOfferRepository;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.dao.ConcurrencyFailureException;
import org.springframework.test.context.ActiveProfiles;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.*;

import static org.junit.jupiter.api.Assertions.assertEquals;

// ------concurrency-test------
@SpringBootTest
@ActiveProfiles("test")
class OfferConcurrencyTest {

    // najbliższy przyszły poniedziałek, żeby zmiany nie były jeszcze rozpoczęte
    private static final LocalDateTime MONDAY =
            LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atTime(8, 0);

    @Autowired
    private OfferService offerService;

    @Autowired
    private ShiftOfferRepository shiftOfferRepository;

    @Autowired
    private ShiftRepository shiftRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private UserRepository userRepository;

    @BeforeEach
    void cleanDatabase() {
        shiftOfferRepository.deleteAll();
        shiftRepository.deleteAll();
        refreshTokenRepository.deleteAll();
        userRepository.deleteAll();
    }

    @Test
    void tenEmployeesTakeSameOfferOnlyOneSucceeds() throws Exception {
        User owner = createUser("owner");
        ShiftOffer offer = createOffer(createShift(owner, MONDAY, 8));

        List<String> takers = new ArrayList<>();
        for (int i = 1; i <= 10; i++) {
            takers.add(createUser("taker" + i).getEmail());
        }

        ExecutorService executor = Executors.newFixedThreadPool(10);
        CountDownLatch start = new CountDownLatch(1);
        List<Future<?>> futures = new ArrayList<>();
        for (String email : takers) {
            futures.add(executor.submit(() -> {
                start.await();
                return offerService.takeOffer(offer.getId(), email);
            }));
        }
        start.countDown();

        int successes = 0;
        int concurrencyFailures = 0;
        for (Future<?> future : futures) {
            try {
                future.get();
                successes++;
            } catch (ExecutionException e) {
                if (e.getCause() instanceof ConcurrencyFailureException) {
                    concurrencyFailures++;
                }
            }
        }
        executor.shutdown();

        assertEquals(1, successes);
        assertEquals(9, concurrencyFailures);
        assertEquals(OfferStatus.TAKEN, shiftOfferRepository.findById(offer.getId()).orElseThrow().getStatus());
    }

    private User createUser(String name) {
        return userRepository.save(new User(name + "@test.dev", "hash", name, Role.EMPLOYEE));
    }

    private Shift createShift(User employee, LocalDateTime startsAt, double hours) {
        Shift shift = new Shift();
        shift.setEmployee(employee);
        shift.setStartsAt(startsAt);
        shift.setEndsAt(startsAt.plusMinutes((long) (hours * 60)));
        return shiftRepository.save(shift);
    }

    private ShiftOffer createOffer(Shift shift) {
        return shiftOfferRepository.save(ShiftOffer.open(shift, LocalDateTime.now()));
    }
}
