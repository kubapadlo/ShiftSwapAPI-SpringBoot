package com.shiftswap.service;

import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.entity.Role;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import com.shiftswap.repository.ShiftRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.cache.CacheManager;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringBootTest
@ActiveProfiles("test")
class ShiftCacheTest {

    @MockitoBean
    private ShiftRepository shiftRepository;

    @Autowired
    private ShiftService shiftService;

    @Autowired
    private CacheManager cacheManager;

    @BeforeEach
    void clearCache() {
        cacheManager.getCache("shifts").clear();
    }

    @Test
    void secondCallWithSameDatesComesFromCache() {
        Shift shift = new Shift();
        shift.setEmployee(new User("anna@test.dev", "hash", "Anna", Role.EMPLOYEE));
        shift.setStartsAt(LocalDateTime.of(2026, 11, 23, 8, 0));
        shift.setEndsAt(LocalDateTime.of(2026, 11, 23, 16, 0));
        when(shiftRepository.findAllWithEmployee(any(), any())).thenReturn(List.of(shift));

        LocalDate from = LocalDate.of(2026, 11, 23);
        LocalDate to = LocalDate.of(2026, 11, 29);
        List<ShiftResponse> first = shiftService.getShifts(from, to);
        List<ShiftResponse> second = shiftService.getShifts(from, to);

        verify(shiftRepository, times(1)).findAllWithEmployee(any(), any());
        assertEquals(first, second);
    }
}
