# Hệ thống chấm công (HeThongChamCong)

Ứng dụng quản lý chấm công nội bộ: NFC/khuôn mặt, nghỉ phép, tăng ca, bảng lương — backend **Spring Boot**, giao diện web tĩnh trong `src/main/resources/static/`.

## Yêu cầu

- **JDK** (theo `build.gradle`, dự án dùng Java 25 toolchain)
- **MySQL** (mặc định database `attendance_db`)
- **Gradle** (đã kèm wrapper: `gradlew`)

## Cấu hình

Chỉnh `src/main/resources/application.properties`:

- `spring.datasource.url`, `username`, `password`
- `app.security.jwt.secret` (production: dùng biến môi trường)

Không commit file `.env` (đã có trong `.gitignore`).

## Chạy local

```bash
./gradlew bootRun
```

Mặc định: `http://localhost:8080` — mở `app.html` hoặc `index.html` tùy luồng bạn dùng.

## Repository

Remote gợi ý: [https://github.com/HuuDung134/HeThongChamCong.git](https://github.com/HuuDung134/HeThongChamCong.git)
