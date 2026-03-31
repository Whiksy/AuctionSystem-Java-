# AuctionSystem - Java Spring Boot Migration

## 📋 Tổng Quan Dự Án (Project Overview)

**Trạng Thái:** ✅ Phase 2 Complete (100% - Services & Controllers)
**Ngôn Ngữ:** Java 17 + Spring Boot 3.5.13
**Cơ Sở Dữ Liệu:** MySQL 8.0+
**Cache:** Redis
**Xác Thực:** JWT (JSON Web Token)
**Real-time:** WebSocket (STOMP)
**Thanh Toán:** MoMo Gateway

---

## 📊 Kiến Trúc Dự Án (Architecture)

```
AuctionSystem (Java Spring Boot)
├── Controller Layer (REST API)
│   ├── AuthController
│   ├── ProductController
│   ├── AuctionController
│   ├── BidController
│   ├── PaymentController
│   ├── UserController
│   ├── ReviewController
│   ├── MessageController
│   └── AdminController
│
├── Service Layer (Business Logic)
│   ├── AuthService
│   ├── ProductService
│   ├── AuctionService
│   ├── BiddingService
│   ├── WalletService
│   ├── ReviewService
│   ├── MessageService
│   ├── UserService
│   ├── PaymentService
│   ├── AdminService
│   ├── SchedulerService
│   ├── CacheService
│   └── FileUploadService
│
├── Repository Layer (Data Access)
│   ├── UserRepository
│   ├── ProductRepository
│   ├── AuctionRepository
│   ├── BidRepository
│   ├── PaymentRepository
│   ├── ReviewRepository
│   ├── MessageRepository
│   ├── WalletRepository
│   └── (11+ Repositories)
│
├── Entity Layer (Data Models)
│   ├── User
│   ├── Role
│   ├── Product
│   ├── Category
│   ├── Auction
│   ├── Bid
│   ├── Payment
│   ├── Review
│   ├── Message
│   ├── Wallet
│   ├── Activity
│   ├── SystemConfig
│   └── (14 Entities)
│
├── DTO Layer (Request/Response)
│   ├── Request: LoginRequest, RegisterRequest, CreateProductRequest, etc.
│   └── Response: LoginResponse, UserResponse, ProductResponse, etc.
│
├── Configuration
│   ├── DatabaseConfig
│   ├── RedisConfig
│   ├── SecurityConfig
│   ├── WebSocketConfig
│   ├── CorsConfig
│   └── JacksonConfig
│
├── Security & Authentication
│   ├── JwtTokenProvider
│   ├── CustomUserDetailsService
│   ├── JwtAuthenticationFilter
│   └── GlobalExceptionHandler
│
├── Utilities
│   ├── ValidationUtils
│   ├── DateTimeUtils
│   ├── CryptoUtils
│   └── ConversionUtils
│
└── WebSocket Handlers
    ├── BidWebSocketHandler
    └── AuctionWebSocketHandler
```

---

## 🚀 Cách Chạy Dự Án (Getting Started)

### 1. Yêu cầu (Requirements)
- Java 17+
- Maven 3.8+
- MySQL 8.0+
- Redis 6.0+

### 2. Cấu hình Database
```sql
CREATE DATABASE AuctionWebsite;
USE AuctionWebsite;
```

### 3. Cấu hình Redis
```bash
# Start Redis server
redis-server
```

### 4. Cập nhật application.properties
```properties
spring.datasource.url=jdbc:mysql://localhost:3306/AuctionWebsite
spring.datasource.username=root
spring.datasource.password=password

spring.data.redis.host=localhost
spring.redis.port=6379

app.jwt.secret=your-secret-key-here
app.jwt.expiration=86400000
```

### 5. Build & Run
```bash
# Build project
mvn clean package

# Run application
mvn spring-boot:run

# Or run JAR file
java -jar target/auctionsystem-1.0.0.jar
```

Ứng dụng sẽ khởi động tại `http://localhost:8080`

---

## 📚 API Endpoints

### Authentication (Xác Thực)
- `POST /api/auth/register` - Đăng ký tài khoản mới
- `POST /api/auth/login` - Đăng nhập
- `POST /api/auth/logout` - Đăng xuất
- `GET /api/auth/me` - Lấy thông tin người dùng hiện tại

### Products (Sản Phẩm)
- `GET /api/products` - Lấy danh sách sản phẩm
- `GET /api/products/{id}` - Lấy thông tin sản phẩm
- `POST /api/products` - Tạo sản phẩm mới
- `DELETE /api/products/{id}` - Xóa sản phẩm
- `GET /api/products/category/{categoryId}` - Lấy sản phẩm theo danh mục

### Auctions (Đấu Giá)
- `GET /api/auctions` - Lấy danh sách phiên đấu giá
- `GET /api/auctions/{id}` - Lấy thông tin phiên đấu giá
- `POST /api/auctions` - Tạo phiên đấu giá mới
- `GET /api/auctions/seller/{sellerId}` - Lấy phiên đấu giá của seller

