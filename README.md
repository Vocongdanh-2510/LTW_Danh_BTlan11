# DanhTech Store — Cửa hàng Công nghệ & Chat Hỗ trợ Khách hàng Realtime (LTWs11)

- **Đề tài:** Vận dụng WebSocket (STOMP + SockJS), Spring Boot và Nimbus JOSE + JWT để xây dựng website bán hàng tích hợp chức năng Chat Hỗ trợ Khách hàng trực tuyến
- **Sinh viên thực hiện:** Võ Công Danh
- **MSSV:** 24110010
- **Package gốc:** `vn.iotstar`
- **Nền tảng kế thừa từ Tuần 10:** Spring Boot 4.2.0, Java 21, Spring Security 7, Nimbus JOSE + JWT (Access/Refresh/Revoke Token), MapStruct, Lombok, SQL Server (`webst10`), Thymeleaf.

---

## 1. Tìm hiểu cơ chế hoạt động của WebSocket

### 1.1. WebSocket là gì?
**WebSocket** (chuẩn **RFC 6455**) là giao thức truyền thông hai chiều đồng thời (**Full-Duplex**) giữa Client và Server chỉ trên **một kết nối TCP duy nhất** được duy trì liên tục. Khác với HTTP truyền thống hoạt động theo mô hình Request–Response một chiều (Client phải chủ động hỏi trước), WebSocket cho phép cả Client và Server chủ động đẩy dữ liệu (*push*) cho nhau bất kỳ lúc nào với độ trễ rất thấp.

### 1.2. Vòng đời một kết nối WebSocket
1. **Opening Handshake (Bắt tay nâng cấp từ HTTP):**
   - Client gửi một HTTP `GET` request kèm các header đặc biệt: `Upgrade: websocket`, `Connection: Upgrade`, `Sec-WebSocket-Key` (chuỗi ngẫu nhiên Base64) và `Sec-WebSocket-Version: 13`.
   - Server kiểm tra hợp lệ, nối `Sec-WebSocket-Key` với chuỗi GUID chuẩn `258EAFA5-E914-47DA-95CA-C5AB0DC85B11`, băm SHA-1 rồi mã hóa Base64 để trả về `Sec-WebSocket-Accept` cùng mã trạng thái **`101 Switching Protocols`**.
2. **Trao đổi dữ liệu bằng Data Frames:**
   - Sau bước bắt tay, kết nối chuyển hẳn sang giao thức WebSocket trên cùng socket TCP.
   - Dữ liệu được đóng gói thành các **Frame** (Text / Binary) với phần header siêu nhẹ chỉ **2–14 bytes** (giảm đáng kể chi phí băng thông so với HTTP header hàng trăm bytes). Giao thức còn hỗ trợ control frame `Ping`/`Pong` để kiểm tra tình trạng sống của kết nối (*heartbeat*).
3. **Closing Handshake (Đóng kết nối):**
   - Một trong hai bên gửi `Close` frame kèm mã lý do; bên còn lại xác nhận bằng `Close` frame tương ứng rồi đóng kết nối TCP an toàn.

```mermaid
sequenceDiagram
    participant C as Trình duyệt (Client)
    participant S as Spring Boot Server
    C->>S: HTTP GET /ws (Upgrade: websocket, Sec-WebSocket-Key)
    S-->>C: HTTP 101 Switching Protocols (Sec-WebSocket-Accept)
    Note over C,S: Kết nối TCP chuyển sang Full-Duplex WebSocket
    C->>S: STOMP CONNECT (Authorization: Bearer JWT)
    S-->>C: STOMP CONNECTED
    C->>S: STOMP SUBSCRIBE /topic/rooms.{roomCode}
    C->>S: STOMP SEND /app/chat.send/{roomCode}
    S-->>C: Broadcast tin nhắn tới /topic/rooms.{roomCode}
    C->>S: Close Frame
    S-->>C: Close Frame (Đóng TCP)
```

