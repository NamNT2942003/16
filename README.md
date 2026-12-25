# BÀI TẬP THỰC HÀNH LOGGING VỚI SPRING BOOT & LOGBACK

- **Tác giả**: NamNT (`NamNTHE176286`)
- **Repository**: [https://github.com/NamNT2942003/16](https://github.com/NamNT2942003/16)
- **Công nghệ**: Java 21, Spring Boot 3.4.4, Logback, Spring Profiles, Maven

---

## Cấu trúc thư mục dự án

```text
├── .github/workflows/ci.yml
├── Dockerfile
├── pom.xml
└── src/main/
    ├── java/com/example/
    │   └── LoggingDemoApplication.java
    └── resources/
        ├── application.yml
        ├── application-dev.yml
        ├── application-prod.yml
        └── logback-spring.xml
```

---

## Bài tập 1: Cấu hình Log Level phân biệt môi trường (`dev` vs `prod`)

### 1. Vấn đề nghiệp vụ
Cấu hình cứng `root: DEBUG` và `com.example: TRACE` trong `application.yml` dùng chung khiến môi trường Production sinh hơn 10GB log/ngày, gây nguy cơ đầy ổ cứng và downtime.

### 2. Giải pháp triển khai
- **`src/main/resources/application.yml`**: Loại bỏ hoàn toàn cấu hình `logging.level` fix cứng, chỉ giữ cấu hình chung của ứng dụng (`server.port`, `spring.application.name`).
- **`src/main/resources/application-dev.yml`**: Cấu hình chi tiết cho môi trường phát triển:
  ```yaml
  logging:
    level:
      root: DEBUG
  ```
- **`src/main/resources/application-prod.yml`**: Giới hạn mức log an toàn cho môi trường Production:
  ```yaml
  logging:
    level:
      root: INFO
      com.example: INFO
  ```

### 3. Lệnh chạy kiểm chứng với profile `prod`
```bash
mvn clean package -DskipTests
java -jar target/logging-profile-demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
```
*(Hoặc dùng Maven plugin: `mvn spring-boot:run -Dspring-boot.run.profiles=prod`)*

### 4. Kết quả thực tế trên Console & File Log (`prod`)
Chỉ các log từ mức `INFO` trở lên (`INFO`, `WARN`, `ERROR`) được xuất ra; toàn bộ log `DEBUG` và `TRACE` đều bị chặn:
```text
2026-12-25 09:49:04 [main] INFO  com.example.LoggingDemoApplication - Starting LoggingDemoApplication v0.0.1-SNAPSHOT using Java 21.0.10
2026-12-25 09:49:04 [main] INFO  com.example.LoggingDemoApplication - The following 1 profile is active: "prod"
2026-12-25 09:49:05 [main] INFO  o.s.b.w.e.tomcat.TomcatWebServer - Tomcat started on port 8084 (http) with context path '/'
2026-12-25 09:49:05 [main] INFO  com.example.LoggingDemoApplication - Started LoggingDemoApplication in 1.726 seconds (process running for 2.074)
2026-12-25 09:49:05 [main] INFO  com.example.LoggingDemoApplication - [com.example] INFO log  - Ung dung hoat dong binh thuong
2026-12-25 09:49:05 [main] WARN  com.example.LoggingDemoApplication - [com.example] WARN log  - Canh bao nhe
2026-12-25 09:49:05 [main] ERROR com.example.LoggingDemoApplication - [com.example] ERROR log - Loi nghiep vu mau
```

---

## Bài tập 2: Ghi Log ra file cuộn (`RollingFileAppender`)

### 1. Vấn đề nghiệp vụ
Sử dụng `ch.qos.logback.core.FileAppender` ghi dồn toàn bộ log vào một file `logs/app.log` duy nhất khiến file phình lên tới 50GB sau một tháng, không thể mở đọc hoặc tra cứu sự cố.

### 2. Giải pháp triển khai (`src/main/resources/logback-spring.xml`)
- Chuyển từ `FileAppender` sang `ch.qos.logback.core.rolling.RollingFileAppender`.
- Cấu hình `SizeAndTimeBasedRollingPolicy`:
  - `fileNamePattern`: `logs/app-%d{yyyy-MM-dd}.%i.log` -> Tự động cắt file theo ngày và theo chỉ số `%i` (`app-2026-12-25.0.log`, `app-2026-12-25.1.log`, ...) khi vượt dung lượng.
  - `maxFileSize`: `10MB` -> Giới hạn tối đa 10MB cho mỗi file log.
  - `maxHistory`: `30` -> Tự động dọn dẹp các file log cũ quá 30 ngày.

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>

    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/app.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/app-%d{yyyy-MM-dd}.%i.log</fileNamePattern>
            <maxFileSize>10MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
        <encoder>
            <pattern>%d{yyyy-MM-dd HH:mm:ss} [%thread] %-5level %logger{36} - %msg%n</pattern>
        </encoder>
    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE" />
        <appender-ref ref="FILE" />
    </root>

</configuration>
```
