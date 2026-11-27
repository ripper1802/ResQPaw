package com.resqpaw.operations;

public record ShelterCapacitySummary(
        Long id,
        String name,
        long occupancy,
        long capacity,
        long availableSlots) {
}