### 1.3. So sánh WebSocket với HTTP Polling & Server-Sent Events (SSE)

| Tiêu chí | HTTP Short Polling | HTTP Long Polling | Server-Sent Events (SSE) | WebSocket |
| :--- | :--- | :--- | :--- | :--- |
| **Hướng truyền** | 1 chiều (Client hỏi định kỳ) | 1 chiều (giả lập 2 chiều) | 1 chiều (Server → Client) | **2 chiều đồng thời (Full-Duplex)** |
| **Kết nối TCP** | Đóng/mở liên tục | Mở lại sau mỗi lần nhận phản hồi | 1 kết nối HTTP dài hạn | **1 kết nối TCP duy nhất** |
| **Chi phí Header** | Rất cao | Cao | Thấp | **Cực thấp (2–14 bytes/frame)** |
| **Phù hợp cho** | Cập nhật không gấp | Thông báo đơn giản | News feed, log streaming | **Chat CSKH, game, cộng tác realtime** |

### 1.4. STOMP over WebSocket & SockJS trong Spring Boot
- **STOMP (Simple Text Oriented Messaging Protocol):** Là sub-protocol chạy trên WebSocket giúp định tuyến thông điệp theo mô hình **Pub/Sub** rõ ràng (`/app/...` để gửi lên `@MessageMapping`, `/topic/...` để broadcast đến các client đã subscribe).
- **SockJS:** Cơ chế fallback tự động chuyển sang HTTP Streaming / Long Polling nếu môi trường mạng hoặc proxy chặn WebSocket thuần.

---

## 2. Giới thiệu tổng quan ứng dụng DanhTech Store

**DanhTech Store** là ứng dụng thương mại điện tử công nghệ phát triển trên nền tảng dự án Tuần 10 (`vn.iotstar`), mở rộng toàn diện các tính năng cửa hàng và trọng tâm là hệ thống **Chat Hỗ trợ Khách hàng theo thời gian thực (Realtime WebSocket STOMP)**:

- **Cửa hàng trực tuyến:** Trang chủ, danh mục sản phẩm, tìm kiếm/lọc/sắp xếp sản phẩm, trang chi tiết sản phẩm có nút **"Tư vấn trực tuyến sản phẩm này"** gắn trực tiếp sản phẩm vào phiên hỗ trợ.
- **Giỏ hàng theo tài khoản:** Lưu trữ bền vững trong SQL Server (`dt_basket_lines`), cập nhật số lượng, xóa món, hiển thị badge số lượng trên thanh điều hướng.
- **Chat Hỗ trợ Khách hàng Realtime:**
  - Khách hàng (`ROLE_USER`) tạo yêu cầu hỗ trợ (độc lập hoặc gắn với sản phẩm), gửi tin nhắn văn bản và **hình ảnh đính kèm**, xem trạng thái đang nhập (`TYPING`), xem phóng to ảnh (Lightbox), tự động kết nối lại WebSocket với chiến lược *exponential backoff* (500ms → 15s).
  - Nhân viên CSKH / Quản trị (`ROLE_ADMIN`) theo dõi toàn bộ hàng đợi hỗ trợ, lọc theo trạng thái (`WAITING`, `ACTIVE`, `WAITING_CUSTOMER`, `RESOLVED`, `CLOSED`), nhận badge số tin chưa đọc realtime, phản hồi và cập nhật trạng thái xử lý.
- **Khu vực Quản trị (`/admin`):** Thống kê tổng quan (KPI), quản lý Danh mục (CRUD), quản lý Sản phẩm (CRUD + upload ảnh), và quản lý Hàng đợi Hỗ trợ.
- **Bảo mật kép Nimbus JWT:** Toàn bộ REST API bảo vệ bởi `JwtAuthenticationFilter` và toàn bộ kết nối/subscribe/send WebSocket STOMP được kiểm soát quyền truy cập bởi `JwtStompChannelInterceptor`.
- **Giữ nguyên JWT Lab (`/jwt-lab`):** Toàn bộ tính năng kiểm thử Nimbus Access/Refresh/Revoke Token từ Tuần 10 vẫn hoạt động đầy đủ.

