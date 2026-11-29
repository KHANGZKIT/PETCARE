# PET CARE — Nền tảng Đặt lịch Khám Thú cưng Trực tuyến

[![Java](https://img.shields.io/badge/Java-25-orange.svg)](https://openjdk.org/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-4.1.1-brightgreen.svg)](https://spring.io/projects/spring-boot)
[![Android](https://img.shields.io/badge/Android-SDK%2035%20(Java%2011)-green.svg)](https://developer.android.com/)
[![PostgreSQL](https://img.shields.io/badge/PostgreSQL-17%20%7C%2018-blue.svg)](https://www.postgresql.org/)
[![Architecture](https://img.shields.io/badge/Architecture-MVVM%20%2B%20RESTful%20API-purple.svg)]()
[![License](https://img.shields.io/badge/License-Academic%20Project-lightgrey.svg)]()

> **Báo cáo Bài tập lớn — Học phần Phát triển ứng dụng trên thiết bị di động**  
> **Trường Đại học Công nghiệp Hà Nội (HaUI) — Trường Công nghệ Thông tin và Truyền thông**  
> **Giảng viên hướng dẫn:** ThS. Đỗ Hữu Công  
> **Nhóm thực hiện:** Nhóm 08 (Lớp 20261IT6028001 — Khóa 18)

---

## 🐾 Giới thiệu Đề tài

**PET CARE** là giải pháp phần mềm hoàn chỉnh theo mô hình **Client – Server**, kết hợp giữa **ứng dụng di động Android** dành cho người dùng và **máy chủ backend RESTful API** cùng cơ sở dữ liệu quan hệ **PostgreSQL**.

Hệ thống giải quyết bài toán đặt lịch khám thú y nhanh chóng, tiện lợi, minh bạch theo thời gian thực; hỗ trợ người nuôi theo dõi sức khỏe thú cưng và cung cấp công cụ vận hành số hóa ca khám cho đội ngũ nhân viên phòng khám thú y.

---

## ✨ Điểm nổi bật Kỹ thuật

- **Giao diện chuẩn Warm Tactile UI & Phosphor Icons:** Trải nghiệm thị giác ấm áp, tối ưu hóa thao tác chạm, tích hợp hệ thống icon nhất quán và ảnh thực tế 10 bệnh viện thú y uy tín tại Hà Nội.
- **Tính khoảng cách GPS thực tế:** Tích hợp `UserLocationManager` (Fused/GPS Location) và bộ chọn khu vực `LocationPickerBottomSheet` giúp tính khoảng cách chính xác theo km từ vị trí người dùng đến từng phòng khám.
- **Kiến trúc Android MVVM sạch (Clean MVVM):** Sử dụng `ViewModel`, `LiveData`, `ViewBinding`, `RecyclerView` phân tầng rõ rệt giữa giao diện (UI) và tầng dữ liệu (`Repository` + `Retrofit 2` + `OkHttp`).
- **Chống đặt trùng lịch tuyệt đối (Concurrency Control):** Kết hợp kiểm soát giao dịch ở tầng Backend (`@Transactional` + `SELECT ... FOR UPDATE` bi quan) và chỉ mục duy nhất có điều kiện ở PostgreSQL (`partial unique index`), trả về chuẩn HTTP `409 Conflict`.
- **Bảo mật & Phân quyền RBAC chặt chẽ:** Xác thực không trạng thái (Stateless) qua **JWT** (JJWT 0.12.6), mã hóa mật khẩu **BCrypt**, ngăn chặn lỗ hổng IDOR và cô lập quyền xử lý lịch hẹn giữa các cơ sở phòng khám khác nhau.
- **Xóa thú cưng an toàn (Safe Pet Deletion):** Bảo vệ toàn vẹn dữ liệu lịch sử khám bệnh, tự động chặn thao tác xóa khi thú cưng đang có lịch hẹn liên kết.

---

## 🏛️ Kiến trúc Hệ thống

```text
                      ┌─────────────────────────────────────────┐
                      │        Android Mobile App (fe/)         │
                      │  Java 11 • XML Views • Clean MVVM       │
                      │  Retrofit 2 • ViewBinding • LiveData    │
                      └────────────────────┬────────────────────┘
                                           │ HTTP / JSON (REST API)
                                           │ Bearer JWT Token
                                           ▼
                      ┌─────────────────────────────────────────┐
                      │       Spring Boot Backend (be/)         │
                      │  Java 25 • Spring Boot 4.1.1            │
                      │  Spring Security • Spring Data JPA      │
                      │  Pessimistic Locking • Global Exception │
                      └────────────────────┬────────────────────┘
                                           │ JDBC / SQL (Port 5432)
                                           ▼
                      ┌─────────────────────────────────────────┐
                      │        PostgreSQL Database (database/)  │
                      │  PostgreSQL 17/18 • 6 Bảng chuẩn hóa    │
                      │  Composite FK • Conditional Unique Index│
                      └─────────────────────────────────────────┘
```

---

## 📱 Phân hệ Chức năng

### 1. Phân hệ Khách hàng (`CUSTOMER`)
- **Khởi động & Xác thực:** Màn hình Onboarding giới thiệu tính năng, đăng ký tài khoản mới, đăng nhập JWT, tự động ghi nhớ phiên đăng nhập qua `TokenManager`.
- **Tra cứu & Khám phá cơ sở:** Danh sách 10 bệnh viện thú y kèm định vị GPS, bộ lọc cơ sở trực cấp cứu 24/7, tìm kiếm theo tên/khu vực, xem chi tiết dịch vụ, bảng giá và giờ hoạt động.
- **Hồ sơ thú cưng:** Quản lý danh sách thú cưng của tôi, thêm mới / cập nhật hồ sơ chi tiết (loài, giống, giới tính, tuổi, cân nặng, ghi chú dị ứng/sức khỏe), xem lịch sử khám và xóa an toàn.
- **Quy trình Đặt lịch khám 4 bước:**
  1. *Bước 1:* Chọn dịch vụ khám/chăm sóc phù hợp.
  2. *Bước 2:* Chọn ngày và khung giờ trống thực tế theo thời gian thực.
  3. *Bước 3:* Chọn thú cưng đi khám (hoặc tạo nhanh hồ sơ mới).
  4. *Bước 4:* Xác nhận & rà soát thông tin trực quan, hỗ trợ sửa trực tiếp từng mục, nhập ghi chú triệu chứng cho bác sĩ trước khi tạo lịch.
- **Theo dõi lịch hẹn & Thông báo:** Màn hình "Lịch hẹn của tôi" theo từng trạng thái (`PENDING`, `CONFIRMED`, `COMPLETED`, `CANCELLED`, `REJECTED`, `NO_SHOW`), hủy lịch hẹn hợp lệ (tự động giải phóng khung giờ), trung tâm thông báo đồng bộ huy hiệu số lượng chưa đọc.

### 2. Phân hệ Nhân viên Phòng khám (`STAFF`)
- **Bảng làm việc ca trực (Dashboard):** Tổng quan số ca trực trong ngày, danh sách lịch hẹn mới cần xử lý (`Cần bạn xử lý`).
- **Quản lý & Phê duyệt lịch hẹn:** Tìm kiếm và lọc lịch hẹn thuộc đúng cơ sở mình phụ trách; duyệt lịch (`CONFIRMED`), từ chối lịch hẹn kèm chọn lý do (`REJECTED`), cập nhật ca khám hoàn tất (`COMPLETED`) hoặc ghi nhận khách vắng mặt (`NO_SHOW`).
- **Quản lý Khung giờ khám (Slots):** Xem danh sách khung giờ theo ngày, mở thêm khung giờ mới (tự động kiểm tra trùng giờ), bật/tắt đóng mở khung giờ trống (`AVAILABLE` ↔ `CLOSED`).

---

## 🗄️ Thiết kế Cơ sở Dữ liệu

Cơ sở dữ liệu gồm **6 bảng** chuẩn hóa bậc cao, thiết kế tối ưu cho nghiệp vụ phòng khám:

| Bảng | Chức năng chính | Ràng buộc tiêu biểu |
| :--- | :--- | :--- |
| `clinics` | 10 cơ sở phòng khám thú y tại Hà Nội | Tọa độ GPS `latitude`/`longitude`, hotline `UNIQUE` |
| `users` | Khách hàng & nhân viên phòng khám | Email & Phone `UNIQUE`, Check constraint `role IN ('CUSTOMER', 'STAFF')` |
| `pets` | Hồ sơ thú cưng thuộc chủ sở hữu | Khóa ngoại kép `uq_pets_id_owner UNIQUE (id, owner_user_id)` |
| `services` | Danh mục dịch vụ và thời lượng khám | Khóa ngoại kép `uq_services_id_clinic UNIQUE (id, clinic_id)` |
| `clinic_slots` | Khung giờ khám theo từng ngày | Ràng buộc duy nhất `(clinic_id, slot_date, start_time)` |
| `appointments` | Lịch hẹn khám và lịch sử trạng thái | Khóa ngoại toàn vẹn kép, `partial unique index` chống đặt trùng slot |

> **Bộ dữ liệu mẫu (`seed_data.sql`):** Khởi tạo sẵn 10 phòng khám thực tế tại Hà Nội, 10 tài khoản bác sĩ phụ trách, 50 khách hàng, 67 thú cưng, 6.300 khung giờ khám và 120 lịch hẹn mẫu trải dài nhiều trạng thái.

---

## 📂 Cấu trúc Repository

```text
PETCARE/
├── be/                                     # BACKEND SPRING BOOT (Java 25)
│   ├── src/main/java/com/petcare/
│   │   ├── config/                         # Cấu hình Spring Security, JWT Filter
│   │   ├── controller/                     # 7 REST Controllers (Auth, Clinic, Pet, Appt, Staff...)
│   │   ├── dto/                            # Request & Response Data Transfer Objects
│   │   ├── entity/                         # 6 JPA Entities khớp schema PostgreSQL
│   │   ├── exception/                      # GlobalExceptionHandler chuẩn hóa mã lỗi
│   │   ├── repository/                     # Spring Data JPA Repositories
│   │   ├── security/                       # JwtService, SecurityUtils
│   │   └── service/                        # Tầng nghiệp vụ xử lý giao dịch
│   ├── src/test/java/com/petcare/          # 114 test cases (Unit, MockMvc, Testcontainers)
│   ├── pom.xml                             # Cấu hình Maven dependencies
│   └── mvnw.cmd                            # Maven Wrapper
│
├── fe/                                     # FRONTEND ANDROID (Java 11, SDK 35)
│   ├── app/src/main/
│   │   ├── java/com/example/petcareui/
│   │   │   ├── data/api/                   # Retrofit 2 Interfaces & ApiClient
│   │   │   ├── data/dto/                   # Request & Response DTOs
│   │   │   ├── data/repository/            # MVVM Repositories
│   │   │   ├── ui/                         # Activities, Adapters & ViewModels
│   │   │   └── utils/                      # Constants, TokenManager, UserLocationManager
│   │   └── res/                            # Layouts XML, Drawables, Values (Warm Tactile UI)
│   ├── build.gradle.kts                    # Cấu hình Gradle build
│   └── gradlew.bat                         # Gradle Wrapper
│
├── database/                               # CƠ SỞ DỮ LIỆU
│   ├── PETCARE_PostgreSQL_5weeks.sql       # DDL Schema định nghĩa 6 bảng & indexes
│   └── seed_data.sql                       # Dữ liệu mẫu hoàn chỉnh
│
├── docker-compose.yml                      # Khởi chạy PostgreSQL 17 & pgAdmin 4 local
├── HOW_TO_RUN.md                           # Hướng dẫn chi tiết từng bước khởi chạy
├── DESIGN_SYSTEM_SPEC.md                   # Quy chuẩn thiết kế giao diện
├── plan.md                                 # Phân công & tiến độ 5 tuần
└── .env.example                            # Biến môi trường mẫu
```

---

## 🚀 Khởi chạy Hệ thống

Xem hướng dẫn đầy đủ tại tài liệu **[HOW_TO_RUN.md](HOW_TO_RUN.md)**.

### 1. Chuẩn bị Môi trường
- **Hệ điều hành:** Windows 10/11, macOS hoặc Linux.
- **JDK 25:** Đảm bảo biến môi trường `JAVA_HOME` trỏ tới JDK 25 khi chạy Backend.
- **Android Studio:** Đã cài Android SDK Platform 35 và Android Studio Ladybug / Meerkat trở lên.
- **PostgreSQL 17/18** hoặc **Docker Desktop**.

### 2. Khởi động Cơ sở Dữ liệu

```powershell
# Cách 1: Sử dụng Docker Compose (tiện lợi, tự nạp schema và seed data)
Copy-Item .env.example .env
docker compose up -d

# Cách 2: Sử dụng PostgreSQL cài sẵn trên máy (Port 5432, user: postgres, pass: postgres)
$env:PGPASSWORD = "postgres"
psql -U postgres -d postgres -c "CREATE DATABASE pet_care ENCODING 'UTF8';"
psql -U postgres -d pet_care -f "database/PETCARE_PostgreSQL_5weeks.sql"
psql -U postgres -d pet_care -f "database/seed_data.sql"
```

### 3. Chạy Kiểm thử & Khởi động Backend

```powershell
cd be
# Thiết lập biến môi trường trỏ JDK 25 (nếu máy có nhiều phiên bản JDK)
$env:JAVA_HOME = "C:\Program Files\Java\jdk-25.0.5"

# Chạy kiểm thử tự động
.\mvnw.cmd test

# Khởi chạy Backend API (Cổng 8080)
.\mvnw.cmd spring-boot:run
```

Kiểm tra API hoạt động: Truy cập `http://localhost:8080/api/v1/clinics` trên trình duyệt.

### 4. Biên dịch & Mở Ứng dụng Android

1. Mở **Android Studio** -> Chọn **Open** -> Chọn thư mục **`fe`**.
2. Đợi Gradle Sync hoàn tất.
3. Chạy lệnh build kiểm thử:
   ```powershell
   cd fe
   .\gradlew.bat testDebugUnitTest assembleDebug
   ```
4. Chọn thiết bị ảo (Emulator) hoặc máy thật và nhấn **Run 'app'** (`Shift + F10`):
   - **Máy ảo (Emulator):** Tự động kết nối Backend qua `http://10.0.2.2:8080/api/v1/`.
   - **Máy thật cắm cáp USB:** Chạy `adb reverse tcp:8080 tcp:8080` để chuyển tiếp cổng.

---

## 🔑 Tài khoản Đăng nhập Mẫu

Mật khẩu dùng chung cho toàn bộ tài khoản mẫu: **`Password123`**

| Vai trò | Tài khoản Email | Mật khẩu | Phạm vi / Ghi chú |
| :--- | :--- | :--- | :--- |
| **Khách hàng** | `customer@petcare.com` | `Password123` | Có sẵn thú cưng (Mochi, Miu Miu) & nhiều lịch hẹn mẫu |
| **Khách hàng (khác)** | `customer2@petcare.com` ... `customer50@petcare.com` | `Password123` | 50 tài khoản khách hàng độc lập |
| **Bác sĩ / Nhân viên** | `staff1@petcare.com` | `Password123` | Quản lý BV Thú y Tropicpet Cầu Giấy |
| **Bác sĩ / Nhân viên** | `staff2@petcare.com` | `Password123` | Quản lý BV Thú y Solpet Hồ Tùng Mậu |
| **Bác sĩ (cơ sở 3 - 10)**| `staff3@petcare.com` ... `staff10@petcare.com` | `Password123` | Quản trị viên trực tiếp tại các cơ sở 3 đến 10 |

---

## 👥 Thành viên Thực hiện & Phân công

Dự án được xây dựng bởi **Nhóm 08** — Học phần *Phát triển ứng dụng trên thiết bị di động*:

| STT | Họ và tên | Mã sinh viên | Vai trò & Nhiệm vụ chính |
| :---: | :--- | :---: | :--- |
| 1 | **Vũ Tiến Khang** | `2023606796` | **Trưởng nhóm** — Quản trị dự án, thiết kế kiến trúc hệ thống, module Phòng khám, Dịch vụ & Khung giờ khám (BE + FE). |
| 2 | **Nguyễn Huy Hoàng** | `2023606074` | Module Xác thực, Phân quyền người dùng (JWT, Spring Security) & Quản lý hồ sơ thú cưng (BE + FE). |
| 3 | **Nguyễn Bá Mạnh** | `2023606180` | Module Vòng đời lịch hẹn (Đặt lịch, Hủy lịch, Xử lý ca khám cho Staff) & Giao diện luồng màn hình Android (BE + FE). |
| 4 | **Vũ Thành Nam** | `2023605781` | Thiết kế cơ sở dữ liệu (ERD 6 bảng, DDL SQL, Indexes), xây dựng bộ seed data & tài liệu kỹ thuật. |
| 5 | **Lại Hải Nam** | `2023601539` | Phân tích yêu cầu nghiệp vụ (Use Case, Activity Diagram), xây dựng kịch bản kiểm thử (Test Cases, Postman) & tổng hợp báo cáo. |
