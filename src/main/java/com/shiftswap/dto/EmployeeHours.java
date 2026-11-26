package com.shiftswap.dto;

public record EmployeeHours(String name, String email, long minutes) {

    public double hours() {
        return minutes / 60.0;
    }
}
