package com.shiftswap.service;

import com.shiftswap.dto.AvailabilitySlot;
import com.shiftswap.entity.Availability;
import com.shiftswap.entity.User;
import com.shiftswap.exception.NotFoundException;
import com.shiftswap.repository.AvailabilityRepository;
import com.shiftswap.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.ArrayList;
import java.util.List;

@Service
public class AvailabilityService {

    private final AvailabilityParser availabilityParser;
    private final AvailabilityRepository availabilityRepository;
    private final UserRepository userRepository;
    private final TransactionTemplate transactionTemplate;

    public AvailabilityService(AvailabilityParser availabilityParser, AvailabilityRepository availabilityRepository,
                               UserRepository userRepository, TransactionTemplate transactionTemplate) {
        this.availabilityParser = availabilityParser;
        this.availabilityRepository = availabilityRepository;
        this.userRepository = userRepository;
        this.transactionTemplate = transactionTemplate;
    }

    public List<AvailabilitySlot> saveAvailability(String email, String text) {
        List<AvailabilitySlot> slots = availabilityParser.parse(text);
        return transactionTemplate.execute(status -> replaceAvailability(email, slots));
    }

    @Transactional(readOnly = true)
    public List<AvailabilitySlot> getMyAvailability(String email) {
        List<AvailabilitySlot> result = new ArrayList<>();
        for (Availability availability : availabilityRepository.findByUserEmailOrderByDayOfWeekAscFromTimeAsc(email)) {
            result.add(toResponse(availability));
        }
        return result;
    }

    private List<AvailabilitySlot> replaceAvailability(String email, List<AvailabilitySlot> slots) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new NotFoundException("User not found"));
        availabilityRepository.deleteByUserId(user.getId());
        for (AvailabilitySlot slot : slots) {
            availabilityRepository.save(new Availability(user, slot.dayOfWeek(), slot.from(), slot.to()));
        }
        return slots;
    }

    private AvailabilitySlot toResponse(Availability availability) {
        return new AvailabilitySlot(availability.getDayOfWeek(), availability.getFromTime(), availability.getToTime());
    }
}
