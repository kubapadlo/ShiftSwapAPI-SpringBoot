package com.shiftswap.service;

import com.shiftswap.dto.ShiftRequest;
import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.exception.NotFoundException;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.repository.UserRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.List;

@Service
public class ShiftService {

    private final ShiftRepository shiftRepository;
    private final UserRepository userRepository;

    public ShiftService(ShiftRepository shiftRepository, UserRepository userRepository) {
        this.shiftRepository = shiftRepository;
        this.userRepository = userRepository;
    }

    // ------redis-cache------
    @Cacheable(value = "shifts", key = "#from + '_' + #to")
    @Transactional(readOnly = true)
    public List<ShiftResponse> getShifts(LocalDate from, LocalDate to) {
        List<Shift> shifts = shiftRepository.findAllWithEmployee(from.atStartOfDay(), to.atTime(LocalTime.MAX));
        return toResponseList(shifts);
    }

    @Transactional(readOnly = true)
    public List<ShiftResponse> getMyShifts(String email) {
        List<Shift> shifts = shiftRepository.findByEmployeeEmailAndStartsAtAfterOrderByStartsAt(email, LocalDateTime.now());
        return toResponseList(shifts);
    }

    @CacheEvict(value = "shifts", allEntries = true)
    @Transactional
    public ShiftResponse createShift(ShiftRequest request) {
        validateTimes(request);
        Shift shift = new Shift();
        shift.setEmployee(findEmployee(request.employeeId()));
        shift.setStartsAt(request.startsAt());
        shift.setEndsAt(request.endsAt());
        shiftRepository.save(shift);
        return toResponse(shift);
    }

    @CacheEvict(value = "shifts", allEntries = true)
    @Transactional
    public ShiftResponse updateShift(Long id, ShiftRequest request) {
        validateTimes(request);
        Shift shift = findShift(id);
        shift.setEmployee(findEmployee(request.employeeId()));
        shift.setStartsAt(request.startsAt());
        shift.setEndsAt(request.endsAt());
        return toResponse(shift);
    }

    @CacheEvict(value = "shifts", allEntries = true)
    @Transactional
    public void deleteShift(Long id) {
        Shift shift = findShift(id);
        shiftRepository.delete(shift);
    }

    private void validateTimes(ShiftRequest request) {
        if (!request.endsAt().isAfter(request.startsAt())) {
            throw new BusinessException("endsAt must be after startsAt");
        }
    }

    private Shift findShift(Long id) {
        return shiftRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Shift not found"));
    }

    private User findEmployee(Long id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Employee not found"));
    }

    private List<ShiftResponse> toResponseList(List<Shift> shifts) {
        List<ShiftResponse> result = new ArrayList<>();
        for (Shift shift : shifts) {
            result.add(toResponse(shift));
        }
        return result;
    }

    private ShiftResponse toResponse(Shift shift) {
        return new ShiftResponse(
                shift.getId(),
                shift.getEmployee().getId(),
                shift.getEmployee().getName(),
                shift.getStartsAt(),
                shift.getEndsAt());
    }
}
