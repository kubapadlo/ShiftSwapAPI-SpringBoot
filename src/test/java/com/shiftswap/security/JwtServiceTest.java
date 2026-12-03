package com.shiftswap.security;

import com.shiftswap.config.TestAppProperties;
import com.shiftswap.entity.Role;
import io.jsonwebtoken.Claims;
import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

// ------unit-test------
class JwtServiceTest {

    private final JwtService jwtService = new JwtService(TestAppProperties.valid());

    @Test
    void generatedTokenCanBeRead() {
        String token = jwtService.generateAccessToken("anna@shiftswap.dev", Role.EMPLOYEE);

        Claims claims = jwtService.parseToken(token);

        assertEquals("anna@shiftswap.dev", claims.getSubject());
        assertEquals("EMPLOYEE", claims.get("role", String.class));
    }

    @Test
    void modifiedTokenIsRejected() {
        String employeeToken = jwtService.generateAccessToken("anna@shiftswap.dev", Role.EMPLOYEE);
        String managerToken = jwtService.generateAccessToken("anna@shiftswap.dev", Role.MANAGER);
        String[] employeeParts = employeeToken.split("\\.");
        String[] managerParts = managerToken.split("\\.");

        String modifiedToken = employeeParts[0] + "." + managerParts[1] + "." + employeeParts[2];

        assertThrows(JwtException.class, () -> jwtService.parseToken(modifiedToken));
    }
}
