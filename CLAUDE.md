# CLAUDE.md — TravelHub

Rule ngắn, khẳng định.

Xuống dòng chỉ khi nội dung vượt 120 ký tự, không bẻ sớm hơn. Khi bẻ: nhồi chữ tới gần hết 120 ký tự trước khi xuống
dòng tiếp theo (greedy wrap), dòng tiếp nối indent 2 space. Sau mỗi lần sửa, đo lại độ dài dòng thật bằng script đọc từ
file (không đoán bằng mắt/bằng tay) trước khi coi là xong — không tự nhận đã đúng khi chưa chạy check thật.

## 1. Verify trước khi khẳng định

- Không viết version từ trí nhớ — luôn WebSearch version hiện tại trước khi ghi vào code/config.
- Bị chỉ ra 1 lỗi version/best-practice → rà lại toàn bộ file/plan liên quan, không chỉ vá đúng chỗ đó.
- Không rõ quyết định thiết kế → hỏi AskUserQuestion, không đoán.
- Đoán sai cùng 1 câu hỏi 2 lần → dừng code, hỏi dứt điểm 1 lần, không đoán lần 3.

## 2. Version đã khoá

- Terraform CLI `>= 1.15.0`. AWS provider `~> 6.0`.
- `aws_ami` với `most_recent = true` bắt buộc có `owners` hoặc filter theo id.
- Java `25`. Spring Boot `4.1.0`. Spring Security `7.1.0`.
- Database: PostgreSQL 18 trên RDS. Không dùng MySQL.
- Password hashing: Argon2id (`Argon2PasswordEncoder.defaultsForSpringSecurity_v5_8()`). Không dùng BCrypt.
- JWT: khai báo trực tiếp `com.nimbusds:nimbus-jose-jwt` (không có sẵn nếu không dùng `oauth2-resource-server`).
- Flyway: dùng `spring-boot-starter-flyway` (Boot 4.x), không dùng `flyway-core` trực tiếp.
- Flyway + Postgres: thêm cả `flyway-database-postgresql`, thiếu là lỗi runtime.
- Spring Cloud AWS: BOM `io.awspring.cloud:spring-cloud-aws:3.3.0` — khác groupId `org.springframework.cloud`.
- `org.springframework.cloud` chỉ dùng cho Spring Cloud Function ở Lambda Phase 4.
- MapStruct `1.6.3` + `lombok-mapstruct-binding:0.2.0`.
- Thứ tự `annotationProcessorPaths`: `mapstruct-processor` → `lombok` → `lombok-mapstruct-binding`.
- OpenAPI: `springdoc-openapi-starter-webmvc-ui:3.1.0`.

## 3. Package backend — bắt buộc đủ cấu trúc sau, mỗi feature giống nhau 100%

```
com.travelhub.backend/
├── common/                  # shared kernel, không chứa logic riêng của feature nào
│   ├── config/               # @ConfigurationProperties, bean cấu hình (OpenAPI, AWS client...)
│   ├── security/             # SecurityConfig, JwtService, JwtAuthenticationFilter, AuthPrincipal
│   ├── exception/            # ApiException hierarchy + GlobalExceptionHandler (ProblemDetail)
│   └── util/                 # pure helper, không phụ thuộc Spring (ví dụ SlugUtil)
├── <feature>/                # user, tour, booking, payment, cart
│   ├── domain/                # JPA entity + enum — gọi là domain/, không gọi là entity/
│   ├── dto/
│   │   ├── request/           # *Request record — input, có validation annotation
│   │   └── response/          # *Response record — output
│   ├── repository/            # Spring Data JPA interface
│   ├── mapper/                # MapStruct @Mapper interface
│   ├── service/                # interface — khai báo method, KHÔNG chứa logic
│   │   └── impl/               # *ServiceImpl — @Service, chứa logic thật
│   └── controller/             # @RestController
└── BackendApplication.java
```

Không có file nằm phẳng ở root feature — kể cả chỉ 1 file. `service/` luôn là interface, implementation nằm
trong `service/impl/`, đặt tên `<Feature>ServiceImpl`.

## 4. Coding convention

