package com.shiftswap.service;

import com.shiftswap.dto.CoverCandidate;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import com.shiftswap.exception.BusinessException;
import com.shiftswap.exception.NotFoundException;
import com.shiftswap.repository.AvailabilityRepository;
import com.shiftswap.repository.ShiftRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

// kandydat na podmianke = zadeklarował dostępność na cały czas zmiany i nie pracuje wtedy
@Service
public class CoverCandidateService {

    private final ShiftRepository shiftRepository;
    private final AvailabilityRepository availabilityRepository;

    public CoverCandidateService(ShiftRepository shiftRepository, AvailabilityRepository availabilityRepository) {
        this.shiftRepository = shiftRepository;
        this.availabilityRepository = availabilityRepository;
    }

    @Transactional(readOnly = true)
    public List<CoverCandidate> findCoverCandidates(Long shiftId, String email) {
        Shift shift = shiftRepository.findById(shiftId)
                .orElseThrow(() -> new NotFoundException("Shift not found"));
        if (!shift.getEmployee().getEmail().equals(email)) {
            throw new BusinessException("You can only look for cover for your own shift");
        }

        Set<Long> busy = shiftRepository.findEmployeeIdsWorkingBetween(shift.getStartsAt(), shift.getEndsAt());
        List<CoverCandidate> result = new ArrayList<>();
        for (User user : usersAvailableFor(shift)) {
            if (!busy.contains(user.getId())) {
                result.add(new CoverCandidate(user.getId(), user.getName()));
            }
        }
        return result;
    }

    private List<User> usersAvailableFor(Shift shift) {
        if (!shift.getStartsAt().toLocalDate().equals(shift.getEndsAt().toLocalDate())) {
            return List.of();
        }
        return availabilityRepository.findUsersAvailable(shift.getStartsAt().getDayOfWeek().getValue(),
                shift.getStartsAt().toLocalTime(), shift.getEndsAt().toLocalTime());
    }
}
