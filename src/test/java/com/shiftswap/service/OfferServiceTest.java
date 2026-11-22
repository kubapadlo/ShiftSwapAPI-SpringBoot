package com.shiftswap.service;

import com.shiftswap.dto.OfferResponse;
import com.shiftswap.entity.OfferStatus;
import com.shiftswap.entity.Role;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.ShiftOffer;
import com.shiftswap.entity.User;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.repository.ShiftOfferRepository;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.DayOfWeek;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OfferServiceTest {

    // najbliższy przyszły poniedziałek, żeby zmiany nie były jeszcze rozpoczęte
    private static final LocalDateTime MONDAY =
            LocalDate.now().with(TemporalAdjusters.next(DayOfWeek.MONDAY)).atTime(8, 0);

    @Mock
    private ShiftOfferRepository shiftOfferRepository;

    @Mock
    private ShiftRepository shiftRepository;

    @Mock
    private UserRepository userRepository;

    private OfferService offerService;

    private final User anna = new User("anna@test.dev", "hash", "Anna", Role.EMPLOYEE);
    private final User jan = new User("jan@test.dev", "hash", "Jan", Role.EMPLOYEE);
    private final User piotr = new User("piotr@test.dev", "hash", "Piotr", Role.EMPLOYEE);

    @BeforeEach
    void setUp() {
        offerService = new OfferService(shiftOfferRepository, shiftRepository, userRepository, 40);
    }

    @Test
    void takeOfferWithinWeeklyLimitSucceeds() {
        // Jan ma już 4 zmiany po 8 h = 32 h, przejmuje 8 h -> równo 40 h
        ShiftOffer offer = openOffer(shift(anna, MONDAY.plusDays(4), 8));
        when(shiftOfferRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(userRepository.findByEmail("jan@test.dev")).thenReturn(Optional.of(jan));
        when(shiftRepository.findByEmployeeEmailAndStartsAtBetween(eq("jan@test.dev"), any(), any()))
                .thenReturn(List.of(
                        shift(jan, MONDAY, 8),
                        shift(jan, MONDAY.plusDays(1), 8),
                        shift(jan, MONDAY.plusDays(2), 8),
                        shift(jan, MONDAY.plusDays(3), 8)));

        OfferResponse result = offerService.takeOffer(1L, "jan@test.dev");

        assertEquals(OfferStatus.TAKEN, result.status());
        assertEquals(jan, offer.getTakenBy());
        assertEquals(jan, offer.getShift().getEmployee());
    }

    @Test
    void takeOfferOverWeeklyLimitThrows() {
        // Jan ma już 5 zmian po 8 h = 40 h, kolejne 8 h przekroczy limit
        ShiftOffer offer = openOffer(shift(anna, MONDAY.plusDays(5), 8));
        when(shiftOfferRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(userRepository.findByEmail("jan@test.dev")).thenReturn(Optional.of(jan));
        when(shiftRepository.findByEmployeeEmailAndStartsAtBetween(eq("jan@test.dev"), any(), any()))
                .thenReturn(List.of(
                        shift(jan, MONDAY, 8),
                        shift(jan, MONDAY.plusDays(1), 8),
                        shift(jan, MONDAY.plusDays(2), 8),
                        shift(jan, MONDAY.plusDays(3), 8),
                        shift(jan, MONDAY.plusDays(4), 8)));

        assertThrows(BusinessException.class, () -> offerService.takeOffer(1L, "jan@test.dev"));
        assertEquals(OfferStatus.OPEN, offer.getStatus());
        assertEquals(anna, offer.getShift().getEmployee());
    }

    @Test
    void cannotTakeOwnOffer() {
        ShiftOffer offer = openOffer(shift(anna, MONDAY, 8));
        when(shiftOfferRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(userRepository.findByEmail("anna@test.dev")).thenReturn(Optional.of(anna));

        assertThrows(BusinessException.class, () -> offerService.takeOffer(1L, "anna@test.dev"));
    }

    @Test
    void cannotTakeOfferThatIsAlreadyTaken() {
        ShiftOffer offer = openOffer(shift(anna, MONDAY, 8));
        offer.takeBy(piotr, LocalDateTime.now());
        when(shiftOfferRepository.findById(1L)).thenReturn(Optional.of(offer));
        when(userRepository.findByEmail("jan@test.dev")).thenReturn(Optional.of(jan));

        assertThrows(BusinessException.class, () -> offerService.takeOffer(1L, "jan@test.dev"));
    }

    private Shift shift(User employee, LocalDateTime startsAt, int hours) {
        Shift shift = new Shift();
        shift.setEmployee(employee);
        shift.setStartsAt(startsAt);
        shift.setEndsAt(startsAt.plusHours(hours));
        return shift;
    }

    private ShiftOffer openOffer(Shift shift) {
        return ShiftOffer.open(shift, LocalDateTime.now());
    }
}