- DI: constructor injection qua `@RequiredArgsConstructor`, field `private final`.
- Không dùng field injection (`@Autowired` trên field) hay `@AllArgsConstructor` cho DI.
- Entity: `@Getter`/`@Setter`. Không dùng `@Data` (vỡ lazy-loading/equals khi có quan hệ).
- Mapping entity↔DTO: MapStruct interface. Không viết mapper tay.
- Error handling: `ProblemDetail` (RFC 9457) qua `@RestControllerAdvice extends ResponseEntityExceptionHandler`.
- Không tự viết DTO lỗi riêng (`ApiError{...}`).
- Counter có tranh chấp (`available_slots`): 1 câu UPDATE atomic có điều kiện, check row ảnh hưởng.
- Không đọc-rồi-save cho counter tranh chấp thật. Không dùng `@Version`/pessimistic lock trừ khi có lý do khác.
- Endpoint thanh toán: header `Idempotency-Key` + bảng riêng có unique constraint theo user.
- Refresh token: random string, chỉ lưu hash SHA-256, rotate khi dùng.
- JWT filter: bắt buộc try/catch khi parse token — filter chạy trước `ExceptionTranslationFilter`, ném lỗi thô sẽ ra 500
  thay vì 401.

## 5. Comment (STRICT)

- Comment code (Javadoc + `//`) viết bằng tiếng Anh, không viết tiếng Việt — áp dụng cả code cũ (dịch lại).
- Mọi method (trừ accessor do Lombok sinh) có Javadoc 1 câu nói WHAT (không nói WHY), rồi 1 dòng Javadoc trống, rồi
  `@param` từng tham số (và `@return` khi không hiển nhiên):
  ```java
  /**
   * Changes a booking's status, enforcing the allowed lifecycle transitions.
   *
   * @param id booking id
   * @param target the desired status
   * @return the updated booking
   */
  ```
- Câu WHAT nằm nguyên 1 dòng — chỉ xuống dòng nếu vượt 120 ký tự, không xuống dòng khi vẫn còn chỗ chứa.
- Luôn giữ dòng trống ngăn câu WHAT với block `@param`/`@return`/`@throws`.
- Giải thích WHY chỉ khi logic thật sự không hiển nhiên hoặc dài, viết `//` bên trong method — đúng 1 dòng duy nhất,
  không bao giờ bẻ thành 2 dòng `//` trở lên.
- Không document accessor do Lombok sinh. Không lặp lại điều đã hiển nhiên.
- Áp dụng cho cả code đã viết (`user`, `tour`) và code sẽ viết (`booking`, `payment`, `cart`).

## 6. Cấu trúc project

```
aws-saa-travelhub/
├── README.md, ROADMAP.md, SETUP.md, CLAUDE.md
├── docs/                    # architecture.svg
├── backend/                 # Spring Boot REST API — Phase 2 (chi tiết package: mục 3)
├── frontend/                # React/Vite — deploy S3/CloudFront Phase 5
└── terraform/
    ├── phase0-guardrails/    # Budgets alarm — apply 1 lần, giữ mãi
    ├── phase1-networking/    # VPC, subnet, NAT instance
    ├── phase2-compute/       # ALB, ASG, EC2
    ├── phase3-data/          # RDS Postgres, DynamoDB
    ├── phase4-decoupling/    # SQS, SNS, Lambda (Spring Boot + SnapStart), SES
    ├── phase5-edge/          # S3, CloudFront, Route 53
    ├── phase6-security/      # IAM ABAC, KMS, Secrets Manager, WAF
    ├── phase7-observability/ # CloudWatch, CloudTrail, X-Ray
    └── phase8-dr/            # AWS Backup, Route 53 failover
```

## 7. Terraform

- Mỗi phase: 1 root module độc lập, tự init/plan/apply/destroy.
- Tham chiếu chéo phase qua `data` lookup theo tag/tên. Không dùng remote state.
- Biến `enable_*` để bật/tắt phụ thuộc phase khác an toàn.
- Né NAT Gateway, Aurora trừ khi có lý do khác. Apply/destroy theo buổi, không giữ chạy.

## 8. Tài liệu đi kèm

- `README.md` mỗi phase/module: cái gì, tại sao, cách chạy, bài tập.
- `RISK.md` khi cần: rủi ro đã biết + cách sửa.
- Diagram: SVG, màu theo category AWS Architecture Icons.
