package com.shiftswap.service;

import com.shiftswap.dto.ShiftRequest;
import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.entity.Role;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.exception.NotFoundException;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ShiftServiceTest {

    private static final LocalDateTime START = LocalDateTime.of(2026, 11, 23, 8, 0);
    private static final LocalDateTime END = LocalDateTime.of(2026, 11, 23, 16, 0);

    @Mock
    private ShiftRepository shiftRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ShiftService shiftService;

    @Test
    void getShiftsReturnsShiftsWithEmployeeName() {
        when(shiftRepository.findAllWithEmployee(any(), any())).thenReturn(List.of(shift(user("Anna"))));

        List<ShiftResponse> result = shiftService.getShifts(LocalDate.of(2026, 11, 23), LocalDate.of(2026, 11, 29));

        assertEquals(1, result.size());
        assertEquals("Anna", result.get(0).employeeName());
    }

    @Test
    void createShiftSavesShift() {
        when(userRepository.findById(1L)).thenReturn(Optional.of(user("Anna")));

        ShiftResponse result = shiftService.createShift(new ShiftRequest(1L, START, END));

        verify(shiftRepository).save(any(Shift.class));
        assertEquals("Anna", result.employeeName());
        assertEquals(START, result.startsAt());
    }

    @Test
    void createShiftWithEndBeforeStartThrows() {
        ShiftRequest request = new ShiftRequest(1L, END, START);

        assertThrows(BusinessException.class, () -> shiftService.createShift(request));
        verify(shiftRepository, never()).save(any());
    }

    @Test
    void updateShiftChangesEmployeeAndTimes() {
        Shift shift = shift(user("Anna"));
        when(shiftRepository.findById(5L)).thenReturn(Optional.of(shift));
        when(userRepository.findById(2L)).thenReturn(Optional.of(user("Jan")));

        ShiftResponse result = shiftService.updateShift(5L, new ShiftRequest(2L, START.plusHours(1), END.plusHours(1)));

        assertEquals("Jan", result.employeeName());
        assertEquals(START.plusHours(1), shift.getStartsAt());
    }

    @Test
    void updateMissingShiftThrowsNotFound() {
        when(shiftRepository.findById(99L)).thenReturn(Optional.empty());

        assertThrows(NotFoundException.class, () -> shiftService.updateShift(99L, new ShiftRequest(1L, START, END)));
    }

    @Test
    void deleteShiftRemovesIt() {
        Shift shift = shift(user("Anna"));
        when(shiftRepository.findById(5L)).thenReturn(Optional.of(shift));

        shiftService.deleteShift(5L);

        verify(shiftRepository).delete(shift);
    }

    private User user(String name) {
        return new User(name.toLowerCase() + "@test.dev", "hash", name, Role.EMPLOYEE);
    }

    private Shift shift(User employee) {
        Shift shift = new Shift();
        shift.setEmployee(employee);
        shift.setStartsAt(START);
        shift.setEndsAt(END);
        return shift;
    }
}
