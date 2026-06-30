# Hackathon AI Application in Action — Đề 003

> Họ tên:Đặng Tô Ngọc Dũng  
> Lớp:HN-KS24-CNTT3


---

## PHẦN 1 — TÁI CẤU TRÚC HỆ THỐNG

### Mục tiêu kỹ thuật

Áp dụng **Strategy Pattern** kết hợp **Dependency Injection** để tách biệt 4 thành phần:

| Thành phần | Interface | Vấn đề gốc |
|---|---|---|
| Tính giá ghế | `SeatPricingStrategy` | if/else hardcode loại ghế |
| Mã khuyến mãi | `DiscountStrategy` | if/else hardcode discount code |
| Tích điểm | `LoyaltyPointsCalculator` | Logic tính điểm nằm trong hàm đặt vé |
| Thông báo | `NotificationService` | `System.out.println` hardcode |

**Kết quả:** `TicketingService.bookTicket()` không còn chứa bất kỳ `if/else` nào liên quan đến loại ghế hay mã giảm giá. Thêm loại ghế mới / chương trình Tết mới → chỉ cần thêm 1 class mới.

---

### Lịch sử Prompt (Prompt Chain)

**Prompt 1 — Phân tích vấn đề:**
```
Đây là đoạn code Java TicketingService:
[dán code gốc]

Hãy phân tích và liệt kê tất cả các vi phạm nguyên tắc SOLID trong đoạn code này.
Chưa cần viết code mới, chỉ phân tích.
```

**Prompt 2 — Đề xuất kiến trúc:**
```
Dựa trên phân tích SOLID violations ở trên, hãy đề xuất kiến trúc refactor
sử dụng Strategy Pattern để tách:
1. Logic tính giá theo loại ghế → SeatPricingStrategy
2. Logic mã giảm giá → DiscountStrategy
3. Tích điểm → LoyaltyPointsCalculator
4. Thông báo → NotificationService

Chỉ mô tả kiến trúc và trách nhiệm từng interface, chưa cần code.
```

**Prompt 3 — Sinh code SeatPricingStrategy:**
```
Hãy viết code Java đầy đủ cho interface SeatPricingStrategy và 3 class implement:
StandardSeatPricing, VipSeatPricing, SweetboxSeatPricing.
Thêm 1 class PremiumSeatPricing làm ví dụ mở rộng.
Đảm bảo thêm loại ghế mới không cần sửa TicketingService.
```

**Prompt 4 — Sinh code DiscountStrategy:**
```
Viết interface DiscountStrategy và các class: StudentDiscount (giảm 10%),
FestivalDiscount (giảm 40.000 VNĐ). Thêm Tet2025Discount làm ví dụ.
Xử lý trường hợp total không âm sau khi giảm.
```

**Prompt 5 — Sinh code TicketingService mới:**
```
Viết lại TicketingService sử dụng constructor injection cho 4 interface đã tạo.
Yêu cầu: hàm bookTicket() KHÔNG được chứa if/else liên quan đến loại ghế
hay mã giảm giá. Dùng Stream API để tìm strategy phù hợp.
```

**Prompt 6 — Sửa lỗi AI (lần đầu):**
```
Trong code TicketingService vừa sinh, khi không tìm thấy SeatPricingStrategy
phù hợp, code bị NullPointerException vì dùng findFirst().get() không an toàn.
Hãy sửa lại dùng orElseThrow() với IllegalArgumentException và message rõ ràng.
```

---

### Phân tích lỗi AI (lần sinh code đầu tiên)

**Lỗi phát hiện:** AI dùng `.findFirst().get()` khi tìm strategy trong List, dẫn đến `NoSuchElementException` runtime nếu không có strategy nào phù hợp — lỗi này rất khó debug vì không có message rõ ràng.

**Cách khắc phục:** Thay bằng `.orElseThrow()` với message cụ thể:
```java
// ❌ AI sinh ra lần đầu - không an toàn
return pricingStrategies.stream()
    .filter(s -> s.supports(seat.getType()))
    .findFirst()
    .get(); // NullPointerException nếu không tìm thấy

// ✅ Sau khi sửa - fail fast với message rõ ràng
return pricingStrategies.stream()
    .filter(s -> s.supports(seat.getType()))
    .findFirst()
    .orElseThrow(() -> new IllegalArgumentException(
        "Không tìm thấy strategy cho loại ghế: " + seat.getType()));
```

---

## PHẦN 2 — DEBUGGING BẢO MẬT JWT