### Bids (Nấu Giá)
- `POST /api/bids` - Tạo lượt nấu giá
- `GET /api/bids/auction/{auctionId}` - Lấy lịch sử nấu giá
- `GET /api/bids/user` - Lấy lịch sử nấu giá của người dùng

### Payments (Thanh Toán)
- `POST /api/payments/{auctionId}` - Tạo đơn thanh toán
- `GET /api/payments/{id}` - Lấy thông tin thanh toán
- `GET /api/payments` - Lấy danh sách thanh toán
- `POST /api/payments/momo/callback` - Xử lý callback MoMo

### Users (Người Dùng)
- `GET /api/users/profile` - Lấy hồ sơ cá nhân
- `PUT /api/users/profile` - Cập nhật hồ sơ
- `GET /api/users/{id}` - Lấy thông tin người dùng khác

### Reviews (Đánh Giá)
- `POST /api/reviews` - Tạo đánh giá
- `GET /api/reviews/user/{userId}` - Lấy đánh giá của người dùng

### Messages (Tin Nhắn)
- `POST /api/messages` - Gửi tin nhắn
- `GET /api/messages` - Lấy danh sách tin nhắn
- `GET /api/messages/unread` - Lấy tin nhắn chưa đọc
- `PUT /api/messages/{id}/read` - Đánh dấu đã đọc

### Admin (Quản Trị)
- `GET /api/admin/stats` - Lấy thống kê hệ thống
- `GET /api/admin/users` - Lấy danh sách người dùng
- `PUT /api/admin/users/{id}/status` - Cập nhật trạng thái người dùng

---

## 🔐 Authentication (JWT)

### Cấp Token
```bash
curl -X POST http://localhost:8080/api/auth/login \
  -H "Content-Type: application/json" \
  -d '{"email":"user@example.com","password":"password123"}'

# Response
{
  "token": "eyJhbGciOiJIUzI1NiIsInR5cCI6IkpXVCJ9...",
  "tokenType": "Bearer",
  "user": {...},
  "expiresAt": "2024-04-01T12:00:00"
}
```

### Sử Dụng Token
```bash
curl -X GET http://localhost:8080/api/users/profile \
  -H "Authorization: Bearer <TOKEN>"
```

---

## 🔌 WebSocket Real-time

### Kết Nối
```javascript
// JavaScript Client
const socket = new SockJS('http://localhost:8080/ws/auction');
const stompClient = Stomp.over(socket);

stompClient.connect({}, function(frame) {
    // Subscribe to bid updates
    stompClient.subscribe('/topic/bids', function(message) {
        console.log('Bid update:', JSON.parse(message.body));
    });
    
    // Subscribe to auction updates
    stompClient.subscribe('/topic/auctions', function(message) {
        console.log('Auction update:', JSON.parse(message.body));
    });
});
```

### Gửi Bid
```javascript
stompClient.send('/app/bid', {}, JSON.stringify({
    auctionId: 1,
    bidderId: 2,
    amount: 150000
}));
```

---

## 📁 Cấu Trúc Thư Mục (Directory Structure)

