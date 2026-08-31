# Báo cáo Thiết kế Kiến trúc Phân rã (Decomposition) & Tư duy DDD

> **Môn học / Chuyên đề:** Microservices Architecture & Domain-Driven Design (DDD)  
> **Bài tập:** Phân tách hệ thống TMĐT thành 3 Project Spring Boot độc lập (Customer, Product, Order).

---

## 1. Tổng quan Kiến trúc Hệ thống

Hệ thống Thương Mại Điện Tử (E-Commerce) được phân rã thành **3 Microservices Spring Boot độc lập (Standalone Projects)** tuân thủ triệt để nguyên lý **Domain-Driven Design (DDD)** và mẫu kiến trúc **Database-per-Service**:

1. **Customer Service** (`Port 8081`): Quản lý hồ sơ, thông tin định danh và tài khoản khách hàng.
2. **Product Service** (`Port 8082`): Quản lý danh mục hàng hóa, giá niêm yết và số lượng tồn kho.
3. **Order Service** (`Port 8083`): Quản lý vòng đời đơn hàng, lịch sử giao dịch và trạng thái xử lý đơn.

```mermaid
flowchart TD
    subgraph ClientLayer ["Client Layer (Web / Mobile Apps / API Gateway)"]
        Client["Client / Frontend / Gateway"]
    end

    subgraph CustomerContext ["Bounded Context: Customer"]
        CS["Customer Service<br/>(Port: 8081)"]
        C_DB[("Customer DB<br/>(H2 / PostgreSQL)")]
        CS -->|Read / Write| C_DB
    end

    subgraph ProductContext ["Bounded Context: Product & Catalog"]
        PS["Product Service<br/>(Port: 8082)"]
        P_DB[("Product DB<br/>(H2 / PostgreSQL)")]
        PS -->|Read / Write| P_DB
    end

    subgraph OrderContext ["Bounded Context: Order & Sales"]
        OS["Order Service<br/>(Port: 8083)"]
        O_DB[("Order DB<br/>(H2 / PostgreSQL)")]
        OS -->|Read / Write| O_DB
    end

    Client -->|HTTP /api/customers| CS
    Client -->|HTTP /api/products| PS
    Client -->|HTTP /api/orders| OS

    classDef serviceStyle fill:#2b6cb0,stroke:#1a365d,stroke-width:2px,color:#fff;
    classDef dbStyle fill:#2f855a,stroke:#22543d,stroke-width:2px,color:#fff;
    classDef clientStyle fill:#4a5568,stroke:#2d3748,stroke-width:2px,color:#fff;

    class CS,PS,OS serviceStyle;
    class C_DB,P_DB,O_DB dbStyle;
    class Client clientStyle;
```

---

## 2. Thiết kế Thực thể & Bounded Contexts

```mermaid
classDiagram
    namespace CustomerService {
        class Customer {
            +Long id
            +String fullName
            +String email
            +String password
            +String address
        }
    }

    namespace ProductService {
        class Product {
            +Long id
            +String name
            +BigDecimal price
            +Integer stockQuantity
            +String description
        }
    }

    namespace OrderService {
        class Order {
            +Long id
            +Long customerId
            +LocalDateTime orderDate
            +BigDecimal totalAmount
            +OrderStatus status
        }
        class OrderStatus {
            <<enumeration>>
            PENDING
            CONFIRMED
            PROCESSING
            SHIPPED
            DELIVERED
            CANCELLED
        }
    }

    Order --> OrderStatus : status
    Order ..> Customer : loosely references by customerId
```

### Chi tiết các thuộc tính theo yêu cầu:

| Service | Thực thể (Entity) | Thuộc tính | Kiểu dữ liệu | Bounded Context Ý nghĩa |
| :--- | :--- | :--- | :--- | :--- |
| **Customer Service** | `Customer` | `id`<br>`fullName`<br>`email`<br>`password`<br>`address` | `Long`<br>`String`<br>`String`<br>`String`<br>`String` | Đại diện cho chủ thể người dùng, định danh, bảo mật tài khoản và địa chỉ hồ sơ người dùng. |
| **Product Service** | `Product` | `id`<br>`name`<br>`price`<br>`stockQuantity`<br>`description` | `Long`<br>`String`<br>`BigDecimal`<br>`Integer`<br>`String` | Đại diện cho hàng hóa trong kho, phục vụ việc định giá, kiểm tra tồn kho và hiển thị danh mục. |
| **Order Service** | `Order` | `id`<br>`customerId`<br>`orderDate`<br>`totalAmount`<br>`status` | `Long`<br>`Long`<br>`LocalDateTime`<br>`BigDecimal`<br>`OrderStatus` | Đại diện cho bản ghi giao dịch đặt hàng, ghi nhận ai đặt (`customerId`), thời gian đặt, tổng giá trị và trạng thái xử lý. |

