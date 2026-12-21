# Bài tập Tuần 11: Tìm hiểu WebSocket & Xây dựng Chức năng Chat Hỗ trợ Khách hàng với Spring Boot

- **Sinh viên thực hiện:** Võ Công Danh (MSSV: `24110010`)
- **Môn học:** Lập trình Web (`WEPR330479`)
- **Công nghệ:** Java 21, Spring Boot 4.2.0, Spring WebSocket (STOMP + SockJS), HTML/CSS/JavaScript

---

## Phần 1: Cơ chế hoạt động của WebSocket

### 1. WebSocket là gì?
**WebSocket** (chuẩn **RFC 6455**) là giao thức truyền thông hai chiều đồng thời (**Full-Duplex**) giữa Client và Server chỉ thông qua **một kết nối TCP duy nhất** được giữ mở liên tục. Khác với mô hình Request–Response truyền thống của HTTP (Client phải chủ động hỏi thì Server mới trả lời), WebSocket cho phép cả Client lẫn Server chủ động đẩy dữ liệu (push) cho nhau bất kỳ lúc nào với độ trễ rất thấp.

### 2. Quy trình hoạt động của một kết nối WebSocket

1. **Bước 1 — HTTP Handshake (Bắt tay nâng cấp giao thức):**
   - Client gửi một HTTP GET request kèm các header đặc biệt để yêu cầu nâng cấp kết nối:
     ```http
     GET /ws-native HTTP/1.1
     Host: localhost:8080
     Upgrade: websocket
     Connection: Upgrade
     Sec-WebSocket-Key: dGhlIHNhbXBsZSBub25jZQ==
     Sec-WebSocket-Version: 13
     ```
   - Nếu Server hỗ trợ WebSocket, Server phản hồi mã **`101 Switching Protocols`** kèm `Sec-WebSocket-Accept` (được băm SHA-1 + Base64 từ `Sec-WebSocket-Key` và GUID chuẩn của RFC 6455).
2. **Bước 2 — Duy trì kết nối & Trao đổi Data Frames:**
   - Sau khi bắt tay thành công, kết nối HTTP ban đầu được nâng cấp thành kết nối WebSocket trên cùng socket TCP.
   - Dữ liệu được truyền dưới dạng các **Frame** (khung nhị phân hoặc text UTF-8) với phần header chỉ từ **2 đến 14 bytes**, không phải gửi lại toàn bộ HTTP headers/cookies cho mỗi tin nhắn.
   - Hai bên có thể gửi/nhận tin nhắn đồng thời (Full-Duplex) và dùng `Ping`/`Pong` frames để kiểm tra kết nối còn sống (heartbeat).
3. **Bước 3 — Đóng kết nối (Closing Handshake):**
   - Một trong hai bên gửi `Close` frame (kèm mã trạng thái như `1000 Normal Closure`), bên còn lại xác nhận và đóng socket TCP.

### 3. So sánh WebSocket với các kỹ thuật giao tiếp khác

| Tiêu chí | HTTP Short Polling | HTTP Long Polling | Server-Sent Events (SSE) | WebSocket |
| :--- | :--- | :--- | :--- | :--- |
| **Hướng truyền** | 1 chiều (Client hỏi) | 1 chiều (giả lập 2 chiều) | 1 chiều (Server → Client) | **2 chiều (Full-Duplex)** |
| **Kết nối TCP** | Tạo mới liên tục | Tạo lại sau mỗi phản hồi | Giữ 1 kết nối HTTP | **1 kết nối TCP duy nhất** |
| **Chi phí Header** | Rất cao | Cao | Thấp (sau khi mở) | **Cực thấp (2–14 bytes/frame)** |
| **Độ trễ** | Cao | Trung bình | Thấp | **Rất thấp (real-time)** |
| **Ứng dụng phù hợp** | Cập nhật không gấp | Thông báo đơn giản | Live feed, log stream | **Chat, game, dashboard real-time** |

### 4. STOMP và SockJS trong Spring Boot
- **WebSocket thuần** chỉ định nghĩa việc truyền frame text/binary, chưa có khái niệm phòng chat, định tuyến hay pub/sub.
- **STOMP (Simple Text Oriented Messaging Protocol)** chạy bên trên WebSocket, cung cấp các lệnh `CONNECT`, `SUBSCRIBE`, `SEND`, `DISCONNECT` và các đích đến (destination):
  - `/app/...`: Client gửi tin nhắn lên `@MessageMapping` trên Spring Boot Controller.
  - `/topic/...`: Publish-Subscribe broadcast tới tất cả client đang đăng ký (ví dụ: phòng chat `/topic/rooms.{roomId}` hoặc danh sách phòng `/topic/rooms`).
