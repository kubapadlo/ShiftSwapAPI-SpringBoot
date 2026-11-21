package com.shiftswap.service;

import com.shiftswap.dto.ShiftResponse;
import com.shiftswap.entity.Shift;
import com.shiftswap.entity.User;
import com.shiftswap.repository.ShiftRepository;
import com.shiftswap.repository.UserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.cache.CacheManager;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.data.redis.cache.RedisCacheManager;
import org.springframework.data.redis.cache.RedisCacheWriter;
import org.springframework.data.redis.connection.RedisConnectionFactory;
import org.springframework.data.redis.connection.lettuce.LettuceConnectionFactory;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.context.junit.jupiter.SpringJUnitConfig;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@SpringJUnitConfig(ShiftCacheTest.Config.class)
class ShiftCacheTest {

    @Configuration
    @EnableCaching
    @Import(ShiftService.class)
    static class Config {

        @Bean
        RedisConnectionFactory redisConnectionFactory() {
            return new LettuceConnectionFactory("localhost", 6379);
        }

        @Bean
        CacheManager cacheManager(RedisConnectionFactory connectionFactory) {
            RedisCacheWriter writer = RedisCacheWriter.create(connectionFactory, config -> config.immediateWrites());
            return RedisCacheManager.builder(writer).build();
        }
    }

    @MockitoBean
    private ShiftRepository shiftRepository;

    @MockitoBean
    private UserRepository userRepository;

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
        User anna = new User();
        anna.setName("Anna");
        Shift shift = new Shift();
        shift.setEmployee(anna);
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