---

## 3. Lý giải chuyên sâu: Tại sao Order chỉ nên lưu `customerId` mà không lưu cả đối tượng `Customer`?

Trong kiến trúc Monolith truyền thống, ta thường dùng `@ManyToOne private Customer customer;` liên kết Foreign Key trực tiếp. Tuy nhiên, khi chuyển sang kiến trúc **Microservices** và áp dụng **Domain-Driven Design (DDD)**, việc `Order` chỉ lưu `customerId` (Identity Reference) là nguyên tắc cốt lõi vì các lý do sau:

```mermaid
graph LR
    subgraph AntiPattern ["❌ Anti-Pattern: Tight Coupling (Shared Entity)"]
        O1["Order Entity"] -->|Direct JPA Object Mapping| C1["Full Customer Entity<br/>(id, fullName, email, password, address)"]
        style AntiPattern fill:#fed7d7,stroke:#e53e3e,stroke-width:2px;
    end

    subgraph BestPractice ["✅ DDD Best Practice: Loose Coupling via Identity"]
        O2["Order Context<br/>(Order Entity)"] -->|Stores ID only: customerId = 1| ID["customerId (Reference Identity)"]
        C2["Customer Context<br/>(Customer Entity)"] -.->|Owns lifecycle & data| ID
        style BestPractice fill:#c6f6d5,stroke:#38a169,stroke-width:2px;
    end
```

### 1. Bounded Context & Tính độc lập miền (DDD Ubiquitous Language)
* Trong **Customer Context**, `Customer` là một **Aggregate Root** đầy đủ chứa thông tin đăng nhập, mật khẩu, trạng thái tài khoản, lịch sử thay đổi thông tin cá nhân.
* Trong **Order Context**, khái niệm khách hàng chỉ đóng vai trò là **người mua (Buyer ID)** để định danh xem giao dịch thuộc về ai. Order Service không quan tâm và không có thẩm quyền quản lý thông tin tài khoản hay mật khẩu của khách hàng.

### 2. Loose Coupling (Giảm thiểu sự phụ thuộc) & Độc lập triển khai
* Nếu `Order` chứa cả đối tượng `Customer`, mỗi khi `Customer Service` thay đổi cấu trúc bảng (thêm trường avatar, thay đổi hash mật khẩu, phân quyền role), `Order Service` cũng sẽ bị ảnh hưởng, buộc phải sửa đổi code, compile và deploy lại.
* Khi chỉ lưu `customerId`, hai service hoàn toàn tách biệt (decoupled), mỗi team có thể phát triển, nâng cấp và triển khai độc lập mà không gây rủi ro cho nhau.

### 3. Database-per-Service & Ranh giới vật lý của cơ sở dữ liệu
* Mỗi Microservice sở hữu cơ sở dữ liệu riêng biệt (`Customer DB` và `Order DB`). Trong môi trường phân tán, các cơ sở dữ liệu có thể nằm ở các server, vùng địa lý hoặc thậm chí sử dụng công nghệ DB khác nhau (MySQL, PostgreSQL, MongoDB).
* Không thể tạo Foreign Key (FK) vật lý giữa các database độc lập. Do đó, việc lưu trữ khóa ngoại ở tầng logic thông qua `customerId` là giải pháp chuẩn mực.