### Mục tiêu kỹ thuật

Xử lý lỗi JWT tập trung qua **`AuthenticationEntryPoint`** của Spring Security thay vì try-catch rải rác trong Filter.

### Root Cause Analysis

**Nguyên nhân gốc rễ:** `JwtAuthenticationFilter.doFilterInternal()` gọi `Jwts.parser().parseClaimsJws(token)` mà không có `try-catch`. Khi token sai chữ ký, `io.jsonwebtoken.security.SignatureException` được ném ra, không ai bắt → Spring MVC bắt bằng `DefaultHandlerExceptionResolver` nhưng không xử lý được exception này → trả về **HTTP 500**.

**Luồng lỗi:**
```
Client gửi token sai
  → JwtAuthenticationFilter.doFilterInternal() ném SignatureException
  → Không có catch → bubble up qua FilterChain
  → Spring DispatcherServlet không biết xử lý
  → HTTP 500 Internal Server Error
```

**Luồng đúng (sau fix):**
```
Client gửi token sai
  → JwtAuthenticationFilter bắt JwtException
  → Gọi response.sendError(401)
  → Spring Security kích hoạt AuthenticationEntryPoint
  → JwtAuthenticationEntryPoint trả về JSON chuẩn {"error":"UNAUTHORIZED","message":"..."}
  → HTTP 401 Unauthorized
```

---

### Tại sao KHÔNG chỉ dùng try-catch đơn thuần trong Filter?

**Lý do 1 — Không nhất quán:**
Nếu try-catch chỉ ở `JwtAuthenticationFilter`, các lỗi 401 khác (thiếu token, session hết hạn, quyền không đủ) sẽ được xử lý bởi các nơi khác nhau → client nhận được nhiều format JSON khác nhau, khó xử lý.

**Lý do 2 — Vi phạm Single Responsibility:**
Filter chỉ nên chịu trách nhiệm parse và validate token, không nên biết cách format response lỗi. Việc ghi thẳng JSON vào `HttpServletResponse` trong Filter là mixing concerns.

**Lý do 3 — Bypass lifecycle Spring Security:**
Ghi response trực tiếp trong Filter có thể bypass các cơ chế Spring Security như `SecurityContextPersistenceFilter`, `ExceptionTranslationFilter` — dẫn đến behavior không nhất quán và khó test.

**Lý do 4 — Khó mở rộng:**
Muốn thêm logging, alert, hay rate-limiting cho tất cả lỗi 401 → phải sửa mọi Filter có try-catch. Với `AuthenticationEntryPoint` → chỉ sửa 1 chỗ.

---

### Lịch sử Prompt (Prompt Chain)

**Prompt 1 — Phân tích root cause:**
```
Đây là JwtAuthenticationFilter.java và stack trace lỗi:
[dán code + log]

Phân tích tại sao server trả về HTTP 500 thay vì 401 khi token sai chữ ký.
Mô tả đường đi của exception trong Spring Security filter chain.
Chưa cần đưa giải pháp.
```

**Prompt 2 — Tại sao không dùng try-catch đơn thuần:**
```
Giả sử tôi bọc parseClaimsJws() trong try-catch bên trong doFilterInternal()
và tự ghi response 401 JSON ra đó. Hãy giải thích tại sao cách này không tối ưu
trong Spring Security. Nêu ít nhất 3 lý do kỹ thuật cụ thể.
```

**Prompt 3 — Đề xuất giải pháp AuthenticationEntryPoint:**
```
Hãy đề xuất cách xử lý lỗi JWT tập trung sử dụng AuthenticationEntryPoint
của Spring Security. Giải thích cơ chế hoạt động và lợi thế so với try-catch.
```

**Prompt 4 — Sinh code đầy đủ:**
```
Viết code Java đầy đủ cho 3 file:
1. JwtAuthenticationFilter.java — có try-catch bắt JwtException, gọi
   response.sendError(401) và set attribute "jwt_error" vào request
2. JwtAuthenticationEntryPoint.java — implement AuthenticationEntryPoint,
   trả về JSON {"error":"UNAUTHORIZED","message":"..."} với Content-Type application/json
3. SecurityConfig.java — đăng ký filter và entryPoint, cấu hình stateless session
```

**Prompt 5 — Sửa lỗi AI (lần đầu):**
```
Code JwtAuthenticationEntryPoint vừa sinh thiếu response.setCharacterEncoding("UTF-8")
nên message tiếng Việt bị encoding sai. Ngoài ra, chưa xử lý riêng
ExpiredJwtException với message "Token đã hết hạn" khác với "Token không hợp lệ".
Hãy sửa 2 điểm này.
```