- **SockJS**: Thư viện fallback tự động chuyển sang HTTP Streaming / Long Polling nếu trình duyệt hoặc proxy/firewall chặn WebSocket thuần.

---

## Phần 2: Ứng dụng Chat Hỗ trợ Khách hàng

### 1. Kiến trúc & Luồng xử lý

```text
[Khách hàng (index.html)]                    [Spring Boot Server]                    [Nhân viên CSKH (support.html)]
          |                                           |                                           |
          |--- POST /api/rooms ---------------------->| (Tạo phòng ROOM-XXXX)                   |
          |--- WS CONNECT /ws ----------------------->|<---------------------- WS CONNECT /ws ----|
          |                                           |                                           |
          |--- SEND /app/chat.join/{roomId} --------->|                                           |
          |                                           |--- BROADCAST /topic/rooms --------------->| (Cập nhật danh sách phòng)
          |--- SEND /app/chat.send/{roomId} --------->|                                           |
          |<-- BROADCAST /topic/rooms.{roomId} -------|--- BROADCAST /topic/rooms.{roomId} ------>|
          |                                           |                                           |
          |                                           |<-- SEND /app/chat.send/{roomId} ----------| (Nhân viên phản hồi)
          |<-- BROADCAST /topic/rooms.{roomId} -------|--- BROADCAST /topic/rooms.{roomId} ------>|
          |                                           |<-- SEND /app/chat.close/{roomId} ---------| (Đóng phiên hỗ trợ)
          |<-- BROADCAST /topic/rooms.{roomId} -------|--- BROADCAST /topic/rooms.{roomId} ------>|
```

### 2. Tính năng đã xây dựng
- **Phía Khách hàng (`/` - `index.html`):**
  - Nhập tên và chọn chủ đề cần hỗ trợ (Đơn hàng, Kỹ thuật, Thanh toán, Tư vấn).
  - Gửi và nhận tin nhắn theo thời gian thực qua WebSocket (STOMP + SockJS).
  - Hiển thị trạng thái kết nối WebSocket, trạng thái phiên hỗ trợ (`Đang chờ nhân viên`, `Đang hỗ trợ`, `Đã đóng`) và chỉ báo đang nhập (`typing...`).
  - Tự động lưu phiên vào `sessionStorage` và tải lại lịch sử chat khi F5.
- **Phía Nhân viên CSKH (`/support.html`):**
  - Nhận danh sách yêu cầu mới và số tin nhắn chưa đọc (`unreadCount`) cập nhật tức thì qua `/topic/rooms`.
  - Lọc danh sách theo trạng thái (`Tất cả`, `Đang chờ`, `Đang xử lý`, `Đã đóng`).
  - Tham gia phòng chat, sử dụng câu trả lời nhanh (Quick Replies), xem chỉ báo khách hàng đang nhập và đóng phiên hỗ trợ khi xử lý xong.

### 3. Cấu trúc dự án

```text
src/
├── main/
│   ├── java/vn/iotstar/ltws11/
│   │   ├── Ltws11WebsocketChatApplication.java
│   │   ├── config/WebSocketConfig.java
│   │   ├── controller/
│   │   │   ├── ChatController.java
│   │   │   └── SupportRoomController.java
│   │   ├── model/
│   │   │   ├── ChatMessage.java
│   │   │   └── SupportRoom.java
│   │   └── service/ChatRoomService.java
│   └── resources/
│       ├── application.properties
│       └── static/
│           ├── css/style.css
│           ├── index.html
│           └── support.html
└── test/
    └── java/vn/iotstar/ltws11/ChatSupportIntegrationTest.java
```

### 4. Hướng dẫn chạy & kiểm thử

1. **Chạy ứng dụng:**
   ```bash
   mvn spring-boot:run
   ```
2. **Trải nghiệm chức năng chat 2 chiều:**
   - Mở trình duyệt tab 1: `http://localhost:8080/` (vai trò **Khách hàng**) → Nhập tên và bấm **Bắt đầu chat ngay**.
   - Mở trình duyệt tab 2: `http://localhost:8080/support.html` (vai trò **Nhân viên CSKH**) → Chọn phiên chat vừa tạo ở cột bên trái để trò chuyện real-time.
3. **Chạy kiểm thử tự động:**
   ```bash
   mvn test
   ```
