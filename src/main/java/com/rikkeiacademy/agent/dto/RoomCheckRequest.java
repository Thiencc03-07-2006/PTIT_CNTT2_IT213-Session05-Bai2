package com.rikkeiacademy.agent.dto;

public record RoomCheckRequest(
        String checkInDate,
        String checkOutDate,
        String roomType
) {
}