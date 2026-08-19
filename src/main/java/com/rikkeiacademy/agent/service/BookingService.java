package com.rikkeiacademy.agent.service;

import com.rikkeiacademy.agent.dto.RoomCheckRequest;
import com.rikkeiacademy.agent.dto.RoomCheckResponse;
import org.springframework.ai.tool.annotation.Tool;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;

@Service
public class BookingService {

    private static final DateTimeFormatter DATE_FORMATTER =
            DateTimeFormatter.ISO_LOCAL_DATE;

    @Tool(description = """
            Kiểm tra tình trạng phòng khách sạn.
            Input gồm:
            - checkInDate: ngày nhận phòng, định dạng yyyy-MM-dd.
            - checkOutDate: ngày trả phòng, định dạng yyyy-MM-dd.
            - roomType: loại phòng, chỉ nhận Deluxe, Standard hoặc Suite.
            
            Không truyền các giá trị thời gian tương đối như "ngày mai",
            "thứ Hai tuần sau". Các ngày phải được chuyển thành yyyy-MM-dd
            trước khi gọi Tool.
            """)
    public RoomCheckResponse getRoomAvailability(
            RoomCheckRequest request) {

        // 1. Kiểm tra request
        if (request == null) {
            return new RoomCheckResponse(
                    false,
                    false,
                    0.0,
                    "Dữ liệu kiểm tra phòng không được để trống."
            );
        }

        // 2. Kiểm tra check-in
        if (request.checkInDate() == null
                || request.checkInDate().isBlank()) {

            return new RoomCheckResponse(
                    false,
                    false,
                    0.0,
                    "Thiếu ngày nhận phòng. "
                            + "Vui lòng cung cấp ngày theo định dạng yyyy-MM-dd."
            );
        }

        // 3. Kiểm tra check-out
        if (request.checkOutDate() == null
                || request.checkOutDate().isBlank()) {

            return new RoomCheckResponse(
                    false,
                    false,
                    0.0,
                    "Thiếu ngày trả phòng. "
                            + "Vui lòng cung cấp ngày theo định dạng yyyy-MM-dd."
            );
        }

        // 4. Kiểm tra room type
        if (request.roomType() == null
                || request.roomType().isBlank()) {

            return new RoomCheckResponse(
                    false,
                    false,
                    0.0,
                    "Thiếu loại phòng. "
                            + "Vui lòng chọn Deluxe, Standard hoặc Suite."
            );
        }

        String checkIn = request.checkInDate().trim();
        String checkOut = request.checkOutDate().trim();
        String roomType = request.roomType().trim();

        // 5. Parse ngày
        LocalDate startDate;
        LocalDate endDate;

        try {
            startDate = LocalDate.parse(
                    checkIn,
                    DATE_FORMATTER
            );

            endDate = LocalDate.parse(
                    checkOut,
                    DATE_FORMATTER
            );

        } catch (DateTimeParseException e) {

            return new RoomCheckResponse(
                    false,
                    false,
                    0.0,
                    "Định dạng ngày không hợp lệ. "
                            + "Ngày phải có định dạng yyyy-MM-dd, "
                            + "ví dụ: 2026-08-20."
            );
        }

        // 6. Kiểm tra logic ngày
        if (!startDate.isBefore(endDate)) {

            return new RoomCheckResponse(
                    false,
                    false,
                    0.0,
                    "Ngày nhận phòng phải trước ngày trả phòng."
            );
        }

        // 7. Xác định giá phòng
        double pricePerNight;

        switch (roomType.toLowerCase()) {

            case "deluxe" -> pricePerNight = 150.0;

            case "standard" -> pricePerNight = 100.0;

            case "suite" -> pricePerNight = 250.0;

            default -> {
                return new RoomCheckResponse(
                        false,
                        false,
                        0.0,
                        "Loại phòng không hợp lệ. "
                                + "Chỉ hỗ trợ Deluxe, Standard hoặc Suite."
                );
            }
        }

        // 8. Giả lập kiểm tra database
        boolean isAvailable = true;

        if (!isAvailable) {
            return new RoomCheckResponse(
                    true,
                    false,
                    pricePerNight,
                    "Phòng " + roomType
                            + " hiện không còn trống từ "
                            + startDate
                            + " đến "
                            + endDate
                            + "."
            );
        }

        // 9. Thành công
        return new RoomCheckResponse(
                true,
                true,
                pricePerNight,
                "Phòng " + roomType
                        + " còn trống từ "
                        + startDate
                        + " đến "
                        + endDate
                        + ". Giá "
                        + pricePerNight
                        + " USD/đêm."
        );
    }
}