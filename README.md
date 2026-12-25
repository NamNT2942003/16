# BÀI TẬP LỚN: THIẾT KẾ HỆ THỐNG LOGGING CHUẨN PRODUCTION CHO NỀN TẢNG E-COMMERCE

- **Tác giả**: NamNT (`NamNTHE176286`)
- **GitHub Repository**: [https://github.com/NamNT2942003/16](https://github.com/NamNT2942003/16)
- **Công nghệ**: Java 21, Spring Boot 3.4.4, Logback (`springProfile`, `RollingFileAppender`, `AsyncAppender`), `logstash-logback-encoder` 8.0, SLF4J MDC, Maven

---

## 1. Kiến trúc tổng thể hệ thống Logging

```text
HTTP Request
   │
   ▼
[TraceIdFilter (OncePerRequestFilter)] ──► Gắn UUID vào MDC ("traceId") + Header X-Trace-Id
   │
   ▼
[TestLogController (/test-log)] / [OrderController (/api/orders/{id})]
   │   ├── log.info(...)
   │   ├── log.warn(...)
   │   └── throw IllegalStateException ──► [GlobalExceptionHandler] ──► log.error(..., ex)
   │
   ▼
[logback-spring.xml]
   ├── <springProfile name="dev">
   │      └── ConsoleAppender (Plaintext + Màu sắc ANSI %green/%highlight/%yellow/%cyan + traceId)
   │
   └── <springProfile name="prod">
          └── AsyncAppender (queueSize=512, discardingThreshold=0)
                 └── RollingFileAppender (logs/app.json -> logs/app-%d{yyyy-MM-dd}.%i.json, 10MB, 30 ngày)
                        └── LogstashEncoder (NDJSON 1 dòng/log + traceId + stack_trace + customFields)
```

---

## 2. Cấu trúc mã nguồn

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
    │   │   ├── TestLogController.java      # API /test-log (INFO, WARN, throw Exception)
    │   │   └── OrderController.java        # API /api/orders/{id} (Controller -> Service -> Repository)
    │   ├── exception/
    │   │   └── GlobalExceptionHandler.java # Bắt Exception giữ nguyên MDC traceId cho stack_trace
    │   ├── filter/
    │   │   └── TraceIdFilter.java          # Tự động sinh UUID gắn vào MDC("traceId")
    │   ├── interceptor/
    │   │   └── RequestInterceptor.java
    │   ├── repository/
    │   │   └── OrderRepository.java
    │   └── service/
    │       └── OrderService.java
    └── resources/
        ├── application.yml                 # Mặc định kích hoạt spring.profiles.active: prod
        ├── application-dev.yml             # Cấu hình log level DEBUG cho Dev
        ├── application-prod.yml            # Cấu hình log level INFO cho Prod
        └── logback-spring.xml              # Định nghĩa <springProfile name="dev"> & <springProfile name="prod">
```

---

## 3. Chi tiết triển khai theo từng bước yêu cầu

### Bước 1, 2 & 3: Cấu hình `src/main/resources/logback-spring.xml`
- **`<springProfile name="dev">`**: Sử dụng `ConsoleAppender` in plaintext bật màu sắc ANSI (`%green`, `%highlight`, `%magenta`, `%yellow`, `%cyan`) và hiển thị `[traceId=%X{traceId}]`.
- **`<springProfile name="prod">`**: Sử dụng `RollingFileAppender` ghi ra `logs/app.json` (cuộn theo `SizeAndTimeBasedRollingPolicy`, `maxFileSize=10MB`, `maxHistory=30`), mã hóa JSON 1 dòng bằng `LogstashEncoder` kèm metadata `<customFields>{"app_name":"ecommerce-order-service", "env":"production"}</customFields>`, được bọc bên ngoài bởi `AsyncAppender` (`queueSize=512`, `discardingThreshold=0`).

```xml
<?xml version="1.0" encoding="UTF-8"?>
<configuration>

    <!-- PROFILE DEV: Ghi ra Console dang plaintext, bat mau sac ANSI + traceId -->
    <springProfile name="dev">
        <appender name="CONSOLE" class="ch.qos.logback.core.ConsoleAppender">
            <encoder>
                <pattern>%green(%d{yyyy-MM-dd HH:mm:ss.SSS}) %highlight(%-5level) %magenta([%15.15t]) %yellow([traceId=%X{traceId:-SYSTEM}]) %cyan(%-40.40logger{36}) - %msg%n</pattern>
                <charset>UTF-8</charset>
            </encoder>
        </appender>

        <root level="INFO">
            <appender-ref ref="CONSOLE" />
        </root>
    </springProfile>

    <!-- PROFILE PROD: RollingFileAppender + LogstashEncoder (JSON) + AsyncAppender -->
    <springProfile name="prod">
        <appender name="JSON_ROLLING_FILE" class="ch.qos.logback.core.rolling.RollingFileAppender">
            <file>logs/app.json</file>
            <rollingPolicy class="ch.qos.logback.core.rolling.SizeAndTimeBasedRollingPolicy">
                <fileNamePattern>logs/app-%d{yyyy-MM-dd}.%i.json</fileNamePattern>
                <maxFileSize>10MB</maxFileSize>
                <maxHistory>30</maxHistory>
                <totalSizeCap>1GB</totalSizeCap>
            </rollingPolicy>
            <encoder class="net.logstash.logback.encoder.LogstashEncoder">
                <includeMdcKeyName>traceId</includeMdcKeyName>
                <customFields>{"app_name":"ecommerce-order-service", "env":"production"}</customFields>
            </encoder>
        </appender>

        <appender name="ASYNC_JSON_FILE" class="ch.qos.logback.classic.AsyncAppender">
            <queueSize>512</queueSize>
            <discardingThreshold>0</discardingThreshold>
            <neverBlock>false</neverBlock>
            <appender-ref ref="JSON_ROLLING_FILE" />
        </appender>

        <root level="INFO">
            <appender-ref ref="ASYNC_JSON_FILE" />
        </root>
    </springProfile>

</configuration>
```

### Bước 4: `TraceIdFilter` tự động gắn UUID vào MDC (`traceId`)
`TraceIdFilter` (`OncePerRequestFilter`, `@Order(Ordered.HIGHEST_PRECEDENCE)`) tự động lấy `X-Trace-Id` hoặc sinh mới `UUID.randomUUID()`, đặt vào `MDC.put("traceId", traceId)` trước khi xử lý request và luôn dọn sạch `MDC.remove("traceId")` trong khối `finally`.

### Bước 5: API `/test-log` (`TestLogController`)
Khi gọi `GET /test-log`, hệ thống ghi log `INFO`, `WARN` và ném `IllegalStateException` để kiểm chứng `stack_trace` gom gọn vào 1 dòng JSON duy nhất cùng mã `traceId`.

---

## 4. Hướng dẫn chạy và Kết quả kiểm chứng thực tế

### 4.1. Build dự án
```bash
mvn clean package -DskipTests
```

### 4.2. Kiểm chứng môi trường `dev` (Console màu sắc ANSI + `traceId`)
```bash
java -jar target/logging-profile-demo-0.0.1-SNAPSHOT.jar --spring.profiles.active=dev
# Gọi thử: curl http://localhost:8080/test-log
```
**Kết quả trên Console:**
```text
2026-12-25 10:20:02.279 INFO  [io-18081-exec-1] [traceId=1824c719-3751-4e87-97a5-860e54a83aec] c.example.controller.TestLogController   - [E-Commerce] INFO - Nhan yeu cau kiem tra he thong logging tai API /test-log
2026-12-25 10:20:02.280 WARN  [io-18081-exec-1] [traceId=1824c719-3751-4e87-97a5-860e54a83aec] c.example.controller.TestLogController   - [E-Commerce] WARN - Canh bao: Ton kho san pham SKU-9981 sap cham nguong toi thieu!
2026-12-25 10:20:02.281 ERROR [io-18081-exec-1] [traceId=1824c719-3751-4e87-97a5-860e54a83aec] c.e.exception.GlobalExceptionHandler     - [E-Commerce] ERROR - Unhandled exception tai endpoint [/test-log]: Loi nghiep vu gia lap khi xu ly thanh toan don hang tai /test-log!
java.lang.IllegalStateException: Loi nghiep vu gia lap khi xu ly thanh toan don hang tai /test-log!
	at com.example.controller.TestLogController.testLog(TestLogController.java:17)
	...
```

### 4.3. Kiểm chứng môi trường `prod` (Mặc định trong `application.yml` -> Async Rolling JSON `logs/app.json`)
```bash
java -jar target/logging-profile-demo-0.0.1-SNAPSHOT.jar
# Gọi thử: curl http://localhost:8080/test-log
```
**Kết quả sinh ra trong `logs/app.json` (Mỗi bản ghi là 1 dòng JSON hợp lệ duy nhất):**
```json
{"@timestamp":"2026-12-25T10:19:40.6997555+07:00","@version":"1","message":"[E-Commerce] INFO - Nhan yeu cau kiem tra he thong logging tai API /test-log","logger_name":"com.example.controller.TestLogController","thread_name":"http-nio-18080-exec-4","level":"INFO","level_value":20000,"traceId":"f3d5c6ff-d02b-4976-97bf-7971f1fd66ae","app_name":"ecommerce-order-service","env":"production"}
{"@timestamp":"2026-12-25T10:19:40.6997555+07:00","@version":"1","message":"[E-Commerce] WARN - Canh bao: Ton kho san pham SKU-9981 sap cham nguong toi thieu!","logger_name":"com.example.controller.TestLogController","thread_name":"http-nio-18080-exec-4","level":"WARN","level_value":30000,"traceId":"f3d5c6ff-d02b-4976-97bf-7971f1fd66ae","app_name":"ecommerce-order-service","env":"production"}
{"@timestamp":"2026-12-25T10:19:40.701445+07:00","@version":"1","message":"[E-Commerce] ERROR - Unhandled exception tai endpoint [/test-log]: Loi nghiep vu gia lap khi xu ly thanh toan don hang tai /test-log!","logger_name":"com.example.exception.GlobalExceptionHandler","thread_name":"http-nio-18080-exec-4","level":"ERROR","level_value":40000,"stack_trace":"java.lang.IllegalStateException: Loi nghiep vu gia lap khi xu ly thanh toan don hang tai /test-log!\r\n\tat com.example.controller.TestLogController.testLog(TestLogController.java:17)\r\n...","traceId":"f3d5c6ff-d02b-4976-97bf-7971f1fd66ae","app_name":"ecommerce-order-service","env":"production"}
```
