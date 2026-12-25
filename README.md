# HỆ THỐNG QUẢN LÝ LOGGING CHUYÊN SÂU VỚI SPRING BOOT & LOGBACK (BÀI TẬP 1 -> 6)

- **Tác giả**: NamNT (`NamNTHE176286`)
- **Repository**: [https://github.com/NamNT2942003/16](https://github.com/NamNT2942003/16)
- **Công nghệ**: Java 21, Spring Boot 3.4.4, Logback, Logstash Logback Encoder 8.0, Spring Profiles, SLF4J MDC, Maven

---

## Cấu trúc thư mục dự án

```text
├── .github/workflows/ci.yml
├── Dockerfile
├── pom.xml
└── src/main/
    ├── java/com/example/
    │   ├── LoggingDemoApplication.java
    │   ├── config/
    │   │   └── WebConfig.java
    │   ├── controller/
    │   │   └── OrderController.java
    │   ├── interceptor/
    │   │   └── RequestInterceptor.java
    │   ├── repository/
    │   │   └── OrderRepository.java
    │   └── service/
    │       └── OrderService.java
    └── resources/
        ├── application.yml
        ├── application-dev.yml
        ├── application-prod.yml
        └── logback-spring.xml
```

---

## Bài tập 1: Cấu hình Log Level phân biệt môi trường (`dev` vs `prod`)

- **`src/main/resources/application.yml`**: Loại bỏ cấu hình `logging.level` fix cứng, chỉ chứa cấu hình chung (`server.port: 8084`, `spring.application.name`).
- **`src/main/resources/application-dev.yml`**: Cấu hình `logging.level.root: DEBUG` cho môi trường Dev.
- **`src/main/resources/application-prod.yml`**: Giới hạn `root: INFO` và `com.example: INFO` cho môi trường Production, ngăn chặn log `DEBUG`/`TRACE` gây tràn ổ cứng.
- **Lệnh chạy kiểm chứng với profile `prod`**:
  ```bash
  mvn clean package -DskipTests
  java -jar target/logging-profile-demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=prod
  ```

---

## Bài tập 2: Ghi Log ra file cuộn (`RollingFileAppender`)

Thay thế `FileAppender` đơn lẻ bằng `RollingFileAppender` kết hợp `SizeAndTimeBasedRollingPolicy` trong `logback-spring.xml`:
- File log hiện hành: `logs/app.log`
- Mẫu cắt file (`fileNamePattern`): `logs/app-%d{yyyy-MM-dd}.%i.log` (`app-2026-12-25.0.log`, `app-2026-12-25.1.log`, ...)
- Giới hạn dung lượng mỗi file (`maxFileSize`): `10MB`
- Thời gian lưu trữ tối đa (`maxHistory`): `30` ngày

---

## Bài tập 3: Ghi Log định dạng JSON (`LogstashEncoder`)

- Bổ sung thư viện `net.logstash.logback:logstash-logback-encoder:8.0` vào `pom.xml`.
- Thay thế pattern text bằng `net.logstash.logback.encoder.LogstashEncoder` để xuất chuẩn NDJSON (mỗi bản ghi JSON nằm trọn trên **1 dòng duy nhất**), tự động gom toàn bộ stack trace nhiều dòng của Exception vào trường `"stack_trace"`.
- Endpoint kiểm thử Exception: `GET /api/orders/test-error` (chủ động gây lỗi `ArithmeticException: / by zero`).

---

## Bài tập 4: Thêm Metadata Custom vào Log JSON (`customFields`)

Bổ sung thẻ `<customFields>` bên trong `LogstashEncoder` để phục vụ tìm kiếm/lọc tập trung trên Kibana theo ngữ cảnh dịch vụ và môi trường:
```xml
<encoder class="net.logstash.logback.encoder.LogstashEncoder">
    <customFields>{"app_name":"order-service", "env":"production"}</customFields>
</encoder>
```

---

## Bài tập 5: Áp dụng MDC `traceId` xuyên suốt luồng HTTP Request

- **`RequestInterceptor`**: Sinh mã `UUID` tại `preHandle` -> đưa vào `MDC.put("traceId", uuid)` (kèm response header `X-Trace-Id`) và giải phóng bằng `MDC.remove("traceId")` tại `afterCompletion` để tránh rò rỉ dữ liệu trong Thread Pool của Tomcat.
- **`WebConfig`**: Đăng ký `RequestInterceptor` vào `WebMvcConfigurer`.
- **Console Pattern**: `%d [%thread] %level [%X{traceId}] - %msg%n`.
- **Kết quả kiểm chứng thực tế khi gọi `GET /api/orders/ORD-2026` và `GET /api/orders/ORD-9999`**:
  ```text
  2026-12-25 09:55:15,681 [http-nio-8084-exec-1] INFO [e1f9dfc6-982c-4698-9e4a-5ae7ab925065] - [Controller] Nhan HTTP GET /api/orders/ORD-2026
  2026-12-25 09:55:15,682 [http-nio-8084-exec-1] INFO [e1f9dfc6-982c-4698-9e4a-5ae7ab925065] - [Service] Bat dau xu ly nghiep vu kiem tra don hang orderId=ORD-2026
  2026-12-25 09:55:15,682 [http-nio-8084-exec-1] INFO [e1f9dfc6-982c-4698-9e4a-5ae7ab925065] - [Repository] Truy van thanh cong du lieu don hang orderId=ORD-2026 tu Database
  2026-12-25 09:55:15,682 [http-nio-8084-exec-1] INFO [e1f9dfc6-982c-4698-9e4a-5ae7ab925065] - [Service] Hoan tat xu ly nghiep vu cho don hang orderId=ORD-2026
  2026-12-25 09:55:15,682 [http-nio-8084-exec-1] INFO [e1f9dfc6-982c-4698-9e4a-5ae7ab925065] - [Controller] Tra ket qua thanh cong cho don hang ORD-2026
  ```
  *(Lưu ý: Dòng `log.debug` trong `OrderRepository` đã tự động bị lược bỏ khi chạy profile `prod`).*

---

## Bài tập 6: Tối ưu hiệu suất bằng `AsyncAppender`

Bọc `FILE` appender bên trong `ch.qos.logback.classic.AsyncAppender` (`ASYNC_FILE`) để tách tiến trình Disk I/O khỏi luồng xử lý HTTP chính:
- `queueSize`: `512`
- `discardingThreshold`: `0` (bảo toàn 100% log, không vứt bỏ log `TRACE`/`DEBUG`/`INFO` khi hàng đợi đầy trên 80%)
- `<root level="INFO">` tham chiếu tới `ASYNC_FILE` thay vì trỏ trực tiếp vào `FILE`.

### Toàn bộ cấu hình `src/main/resources/logback-spring.xml` hoàn chỉnh
```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>

    <!-- Bai tap 5: Console hien thi pattern co [%X{traceId}] -->
    <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
        <encoder>
            <pattern>%d [%thread] %level [%X{traceId}] - %msg%n</pattern>
        </encoder>
    </appender>

    <!-- Bai tap 2 + 3 + 4: RollingFile (10MB, 30 ngay) + JSON LogstashEncoder + Custom Fields -->
    <appender name="FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
        <file>logs/app.log</file>
        <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
            <fileNamePattern>logs/app-%d{yyyy-MM-dd}.%i.log</fileNamePattern>
            <maxFileSize>10MB</maxFileSize>
            <maxHistory>30</maxHistory>
        </rollingPolicy>
        <encoder class="net.logstash.logback.encoder.LogstashEncoder">
            <customFields>{"app_name":"order-service", "env":"production"}</customFields>
        </encoder>
    </appender>

    <!-- Bai tap 6: Boc FILE vao AsyncAppender (queueSize=512, discardingThreshold=0) -->
    <appender name="ASYNC_FILE" class="ch.qos.logback.classic.AsyncAppender">
        <queueSize>512</queueSize>
        <discardingThreshold>0</discardingThreshold>
        <appender-ref ref="FILE" />
    </appender>

    <root level="INFO">
        <appender-ref ref="CONSOLE" />
        <appender-ref ref="ASYNC_FILE" />
    </root>

</configuration>
```

### Kết quả thực tế trong `logs/app.log` (JSON 1 dòng + `stack_trace` + `customFields` + `traceId`)
```json
{"@timestamp":"2026-12-25T09:55:15.6819543+07:00","@version":"1","message":"[Controller] Nhan HTTP GET /api/orders/ORD-2026","logger_name":"com.example.controller.OrderController","thread_name":"http-nio-8084-exec-1","level":"INFO","level_value":20000,"traceId":"e1f9dfc6-982c-4698-9e4a-5ae7ab925065","app_name":"order-service","env":"production"}
{"@timestamp":"2026-12-25T09:55:15.8352395+07:00","@version":"1","message":"[Controller] Phat sinh Exception nghiem trong khi tinh toan thanh toan don hang!","logger_name":"com.example.controller.OrderController","thread_name":"http-nio-8084-exec-3","level":"ERROR","level_value":40000,"stack_trace":"java.lang.ArithmeticException: / by zero\r\n\tat com.example.controller.OrderController.triggerException(OrderController.java:38)\r\n...","traceId":"ff6370d5-84cd-4304-90ae-6c7b26600aec","app_name":"order-service","env":"production"}
```
