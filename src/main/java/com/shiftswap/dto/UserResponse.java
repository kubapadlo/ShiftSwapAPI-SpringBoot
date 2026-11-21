package com.shiftswap.dto;

import com.shiftswap.entity.Role;

public record UserResponse(Long id, String email, String name, Role role) {
}
