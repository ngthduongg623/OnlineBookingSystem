# Online Booking System

Ứng dụng web đặt vé xem biểu diễn nghệ thuật trực tuyến theo báo cáo Project II.

## Công nghệ

- Java 21
- Spring Boot 3.x
- Spring MVC, Thymeleaf
- Spring Security
- Spring Data JPA, Hibernate
- Microsoft SQL Server
- Maven

## Chức năng chính

- Khách hàng đăng ký, đăng nhập, đổi mật khẩu.
- Xem chương trình, suất diễn và sơ đồ 200 ghế.
- Đặt vé bằng thẻ tín dụng hoặc tiền mặt giao vé giấy.
- Tự động tính giá theo hạng ghế và giảm giá suất diễn.
- Khóa ghế bằng giao dịch JPA pessimistic locking để tránh đặt trùng.
- Khách hàng xem/hủy đơn vé giấy chưa hoàn tất.
- Nhân viên giao vé xem đơn được phân công, cập nhật đã giao hoặc khách từ chối.
- Quản lý tạo suất diễn, phân công giao vé, xác nhận nộp quỹ và xem báo cáo doanh thu.

## Tài khoản mẫu

Mật khẩu chung: `Password1`

- Quản lý: `admin`
- Nhân viên giao vé: `shipper`
- Khách hàng: `customer`

## Chạy nhanh với H2

Profile mặc định là `dev`, dùng H2 file database để chạy thử ngay:

```powershell
.\mvnw.cmd spring-boot:run
```

Mở trình duyệt tại:

```text
http://localhost:8080
```

H2 console:

```text
http://localhost:8080/h2-console
JDBC URL: jdbc:h2:file:./data/obs-dev
User: sa
Password: để trống
```

## Chạy với SQL Server

Khởi động SQL Server bằng Docker:

```powershell
docker compose up -d
```

Tạo database `OBS` nếu chưa có:

```sql
IF DB_ID(N'OBS') IS NULL
BEGIN
    CREATE DATABASE OBS;
END;
GO
```

Chạy ứng dụng bằng profile SQL Server:

```powershell
$env:SPRING_PROFILES_ACTIVE="sqlserver"
$env:DB_URL="jdbc:sqlserver://localhost:11433;databaseName=OBS;encrypt=true;trustServerCertificate=true"
$env:DB_USERNAME="sa"
$env:DB_PASSWORD="Obs@123456"
.\mvnw.cmd spring-boot:run
```

Hibernate sẽ tự tạo/cập nhật bảng nhờ `spring.jpa.hibernate.ddl-auto=update`. Dữ liệu mẫu được nạp tự động khi database chưa có chương trình biểu diễn.

## Ghi chú triển khai

- Project có `mvnw.cmd` để tự tải Maven vào thư mục `.mvn`. Nếu máy đã có Maven, bạn cũng có thể dùng trực tiếp lệnh `mvn`.
- Khi đưa vào môi trường thật, nên chuyển `ddl-auto` sang `validate` hoặc dùng migration tool như Flyway/Liquibase.
- Mật khẩu người dùng được mã hóa bằng BCrypt.