---

### Phân tích lỗi AI (lần sinh code đầu tiên)

**Lỗi 1:** AI không set `response.setCharacterEncoding("UTF-8")` → message lỗi tiếng Việt bị hiển thị sai ký tự trên một số client.

**Lỗi 2:** AI bắt chung `JwtException` cho cả token hết hạn và token sai chữ ký → client không phân biệt được để xử lý UX khác nhau (hết hạn thì tự refresh, sai chữ ký thì logout).

**Cách khắc phục:** Tách riêng `catch (ExpiredJwtException)` trước `catch (JwtException)` và set attribute `jwt_error` riêng biệt:
```java
} catch (ExpiredJwtException e) {
    request.setAttribute("jwt_error", "Token đã hết hạn.");
    response.sendError(401, "Token expired");
    return;
} catch (JwtException e) {
    request.setAttribute("jwt_error", "Token không hợp lệ hoặc sai chữ ký.");
    response.sendError(401, "Invalid token");
    return;
}
```

---

## PHẦN 3 — PHÂN TÍCH VÀ THIẾT KẾ HỆ THỐNG

### Nhiệm vụ 1: Tech Stack

**Prompt đã dùng:**
```
Tôi đang xây dựng nền tảng đặt vé rạp chiếu phim "Rikkei Cinema" với các yêu cầu:
- Quản lý 3 vai trò: Khách hàng, Nhân viên soát vé, Quản lý rạp
- Định giá động theo định dạng phim (2D/3D/IMAX) và khung giờ (giờ vàng 19h-21h tăng 15%,
  thứ 3 đồng giá 50.000 VNĐ cho 2D)
- Combo đồ ăn: mua kèm Combo Family giảm 10% tổng vé
- Đặt ghế real-time: khi khách chọn ghế, tất cả người dùng khác thấy trạng thái
  "Đang giữ" ngay lập tức (không được dùng polling)

Đề xuất Tech Stack đầy đủ (Frontend, Backend, Database, Real-time, Deployment).
Với mỗi công nghệ nêu lý do chọn và lý do thuyết phục khách hàng doanh nghiệp.
```

**Tóm tắt giải pháp AI đề xuất:**

| Layer | Công nghệ | Lý do |
|---|---|---|
| Frontend | React + TypeScript | Ecosystem lớn, dễ tuyển dụng, hỗ trợ tốt WebSocket |
| Backend | Spring Boot 3 (Java) | Mature, bảo mật tốt, ecosystem phong phú cho enterprise |
| Real-time | WebSocket (STOMP/SockJS) | Native support trong Spring, thích hợp đặt ghế real-time |
| Database chính | PostgreSQL | ACID, hỗ trợ row-level locking tốt cho booking đồng thời |
| Cache / Locking | Redis | Distributed lock cho "ghế đang giữ", TTL tự động release |
| Message Queue | RabbitMQ | Xử lý bất đồng bộ thông báo, email |
| Deployment | Docker + AWS ECS | Scale linh hoạt, managed service |

**Nhận xét phản biện:**

✅ **Đồng ý với:** WebSocket + Redis là lựa chọn rất phù hợp cho bài toán đặt ghế real-time. Redis Distributed Lock với TTL giải quyết triệt để race condition khi nhiều người chọn cùng 1 ghế. Spring Boot hợp lý cho team Java.

⚠️ **Phản đối / Bổ sung:** AI đề xuất RabbitMQ nhưng với quy mô rạp chiếu phim (~vài nghìn concurrent users), Kafka là over-engineering. **Nên dùng AWS SES + SNS trực tiếp** để gửi email/SMS mà không cần duy trì thêm một message broker. Điều này giảm complexity vận hành đáng kể và phù hợp hơn cho giai đoạn đầu.

---

### Nhiệm vụ 2: Entity Analysis

**Prompt đã dùng:**
```
Dựa trên nghiệp vụ Rikkei Cinema, hãy bóc tách và liệt kê các Entity cốt lõi
của database. Với mỗi entity cần có:
- Tên entity và mô tả
- Các thuộc tính quan trọng (tên, kiểu dữ liệu)
- Khóa chính (PK), khóa ngoại (FK)
- Quan hệ với entity khác (1-1, 1-N, N-N)
```

**Danh sách Entities:**

