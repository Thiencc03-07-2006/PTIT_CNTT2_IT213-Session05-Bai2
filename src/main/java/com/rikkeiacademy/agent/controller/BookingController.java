package com.rikkeiacademy.agent.controller;

import com.rikkeiacademy.agent.service.BookingService;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;

@RestController
@RequestMapping("/api/booking")
public class BookingController {

    private final ChatClient chatClient;

    public BookingController(
            ChatClient.Builder builder,
            BookingService bookingService
    ) {
        this.chatClient = builder
                .defaultTools(bookingService)
                .build();
    }

    @GetMapping("/check")
    public String checkRoom(@RequestParam String message) {

        // Lấy ngày hiện tại từ server
        String currentDate = LocalDate.now().toString();

        return this.chatClient.prompt()
                .system(sp -> sp.text("""
                        Bạn là AI Booking Agent của khách sạn R-Hotels.

                        VAI TRÒ:
                        Bạn là trợ lý đặt phòng khách sạn thông minh.

                        NHIỆM VỤ:
                        - Phân tích yêu cầu đặt phòng của khách hàng.
                        - Sử dụng Tool getRoomAvailability khi cần kiểm tra phòng.
                        - Không tự bịa thông tin về phòng hoặc giá phòng.

                        NGỮ CẢNH THỜI GIAN:
                        - Ngày hiện tại của hệ thống backend là: {current_date}.
                        - Hãy sử dụng ngày này làm mốc tham chiếu để xử lý
                          các biểu thức thời gian tương đối như:
                          "ngày mai", "ngày kia", "3 ngày nữa",
                          "thứ Hai tuần sau".

                        RÀNG BUỘC:
                        - Không được truyền trực tiếp các chuỗi thời gian tương đối
                          vào Tool.
                        - Phải chuyển đổi thành ngày cụ thể trước khi gọi Tool.
                        - Tất cả ngày tháng phải sử dụng định dạng yyyy-MM-dd.
                        - Nếu không thể xác định chính xác ngày, hãy yêu cầu
                          khách hàng cung cấp ngày cụ thể.
                        - Không tự bịa dữ liệu phòng.

                        ĐỊNH DẠNG THAM SỐ:
                        - checkInDate: yyyy-MM-dd
                        - checkOutDate: yyyy-MM-dd
                        - roomType: Deluxe, Standard hoặc Suite.

                        Hãy kiểm tra kỹ định dạng ngày trước khi gọi Tool.
                        """)
                        .param("current_date", currentDate))
                .user(message)
                .call()
                .content();
    }
}