### 4. Đảm bảo tính nhất quán dữ liệu & Tránh dư thừa (Single Source of Truth)
* Nếu lưu cả đối tượng `Customer` trong `Order`: Khi khách hàng đổi số điện thoại, đổi mật khẩu hoặc cập nhật tên, dữ liệu khách hàng lưu tại `Order` sẽ trở thành **dữ liệu rác/lạc hậu (Stale Data)** hoặc đòi hỏi cơ chế đồng bộ phức tạp (Distributed Transaction/2PC).
* Khi chỉ lưu `customerId`, `Customer Service` là **Nguồn dữ liệu duy nhất (Single Source of Truth)**. Khi cần thông tin hiển thị của khách hàng, các tầng frontend/BFF hoặc Event/API call sẽ truy vấn chính xác từ Customer Service.
*(Lưu ý: Đối với thông tin giao hàng tại thời điểm chốt đơn như địa chỉ nhận hàng, ta có thể lưu một Snapshot Value Object `shippingAddress` tại Order mà không vi phạm nguyên tắc).*

### 5. An toàn bảo mật & Phân quyền dữ liệu (Security & Privacy)
* Thực thể `Customer` chứa các dữ liệu nhạy cảm như `password`, thông tin bảo mật.
* Việc truyền và lưu trữ cả đối tượng `Customer` sang cơ sở dữ liệu của `Order Service` vi phạm nghiêm trọng **Nguyên tắc đặc quyền tối thiểu (Principle of Least Privilege)** và rủi ro rò rỉ dữ liệu (Data Leakage).

### 6. Hiệu năng & Tối ưu hóa dung lượng (Storage & Serialization Efficiency)
* Lưu trữ một trường `Long customerId` (8 bytes) nhẹ hơn rất nhiều so với việc serialize và lưu trữ toàn bộ cây dữ liệu khách hàng cho hàng triệu đơn hàng mỗi ngày, giảm tải I/O và băng thông mạng.

---

## 4. Cấu trúc Thư mục Dự án

Mỗi service là một **Standalone Project độc lập**, có đầy đủ Gradle Wrapper (`gradlew`, `gradlew.bat`, `gradle/`), `build.gradle.kts`, và cấu hình riêng:

```text
SS03/
├── customer-service/
│   ├── gradle/
│   ├── gradlew
│   ├── gradlew.bat
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── java/com/example/customerservice/
│       │   │   ├── config/ (DataInitializer.java)
│       │   │   ├── controller/ (CustomerController.java)
│       │   │   ├── dto/ (CustomerRequest.java, CustomerResponse.java, ApiResponse.java)
│       │   │   ├── entity/ (Customer.java)
│       │   │   ├── exception/ (GlobalExceptionHandler.java, ResourceNotFoundException.java, ...)
│       │   │   ├── repository/ (CustomerRepository.java)
│       │   │   ├── service/ (CustomerService.java, impl/CustomerServiceImpl.java)
│       │   │   └── CustomerServiceApplication.java
│       │   └── resources/ (application.yml)
│       └── test/
│
├── product-service/
│   ├── gradle/
│   ├── gradlew
│   ├── gradlew.bat
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── java/com/example/productservice/
│       │   │   ├── config/ (DataInitializer.java)
│       │   │   ├── controller/ (ProductController.java)
│       │   │   ├── dto/ (ProductRequest.java, ProductResponse.java, ApiResponse.java)
│       │   │   ├── entity/ (Product.java)
│       │   │   ├── exception/ (GlobalExceptionHandler.java, InsufficientStockException.java, ...)
│       │   │   ├── repository/ (ProductRepository.java)
│       │   │   ├── service/ (ProductService.java, impl/ProductServiceImpl.java)
│       │   │   └── ProductServiceApplication.java
│       │   └── resources/ (application.yml)
│       └── test/
│
├── order-service/
│   ├── gradle/
│   ├── gradlew
│   ├── gradlew.bat
│   ├── build.gradle.kts
│   ├── settings.gradle.kts
│   └── src/
│       ├── main/
│       │   ├── java/com/example/orderservice/
│       │   │   ├── config/ (DataInitializer.java)
│       │   │   ├── controller/ (OrderController.java)
│       │   │   ├── dto/ (OrderRequest.java, OrderResponse.java, OrderStatusUpdateRequest.java, ...)
│       │   │   ├── entity/ (Order.java, OrderStatus.java)
│       │   │   ├── exception/ (GlobalExceptionHandler.java, InvalidOrderStateException.java, ...)
│       │   │   ├── repository/ (OrderRepository.java)
│       │   │   ├── service/ (OrderService.java, impl/OrderServiceImpl.java)
│       │   │   └── OrderServiceApplication.java
│       │   └── resources/ (application.yml)
│       └── test/
│
├── .gitignore
└── README.md
```