---

## 3. Công nghệ sử dụng

| Thành phần | Công nghệ |
| :--- | :--- |
| **Ngôn ngữ & Runtime** | Java 21 |
| **Framework** | Spring Boot 4.2.0 (Spring MVC, Spring Data JPA, Spring Validation) |
| **Bảo mật & Xác thực** | Spring Security 7, BCrypt, **Nimbus JOSE + JWT 10.0.2** |
| **Truyền thông Realtime** | Spring WebSocket, **STOMP**, **SockJS**, `JwtStompChannelInterceptor` |
| **Cơ sở dữ liệu** | Microsoft SQL Server (`DanhTech_LTWs11_24110010`, bộ bảng tiền tố `dt_*`), H2 (kiểm thử tự động) |
| **Mapping & Tiện ích** | MapStruct 1.6.3, Lombok |
| **Giao diện** | Thymeleaf (fragment layout), CSS Emerald–Slate, Vanilla JavaScript |

---

## 4. Cấu trúc mã nguồn (`vn.iotstar`)

```text
24110010_VoCongDanh_LTWs11/
├── pom.xml
├── README.md
├── sql/
│   └── schema_danhtech_24110010.sql   # Script khởi tạo CSDL DanhTech_LTWs11_24110010 (8 bảng dt_*)
└── src/
    ├── main/
    │   ├── java/vn/iotstar/
    │   │   ├── config/          # SecurityConfig, WebSocketConfig, DataInitializer, EncodingConfig
    │   │   ├── controller/      # Home, Auth, Category, Product, Cart, Media, SupportRoom, ChatWebSocket, AdminDashboard
    │   │   ├── dto/             # ApiResponse, ProductDTO, CategoryDTO, CartSummaryDTO, SupportRoomDTO, ChatMessageDTO...
    │   │   ├── entity/          # User, Role, Token, Category, Product, CartItem, SupportRoom, ChatMessage
    │   │   ├── mapper/          # ProductMapper, UserMapper, TokenMapper (MapStruct)
    │   │   ├── repository/      # Spring Data JPA repositories
    │   │   ├── security/        # NimbusJwtService, JwtAuthenticationFilter, JwtStompChannelInterceptor
    │   │   └── service/         # Category, Product, Cart, MediaStorage, SupportChat, AdminStats, Auth, Token
    │   └── resources/
    │       ├── templates/       # fragments/shell, store-home, shop, product-detail, cart, support, admin, auth, index
    │       ├── static/css/      # danhtech.css, app.css
    │       ├── static/js/       # danhtech-core.js, support-center.js, admin-console.js
    │       ├── static/images/   # Brand & product vector SVG
    │       └── application.properties
    └── test/java/vn/iotstar/    # Bộ kiểm thử tự động JUnit 5 (WebSocket, Media, Store/Cart, Support, Security)
```

---

## 5. Kiến trúc WebSocket STOMP & Bảo mật trong dự án

### 5.1. Endpoints & Destinations
- **STOMP Endpoints:** `/ws` (có SockJS fallback) và `/ws-native` (WebSocket thuần).
- **Application Prefix (`/app`):**
  - `/app/chat.join/{roomCode}` — Thông báo tham gia phòng.
  - `/app/chat.send/{roomCode}` — Gửi tin nhắn văn bản, lưu SQL Server và broadcast realtime.
  - `/app/chat.typing/{roomCode}` — Phát tín hiệu đang nhập.
  - `/app/chat.close/{roomCode}` — Đóng phiên hỗ trợ.