| Entity | Mô tả | Quan hệ chính |
|---|---|---|
| `User` | Tài khoản hệ thống (khách hàng, nhân viên, quản lý) | 1-N với Booking |
| `Role` | Vai trò phân quyền | N-N với User |
| `Movie` | Thông tin phim (tên, thể loại, thời lượng, định dạng) | 1-N với ShowTime |
| `Cinema` | Thông tin rạp chiếu (tên, địa chỉ) | 1-N với Hall |
| `Hall` | Phòng chiếu thuộc rạp | 1-N với Seat, 1-N với ShowTime |
| `Seat` | Ghế trong phòng chiếu (tên, loại: STANDARD/VIP/SWEETBOX) | N-N với Booking qua BookingDetail |
| `ShowTime` | Suất chiếu (giờ chiếu, định dạng, giá gốc) | 1-N với Booking, N-N với Seat |
| `Booking` | Đơn đặt vé của khách | 1-N với BookingDetail, 1-1 với Payment |
| `BookingDetail` | Chi tiết từng ghế trong đơn | N-1 với Booking, N-1 với Seat |
| `Payment` | Thông tin thanh toán | 1-1 với Booking |
| `FoodCombo` | Combo đồ ăn (Combo Family, v.v.) | N-N với Booking qua BookingCombo |
| `BookingCombo` | Bảng trung gian Booking ↔ FoodCombo | N-1 Booking, N-1 FoodCombo |
| `SeatHold` | Trạng thái "Đang giữ" real-time (lưu Redis, TTL 10 phút) | N-1 với ShowTime, Seat |

---

### Nhiệm vụ 3: ERD

**Prompt đã dùng:**
```
Dựa trên danh sách entity đã phân tích, hãy tạo mã ERD theo cú pháp Mermaid (erDiagram)
cho hệ thống Rikkei Cinema. Yêu cầu:
- Bao gồm đủ các entity: User, Role, Movie, Cinema, Hall, Seat, ShowTime,
  Booking, BookingDetail, Payment, FoodCombo, BookingCombo
- Thể hiện đúng cardinality (||--o{, }o--||, v.v.)
- Liệt kê các thuộc tính quan trọng với kiểu dữ liệu và đánh dấu PK/FK
- Chỉ trả về code Mermaid, không giải thích thêm
```
    USER {
        uuid id PK
        string full_name
        string email
        string password_hash
        string phone
        string device_token
        int loyalty_points
        timestamp created_at
    }
    ROLE {
        uuid id PK
        string name
    }
    USER_ROLE {
        uuid user_id FK
        uuid role_id FK
    }
    MOVIE {
        uuid id PK
        string title
        string genre
        int duration_minutes
        string format
        string poster_url
        date release_date
    }
    CINEMA {
        uuid id PK
        string name
        string address
        string city
    }
    HALL {
        uuid id PK
        uuid cinema_id FK
        string name
        int total_seats
    }
    SEAT {
        uuid id PK
        uuid hall_id FK
        string row_label
        int seat_number
        string type
    }
    SHOWTIME {
        uuid id PK
        uuid movie_id FK
        uuid hall_id FK
        timestamp start_time
        string format
        double base_price
    }
    BOOKING {
        uuid id PK
        uuid user_id FK
        uuid showtime_id FK
        double total_amount
        string status
        timestamp booked_at
    }
    BOOKING_DETAIL {
        uuid id PK
        uuid booking_id FK
        uuid seat_id FK
        double seat_price
    }
    PAYMENT {
        uuid id PK
        uuid booking_id FK
        string method
        double amount
        string status
        timestamp paid_at
    }
    FOOD_COMBO {
        uuid id PK
        string name
        double price
        double discount_percent
    }
    BOOKING_COMBO {
        uuid id PK
        uuid booking_id FK
        uuid food_combo_id FK
        int quantity
    }

    USER ||--o{ USER_ROLE : has
    ROLE ||--o{ USER_ROLE : assigned_to
    CINEMA ||--o{ HALL : contains
    HALL ||--o{ SEAT : has
    HALL ||--o{ SHOWTIME : hosts
    MOVIE ||--o{ SHOWTIME : shown_in
    USER ||--o{ BOOKING : makes
    SHOWTIME ||--o{ BOOKING : booked_for
    BOOKING ||--o{ BOOKING_DETAIL : contains
    SEAT ||--o{ BOOKING_DETAIL : reserved_in
    BOOKING ||--|| PAYMENT : paid_via
    BOOKING ||--o{ BOOKING_COMBO : includes
    FOOD_COMBO ||--o{ BOOKING_COMBO : included_in
```