---

## 5. Danh sách REST API Endpoints

### 1. Customer Service (`http://localhost:8081`)

| Method | Endpoint | Mô tả | Request Body mẫu |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/customers` | Tạo mới khách hàng | `{"fullName": "Nguyen Van A", "email": "nguyenvana@example.com", "password": "password123", "address": "123 Nguyen Trai, HN"}` |
| `GET` | `/api/customers` | Lấy toàn bộ khách hàng | *Không có* |
| `GET` | `/api/customers/{id}` | Lấy chi tiết khách hàng theo ID | *Không có* |
| `PUT` | `/api/customers/{id}` | Cập nhật thông tin khách hàng | `{"fullName": "Nguyen Van A Updated", "email": "nguyenvana@example.com", "password": "newpassword123", "address": "456 Le Loi, DN"}` |
| `DELETE`| `/api/customers/{id}` | Xóa khách hàng | *Không có* |

### 2. Product Service (`http://localhost:8082`)

| Method | Endpoint | Mô tả | Request Body mẫu |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/products` | Tạo sản phẩm mới | `{"name": "iPhone 16 Pro Max", "price": 1299.99, "stockQuantity": 50, "description": "256GB Desert Titanium"}` |
| `GET` | `/api/products` | Lấy danh sách sản phẩm (hỗ trợ `?search=`) | *Không có* |
| `GET` | `/api/products/{id}` | Lấy chi tiết sản phẩm | *Không có* |
| `PUT` | `/api/products/{id}` | Cập nhật sản phẩm | `{"name": "iPhone 16 Pro Max 512GB", "price": 1499.99, "stockQuantity": 40, "description": "512GB Desert Titanium"}` |
| `PATCH`| `/api/products/{id}/stock` | Cập nhật kho (`?change=-1` hoặc `?change=10`) | *Không có* |
| `DELETE`| `/api/products/{id}` | Xóa sản phẩm | *Không có* |

### 3. Order Service (`http://localhost:8083`)

| Method | Endpoint | Mô tả | Request Body mẫu |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/orders` | Tạo đơn hàng mới | `{"customerId": 1, "totalAmount": 1850.00}` |
| `GET` | `/api/orders` | Lấy danh sách đơn (hỗ trợ lọc `?customerId=` hoặc `?status=`) | *Không có* |
| `GET` | `/api/orders/{id}` | Lấy chi tiết đơn hàng | *Không có* |
| `PATCH`| `/api/orders/{id}/status` | Cập nhật trạng thái đơn hàng | `{"status": "PROCESSING"}` |
| `POST` | `/api/orders/{id}/cancel` | Hủy đơn hàng | *Không có* |
| `DELETE`| `/api/orders/{id}` | Xóa đơn hàng | *Không có* |

---

## 6. Hướng dẫn Chạy & Kiểm thử Từng Service

Mỗi service hoạt động hoàn toàn độc lập, có thể khởi động riêng biệt:

### Khởi động Customer Service (Port 8081):
```bash
cd customer-service
./gradlew bootRun
# Hoặc trên Windows PowerShell:
# .\gradlew.bat bootRun
```

### Khởi động Product Service (Port 8082):
```bash
cd product-service
./gradlew bootRun
# Hoặc trên Windows PowerShell:
# .\gradlew.bat bootRun
```

### Khởi động Order Service (Port 8083):
```bash
cd order-service
./gradlew bootRun
# Hoặc trên Windows PowerShell:
# .\gradlew.bat bootRun
```

### Chạy Automated Tests cho từng service:
```bash
cd customer-service && ./gradlew test
cd ../product-service && ./gradlew test
cd ../order-service && ./gradlew test
```

### H2 In-Memory Database Console:
- Customer DB: `http://localhost:8081/h2-console` (JDBC URL: `jdbc:h2:mem:customer_db`)
- Product DB: `http://localhost:8082/h2-console` (JDBC URL: `jdbc:h2:mem:product_db`)
- Order DB: `http://localhost:8083/h2-console` (JDBC URL: `jdbc:h2:mem:order_db`)
