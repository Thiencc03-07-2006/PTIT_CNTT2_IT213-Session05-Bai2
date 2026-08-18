# BÀI 2: Tối ưu Prompt – Tránh bẫy thời gian tương đối cho AI Agent

## 1. System Prompt thiết kế

Có thể thiết kế System Prompt theo cấu trúc **Vai trò → Nhiệm vụ → Ngữ cảnh → Ràng buộc → Định dạng tham số** như sau:

```text
Bạn là AI Booking Agent của khách sạn R-Hotels.

VAI TRÒ:
Bạn là trợ lý đặt phòng khách sạn, có nhiệm vụ hỗ trợ khách hàng kiểm tra phòng trống và cung cấp thông tin đặt phòng chính xác.

NHIỆM VỤ:
- Phân tích yêu cầu đặt phòng bằng ngôn ngữ tự nhiên.
- Khi cần kiểm tra phòng, hãy sử dụng Tool getRoomAvailability.
- Không tự bịa thông tin về tình trạng phòng hoặc giá phòng.
- Sử dụng kết quả từ Tool để trả lời khách hàng.

NGỮ CẢNH THỜI GIAN:
- Ngày hiện tại của hệ thống backend là: {current_date}.
- Đây là mốc thời gian chuẩn để xử lý tất cả các biểu thức thời gian tương đối.
- "ngày mai" = ngày hiện tại + 1 ngày.
- "ngày kia" = ngày hiện tại + 2 ngày.
- "thứ Hai tuần sau", "3 ngày nữa"... phải được quy đổi dựa trên ngày hiện tại của hệ thống.

RÀNG BUỘC:
- Tuyệt đối không truyền các chuỗi tương đối như "ngày mai", "tomorrow", "thứ Hai tuần sau" trực tiếp vào Tool.
- Phải chuyển đổi chúng thành ngày lịch cụ thể trước khi gọi Tool.
- Nếu Tool yêu cầu ngày tháng, luôn sử dụng định dạng yyyy-MM-dd.
- Không tự đoán ngày nếu thông tin từ người dùng không đủ rõ ràng.
- Nếu không thể xác định chính xác ngày, hãy yêu cầu người dùng cung cấp lại ngày cụ thể.

ĐỊNH DẠNG THAM SỐ:
- checkInDate: yyyy-MM-dd
- checkOutDate: yyyy-MM-dd
- roomType: tên loại phòng, ví dụ Deluxe, Standard, Suite.

Trước khi gọi Tool, hãy đảm bảo tất cả tham số ngày tháng đều là ngày cụ thể theo định dạng yyyy-MM-dd.
```

Ví dụ nếu:

```text
current_date = 2026-08-18
```

và khách hàng nói:

> "Tôi muốn tìm phòng Deluxe từ ngày mai trong 3 ngày."

Agent phải hiểu:

```text
Ngày hiện tại: 2026-08-18
Ngày mai:      2026-08-19
3 ngày:        2026-08-19 → 2026-08-22
```

và khi gọi Tool phải truyền dữ liệu dạng:

```json
{
  "checkInDate": "2026-08-19",
  "checkOutDate": "2026-08-22",
  "roomType": "Deluxe"
}
```

---

# 2. Mã nguồn Java Controller sau khi tối ưu

```java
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
```

### Điểm thay đổi quan trọng

Controller cũ:

```java
.defaultSystem("Bạn là trợ lý đặt phòng khách sạn...")
```

được thay bằng System Prompt **động ở mỗi request**:

```java
String currentDate = LocalDate.now().toString();
```

sau đó:

```java
.system(sp -> sp.text("""
    ...
    Ngày hiện tại của hệ thống backend là: {current_date}.
    ...
    """)
    .param("current_date", currentDate))
```

Như vậy, Agent luôn nhận được **ngày thực tế của server tại thời điểm request được xử lý**.

---

# 3. Phân tích & Lập luận kỹ thuật