```
src/main/java/com/example/auctionsystem/
├── AuctionsystemApplication.java
├── config/                    # Spring Configuration
│   ├── DatabaseConfig.java
│   ├── RedisConfig.java
│   ├── SecurityConfig.java
│   ├── WebSocketConfig.java
│   ├── CorsConfig.java
│   └── JacksonConfig.java
├── controller/                # REST Controllers
│   ├── AuthController.java
│   ├── ProductController.java
│   ├── AuctionController.java
│   ├── BidController.java
│   ├── PaymentController.java
│   ├── UserController.java
│   ├── ReviewController.java
│   ├── MessageController.java
│   └── AdminController.java
├── service/                   # Business Logic
│   ├── AuthService.java
│   ├── ProductService.java
│   ├── AuctionService.java
│   ├── BiddingService.java
│   ├── PaymentService.java
│   ├── WalletService.java
│   ├── ReviewService.java
│   ├── MessageService.java
│   ├── UserService.java
│   ├── AdminService.java
│   ├── SchedulerService.java
│   ├── CacheService.java
│   └── FileUploadService.java
├── entity/                    # JPA Entities
│   ├── User.java
│   ├── Role.java
│   ├── Product.java
│   ├── Auction.java
│   ├── Bid.java
│   ├── Payment.java
│   ├── Review.java
│   ├── Message.java
│   ├── Wallet.java
│   ├── Category.java
│   ├── ProductImage.java
│   ├── Activity.java
│   ├── SystemConfig.java
│   └── UserRole.java
├── repository/                # Data Access
│   ├── UserRepository.java
│   ├── ProductRepository.java
│   ├── AuctionRepository.java
│   ├── BidRepository.java
│   ├── PaymentRepository.java
│   ├── WalletRepository.java
│   ├── ReviewRepository.java
│   ├── MessageRepository.java
│   ├── AdminRepository.java
│   ├── ActivityRepository.java
│   ├── CategoryRepository.java
│   └── (more repositories)
├── dto/                       # Data Transfer Objects
│   ├── request/
│   │   ├── LoginRequest.java
│   │   ├── RegisterRequest.java
│   │   ├── CreateProductRequest.java
│   │   ├── CreateAuctionRequest.java
│   │   ├── BidRequest.java
│   │   ├── DepositRequest.java
│   │   ├── ReviewRequest.java
│   │   └── MessageRequest.java
│   └── response/
│       ├── LoginResponse.java
│       ├── UserResponse.java
│       ├── ProductResponse.java
│       ├── AuctionResponse.java
│       ├── BidResponse.java
│       ├── PaymentResponse.java
│       ├── ReviewResponse.java
│       ├── MessageResponse.java
│       ├── WalletResponse.java
│       ├── ProductImageResponse.java
│       └── ErrorResponse.java
├── security/                  # Security & JWT
│   ├── JwtTokenProvider.java
│   └── CustomUserDetailsService.java
├── middleware/                # Filters & Handlers
│   ├── JwtAuthenticationFilter.java
│   └── GlobalExceptionHandler.java
├── exception/                 # Custom Exceptions
│   ├── BaseException.java
│   ├── ValidationException.java
│   ├── NotFoundException.java
│   ├── UnauthorizedException.java
│   ├── ForbiddenException.java
│   ├── ConflictException.java
│   └── DatabaseException.java
├── logger/                    # Logging
│   ├── AppLogger.java
│   └── LoggerFactory.java
├── utils/                     # Utilities
│   ├── ValidationUtils.java
│   ├── DateTimeUtils.java
│   ├── CryptoUtils.java
│   └── ConversionUtils.java
└── websocket/                 # WebSocket Handlers
    ├── BidWebSocketHandler.java
    └── AuctionWebSocketHandler.java

src/main/resources/
├── application.properties      # Application Configuration
├── templates/                  # Thymeleaf Templates (if needed)
└── static/
    ├── css/
    ├── js/
    ├── images/
    └── index.html
```

---

## 🛠️ Công Nghệ Sử Dụng (Technologies)

| Công Nghệ | Phiên Bản | Mục Đích |
|-----------|----------|---------|
| Spring Boot | 3.5.13 | Framework chính |
| Java | 17 | Ngôn ngữ lập trình |
| Spring Data JPA | - | ORM & Database |
| Spring Security | 6.0 | Xác thực & Phân quyền |
| JWT (JJWT) | 0.12.3 | Token-based authentication |
| Spring WebSocket | - | Real-time communication |
| Redis/Lettuce | - | Caching & Session |
| Spring Mail | - | Email notifications |
| Lombok | - | Giảm code boilerplate |
| Maven | 3.8+ | Build tool |
| MySQL | 8.0+ | Database |
| JavaMail | - | Email sending |

---

## 💾 Cơ Sở Dữ Liệu (Database)

### Các Bảng Chính
1. **users** - Người dùng hệ thống
2. **roles** - Vai trò (ADMIN, SELLER, BUYER)
3. **user_roles** - Liên kết người dùng-vai trò
4. **categories** - Danh mục sản phẩm
5. **products** - Sản phẩm
6. **product_images** - Hình ảnh sản phẩm
7. **auctions** - Phiên đấu giá
8. **bids** - Lịch sử nấu giá
9. **payments** - Lịch sử thanh toán
10. **reviews** - Đánh giá người dùng
11. **messages** - Tin nhắn giữa người dùng
12. **wallets** - Ví điện tử
13. **activities** - Nhật ký hoạt động
14. **system_configs** - Cấu hình hệ thống

---

## 🧪 Testing

### Run Tests
```bash
mvn test
```

### Test Coverage
```bash
mvn jacoco:report
```

---

## 📝 Lưu Ý Quan Trọng (Important Notes)

✅ **Hoàn thành:**
- Phase 1: Infrastructure foundation (pom.xml, Entities, Configs, Security, Repositories)
- Phase 2: Services & Controllers (13 Services, 9 Controllers, 4 Utils, 2 WebSocket Handlers)

⏳ **Phase 3 (Tiếp theo):**
- Unit & Integration tests
- Postman collection
- Database migration scripts
- Docker setup
- Deployment documentation

---

## 👨‍💻 Tác Giả (Author)

**GitHub Copilot** - Java Spring Boot Migration System

---

## 📞 Liên Hệ (Contact)

Nếu có câu hỏi hoặc vấn đề, vui lòng liên hệ.

Last Updated: April 1, 2024