- **Broker Topics (`/topic`):**
  - `/topic/rooms.{roomCode}` — Kênh tin nhắn và cập nhật trạng thái của từng phòng.
  - `/topic/rooms` — Kênh cập nhật danh sách hàng đợi (chỉ `ROLE_ADMIN` được subscribe).
  - `/topic/notify.admins` & `/topic/notify.{username}` — Kênh đẩy thông báo số tin nhắn chưa đọc realtime.

### 5.2. Kiểm tra quyền ở tầng WebSocket (`JwtStompChannelInterceptor`)
1. Frame `CONNECT`: Bắt buộc mang header `Authorization: Bearer <accessToken>`; xác thực chữ ký HS256, loại `ACCESS` và trạng thái chưa thu hồi trong bảng `tokens`.
2. Frame `SUBSCRIBE` & `SEND`: Kiểm tra `canAccessRoom(roomCode, username, isAdmin)` — khách hàng chỉ được đọc/gửi trong phòng do mình tạo; `ROLE_ADMIN` có quyền quản trị toàn bộ hàng đợi.

### 5.3. Gửi hình ảnh an toàn (`MediaStorageService` & `MediaController`)
- Hỗ trợ PNG, JPEG, WEBP, GIF; giới hạn **5 MB** và tối đa **16 triệu pixel**.
- Đối chiếu **Magic Bytes** + giải mã thực tế bằng `ImageIO.read()` để chống giả mạo MIME type và chặn Path Traversal.
- Ảnh trong phòng chat được lưu trên filesystem (`uploads/support/{roomCode}/...`) và phục vụ qua `/api/media/support/{roomCode}/{fileName}` có kiểm tra quyền truy cập phòng.

---

## 6. Tài khoản mẫu & Hướng dẫn chạy

### Tài khoản khởi tạo tự động (`DataInitializer`)
| Vai trò | Tên đăng nhập | Mật khẩu | Họ tên |
| :--- | :--- | :--- | :--- |
| `ROLE_USER` (Khách hàng) | `user01` | `123456` | Võ Công Danh |
| `ROLE_ADMIN` (Quản trị & CSKH) | `admin` | `123456` | Quản trị viên DanhTech |

### Chạy ứng dụng (cổng mặc định `8082`)
1. Cấu hình chuỗi kết nối SQL Server trong file `.env` (tham khảo `.env.example`).
2. Chạy ứng dụng:
   ```powershell
   mvn spring-boot:run
   ```
3. Truy cập trình duyệt tại `http://localhost:8082`:
   - `/` — Trang chủ DanhTech Store
   - `/shop` — Cửa hàng & bộ lọc sản phẩm
   - `/cart` — Giỏ hàng cá nhân
   - `/support` — Trung tâm Chat Hỗ trợ Khách hàng Realtime
   - `/admin` — Bảng điều khiển Quản trị (`ROLE_ADMIN`)
   - `/jwt-lab` — Phòng thực hành Nimbus JWT (Tuần 10)

### Chạy kiểm thử tự động
```powershell
mvn clean test
```
Bộ kiểm thử tự động chạy trên H2 in-memory (profile `test`) bao phủ:
- `WebSocketSupportChatTests`: Xác thực JWT khi kết nối STOMP, gửi & nhận broadcast realtime và lưu DB.
- `MediaStorageServiceTests`: Lưu/tải ảnh hợp lệ, chặn ảnh giả mạo MIME và Path Traversal.
- `StoreCatalogAndCartServiceTests`: CRUD danh mục, tìm kiếm sản phẩm, thao tác giỏ hàng và thống kê Admin.
- `SupportWorkflowServiceTests`: Gắn sản phẩm vào phòng hỗ trợ, chuyển trạng thái, đếm unread 2 chiều và phân quyền phòng.
- `StorefrontAndApiSecurityTests`: Kiểm thử HTTP 200 cho tất cả trang giao diện và phân quyền `ROLE_ADMIN` / `ROLE_USER`.
