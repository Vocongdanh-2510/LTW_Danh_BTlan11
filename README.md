# Bài Tập Tuần 11 — Tìm hiểu WebSocket & Xây dựng Chức năng Chat Hỗ trợ Khách hàng (Phát triển từ LTWs10)

- **Sinh viên:** Võ Công Danh
- **MSSV:** 24110010
- **Nền tảng kế thừa từ Tuần 10:** Spring Boot 4.2.0, Spring Security 7, Nimbus JOSE + JWT (Access/Refresh/Revoke Token), SQL Server (`webst10`), Thymeleaf.
- **Phần mở rộng Tuần 11:** Tìm hiểu cơ chế hoạt động của **WebSocket** và tích hợp chức năng **Chat Hỗ trợ Khách hàng theo thời gian thực** (STOMP + SockJS + lưu lịch sử phòng chat & tin nhắn trong SQL Server).

---

## Phần 1: Cơ Chế Hoạt Động Của WebSocket

### 1. WebSocket là gì?
**WebSocket** (chuẩn **RFC 6455**) là giao thức truyền thông hai chiều đồng thời (**Full-Duplex**) giữa Client và Server chỉ thông qua **một kết nối TCP duy nhất** được giữ mở liên tục. Khác với HTTP truyền thống (Request–Response 1 chiều), cả Client và Server đều có thể chủ động đẩy dữ liệu (push) cho nhau bất kỳ lúc nào với độ trễ cực thấp.

### 2. Quy trình hoạt động của một kết nối WebSocket
1. **HTTP Upgrade Handshake (Bắt tay nâng cấp):**
   Client gửi HTTP GET kèm header `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Key`. Nếu hợp lệ, Server trả về `101 Switching Protocols` cùng `Sec-WebSocket-Accept` (băm SHA-1 + Base64).
2. **Trao đổi Data Frames:**
   Kết nối TCP được giữ mở; dữ liệu truyền dưới dạng **Frame** (text/binary) với phần header chỉ 2–14 bytes (giảm đáng kể overhead so với HTTP). Hỗ trợ `Ping`/`Pong` giữ kết nối.
3. **Closing Handshake:**
   Một bên gửi `Close` frame, bên còn lại xác nhận và đóng socket TCP.

### 3. So sánh WebSocket với HTTP Polling & SSE

| Tiêu chí | HTTP Short Polling | HTTP Long Polling | Server-Sent Events (SSE) | WebSocket |
| :--- | :--- | :--- | :--- | :--- |
| **Hướng truyền** | 1 chiều (Client hỏi) | 1 chiều (giả lập 2 chiều) | 1 chiều (Server → Client) | **2 chiều (Full-Duplex)** |
| **Kết nối TCP** | Tạo mới liên tục | Tạo lại sau mỗi phản hồi | 1 kết nối HTTP | **1 kết nối TCP duy nhất** |
| **Chi phí Header** | Rất cao | Cao | Thấp | **Cực thấp (2–14 bytes)** |
| **Ứng dụng** | Cập nhật định kỳ | Thông báo đơn giản | Live feed, logs | **Chat, hỗ trợ trực tuyến, dashboard** |

### 4. STOMP over WebSocket & SockJS trong Spring Boot
- **STOMP (`@EnableWebSocketMessageBroker`):** Bổ sung cơ chế Pub/Sub với prefix `/app` (client gửi lên `@MessageMapping`) và `/topic` (server broadcast tới các client đăng ký).
- **SockJS (`/ws`):** Fallback tự động sang HTTP Streaming / Long Polling nếu môi trường chặn WebSocket thuần.

---

## Phần 2: Kiến Trúc Tích Hợp Vào Dự Án LTWs10

### 1. Phân quyền & Lưu trữ Database (`webst10` — SQL Server)
- **Tái sử dụng hệ thống User, Role & Nimbus JWT của Tuần 10:**
  - `ROLE_USER` (ví dụ `user01` / `123456`): Vai trò **Khách hàng**, tạo yêu cầu hỗ trợ mới và xem/chat trong các phòng của chính mình.
  - `ROLE_ADMIN` (ví dụ `admin` / `123456`): Vai trò **Nhân viên CSKH**, xem toàn bộ phòng hỗ trợ, nhận badge tin chưa đọc (`unreadCount`), trả lời real-time và đóng phiên hỗ trợ.
- **Hai bảng mới trong SQL Server:**
  - `support_rooms`: `id`, `room_code`, `customer_id`, `customer_name`, `topic`, `status` (`WAITING`/`ACTIVE`/`CLOSED`), `assigned_agent_id`, `assigned_agent_name`, `last_message`, `unread_count`, `created_at`, `updated_at`.
  - `chat_messages`: `id`, `room_id` (FK → `support_rooms`), `sender_username`, `sender_name`, `sender_role` (`CUSTOMER`/`SUPPORT`/`SYSTEM`), `content`, `message_type`, `created_at`.

### 2. Endpoints mới bổ sung
- **Giao diện:**
  - `GET /`: Trang đăng nhập/đăng ký & quản lý Nimbus JWT (kèm nút chuyển sang trang Chat Hỗ trợ).
  - `GET /support`: Giao diện **Chat Hỗ trợ Khách hàng** tích hợp JWT + WebSocket STOMP.
- **WebSocket STOMP (`/ws` và `/ws-native`):**
  - `/app/chat.join/{roomCode}` → Broadcast tới `/topic/rooms.{roomCode}` & `/topic/rooms`
  - `/app/chat.send/{roomCode}` → Lưu SQL Server & broadcast real-time
  - `/app/chat.typing/{roomCode}` → Chỉ báo đang nhập (`TYPING`)
  - `/app/chat.close/{roomCode}` → Đóng phiên hỗ trợ
- **REST API (Yêu cầu `Authorization: Bearer <accessToken>`):**
  - `GET /api/support/rooms`
  - `POST /api/support/rooms`
  - `GET /api/support/rooms/{roomCode}/messages`
  - `POST /api/support/rooms/{roomCode}/read`
  - `POST /api/support/rooms/{roomCode}/close`

### 3. Hướng dẫn chạy & kiểm thử
1. Chạy ứng dụng (cổng mặc định `8082` trong `.env`):
   ```bash
   mvn spring-boot:run
   ```
2. Mở trình duyệt:
   - Tab 1: `http://localhost:8082/support` → Bấm **Đăng nhập Khách hàng (user01)** → Tạo phiên chat mới và gửi tin nhắn.
   - Tab 2: `http://localhost:8082/support` → Bấm **Đăng nhập Nhân viên CSKH (admin)** → Chọn phiên chat ở cột trái và phản hồi real-time.
3. Chạy kiểm thử tự động:
   ```bash
   mvn test
   ```