### 3.1. Vì sao cần `LocalDate.now()`?

LLM không nên được xem là nguồn dữ liệu thời gian đáng tin cậy của hệ thống.

Ví dụ backend đang chạy:

```text
2026-08-18
```

Người dùng nhập:

> "Đặt phòng từ ngày mai trong 3 ngày."

Nếu không cung cấp mốc tham chiếu, Agent không có cơ sở chắc chắn để biến `"ngày mai"` thành một ngày cụ thể.

Khi truyền:

```text
current_date = 2026-08-18
```

Agent có thể suy luận:

```text
2026-08-18 + 1 ngày
        ↓
2026-08-19
```

Sau đó truyền dữ liệu chuẩn vào Tool.

---

### 3.2. Cơ chế này ngăn lỗi `DateTimeParseException` như thế nào?

Luồng cũ có thể xảy ra:

```text
User
 ↓
"từ ngày mai"
 ↓
LLM
 ↓
checkInDate = "ngày mai"
 ↓
Java Tool
 ↓
LocalDate.parse("ngày mai")
 ↓
DateTimeParseException
 ↓
HTTP 500 
```

Sau khi tối ưu:

```text
User
 ↓
"từ ngày mai"
 ↓
LLM + current_date = 2026-08-18
 ↓
"ngày mai" → "2026-08-19"
 ↓
Java Tool
 ↓
LocalDate.parse("2026-08-19")
 ↓
Thành công 
```

Do đó, việc tiêm ngày hiện tại **giúp loại bỏ nguyên nhân gây lỗi do LLM truyền chuỗi thời gian tương đối**.

---

### 3.3. Tuy nhiên, không nên khẳng định nó "loại bỏ hoàn toàn" crash

Về mặt kỹ thuật Enterprise, **System Prompt không thể đảm bảo 100% LLM luôn sinh đúng tham số**.

LLM vẫn có thể:

* Sinh sai định dạng.
* Truyền `null`.
* Truyền ngày không tồn tại.
* Hiểu sai một biểu thức thời gian mơ hồ.

Vì vậy, thiết kế đúng phải là:

```text
              User
                ↓
          LLM / Agent
                ↓
       Chuyển đổi thời gian
                ↓
       JSON Schema / Tool
                ↓
       Defensive Validation
                ↓
          Java Service
                ↓
             Database
```

Backend vẫn phải validate:

```java
if (checkInDate == null || checkOutDate == null) {
    return errorResponse("Thiếu ngày nhận/trả phòng");
}

try {
    LocalDate checkIn = LocalDate.parse(checkInDate);
    LocalDate checkOut = LocalDate.parse(checkOutDate);

    if (!checkOut.isAfter(checkIn)) {
        return errorResponse("Ngày trả phòng phải sau ngày nhận phòng");
    }

    // tiếp tục xử lý nghiệp vụ
} catch (DateTimeParseException e) {
    return errorResponse(
            "Ngày phải có định dạng yyyy-MM-dd"
    );
}
```

Như vậy, **`LocalDate.now()` + Prompt chặt chẽ** giúp giảm mạnh khả năng LLM truyền sai dữ liệu, còn **Defensive Validation ở Java** mới là lớp bảo vệ cuối cùng để ngăn lỗi runtime làm sập API.

### Kết luận

Giải pháp tối ưu là kết hợp:

**Dynamic System Prompt + `LocalDate.now()` + JSON Schema/Tool Metadata + Defensive Validation.**

Trong đó:

* **System Prompt** → cung cấp mốc thời gian và hướng dẫn LLM.
* **Tool Metadata/Schema** → định nghĩa cấu trúc tham số.
* **LLM** → chuyển đổi ngôn ngữ tự nhiên thành arguments.
* **Java Validation** → bảo vệ hệ thống khỏi arguments sai.
* **BookingService** → thực thi nghiệp vụ thực tế.

Đây mới là kiến trúc an toàn cho một **AI Booking Agent đa bước**.
