# Microservices Architecture & Customer Service Standardization

> **Môn học / Chuyên đề:** Microservices Architecture, Domain-Driven Design (DDD) & Error Standardization  
> **Repository:** `MD04_SS03_Bai1` / Customer Service Implementation

---

## 1. Bài tập 2: Triển khai Customer Service & Chuẩn hóa API Error

### 1.1. Mục tiêu & Công nghệ
- **Ngôn ngữ & Framework:** Java 21, Spring Boot 3.4.3, Spring Data JPA, Spring Security Crypto (BCrypt).
- **Cơ sở dữ liệu:** PostgreSQL (`customer_db`) với connection pool HikariCP.
- **Port:** `8081`
- **Mã hóa:** BCrypt Password Hashing trước khi lưu vào Database.
- **Chuẩn hóa phản hồi lỗi:** Sử dụng `@RestControllerAdvice` và format `ApiResponseError` 4 trường: `timestamp`, `status`, `error`, `message`.

### 1.2. Cấu trúc Thực thể & DTOs
- **Entity [`Customer`](file:///c:/Users/vanan/Downloads/SS03/customer-service/src/main/java/com/example/customerservice/entity/Customer.java)**:
  - `id` (`Long`, Primary Key, Auto-increment)
  - `fullName` (`String`, not null)
  - `email` (`String`, not null, unique)
  - `password` (`String`, not null, lưu dạng hash BCrypt)
- **DTOs**:
  - `CustomerRequestDTO` (fullName, email, password): Nhận dữ liệu đăng ký.
  - `CustomerResponseDTO` (id, fullName, email): Trả về thông tin khách hàng, **tuyệt đối không để lộ mật khẩu**.
  - `LoginRequestDTO` (email, password): Nhận thông tin đăng nhập.

### 1.3. Chuẩn hóa Phản hồi Lỗi (`ApiResponseError`)

Cấu trúc định dạng lỗi trả về Client:
```json
{
  "timestamp": "2024-03-20T10:30:00",
  "status": 404,
  "error": "Not Found",
  "message": "Khách hàng với ID 99 không tồn tại!"
}
```

```mermaid
sequenceDiagram
    autonumber
    actor Client
    participant Controller as CustomerController
    participant Service as CustomerService
    participant ExceptionHandler as GlobalExceptionHandler (@RestControllerAdvice)
    participant DB as PostgreSQL (customer_db)

    Client->>Controller: GET /api/v1/customers/99
    Controller->>Service: getCustomerById(99)
    Service->>DB: findById(99)
    DB-->>Service: Optional.empty()
    Service-->>ExceptionHandler: throws ResourceNotFoundException("Khách hàng với ID 99 không tồn tại!")
    ExceptionHandler-->>Client: HTTP 404 + ApiResponseError JSON
```

### 1.4. Chi tiết REST API Endpoints

| Method | Endpoint | Mục đích | Request Body mẫu | Response thành công | Response lỗi |
| :--- | :--- | :--- | :--- | :--- | :--- |
| `POST` | `/api/v1/customers/register` | Đăng ký tài khoản mới (Mã hóa mật khẩu BCrypt) | `{"fullName": "Nguyen Van A", "email": "a@example.com", "password": "secret123"}` | `201 Created`<br>`{"id": 1, "fullName": "Nguyen Van A", "email": "a@example.com"}` | `400 Bad Request` (Validation)<br>`409 Conflict` (Duplicate Email) |
| `GET` | `/api/v1/customers/{id}` | Lấy chi tiết khách hàng theo ID | *None* | `200 OK`<br>`{"id": 1, "fullName": "Nguyen Van A", "email": "a@example.com"}` | `404 Not Found`<br>`{"timestamp": "...", "status": 404, "error": "Not Found", "message": "Khách hàng với ID 99 không tồn tại!"}` |
| `PUT` | `/api/v1/customers/login` | Đăng nhập hệ thống | `{"email": "a@example.com", "password": "secret123"}` | `200 OK`<br>`{"id": 1, "fullName": "Nguyen Van A", "email": "a@example.com"}` | `400 Bad Request`<br>`{"timestamp": "...", "status": 400, "error": "Bad Request", "message": "email or password incorrect"}` |
| `GET` | `/api/v1/customers` | Lấy danh sách toàn bộ khách hàng | *None* | `200 OK`<br>`[...]` | - |
| `DELETE` | `/api/v1/customers/{id}` | Xóa khách hàng | *None* | `204 No Content` | `404 Not Found` |

---

## 2. Bài tập 1: Bản thiết kế Kiến trúc Phân rã (Decomposition)

Hệ thống E-Commerce được phân rã thành **3 Standalone Microservices** độc lập:
1. `customer-service` (Port: 8081)
2. `product-service` (Port: 8082)
3. `order-service` (Port: 8083)

### Lý do Order chỉ nên lưu `customerId` mà không lưu cả đối tượng `Customer`:
1. **DDD Bounded Context**: Trong Order Context, Order chỉ cần Reference Identity (`customerId`) để biết ai đặt hàng, không sở hữu vòng đời tài khoản hay mật khẩu của Customer.
2. **Loose Coupling**: Tránh phụ thuộc vào thay đổi cấu trúc bảng của Customer Service.
3. **Database-per-Service**: Mỗi service dùng DB riêng, không thể tạo Foreign Key ràng buộc vật lý giữa các DB phân tán.
4. **Single Source of Truth & Data Consistency**: Tránh dữ liệu cũ/lạc hậu (Stale Data) khi thông tin khách hàng cập nhật.
5. **Security & Privacy**: Không sao chép mật khẩu và dữ liệu nhạy cảm sang Order DB.
6. **Hiệu năng**: Lưu trữ `Long customerId` (8 bytes) nhẹ và tối ưu hơn rất nhiều so với toàn bộ cây object Customer.

---

## 3. Cấu hình Cơ sở dữ liệu PostgreSQL

Trong tệp `customer-service/src/main/resources/application.yml`:
```yaml
server:
  port: 8081

spring:
  application:
    name: customer-service
  datasource:
    url: ${SPRING_DATASOURCE_URL:jdbc:postgresql://localhost:5432/customer_db}
    username: ${SPRING_DATASOURCE_USERNAME:postgres}
    password: ${SPRING_DATASOURCE_PASSWORD:postgres}
    driver-class-name: org.postgresql.Driver
  jpa:
    hibernate:
      ddl-auto: update
    show-sql: true
    properties:
      hibernate:
        format_sql: true
        dialect: org.hibernate.dialect.PostgreSQLDialect
```

---

## 4. Hướng dẫn Khởi chạy & Kiểm thử

### Khởi chạy Customer Service:
```powershell
cd customer-service
.\gradlew.bat bootRun
```

### Chạy Automated Tests (MockMvc):
```powershell
cd customer-service
.\gradlew.bat test
```
Tất cả 4 test cases trong [`CustomerControllerTest`](file:///c:/Users/vanan/Downloads/SS03/customer-service/src/test/java/com/example/customerservice/CustomerControllerTest.java) đều đã pass 100%:
- `testGetCustomerNotFound`: Kiểm tra trả về đúng 404 `ApiResponseError` khi ID không tồn tại.
- `testRegisterCustomerSuccess`: Kiểm tra đăng ký thành công, mật khẩu được băm và ẩn khỏi response.
- `testLoginSuccess`: Kiểm tra đăng nhập thành công.
- `testLoginFailWrongPassword`: Kiểm tra đăng nhập thất bại trả về `email or password incorrect`.
