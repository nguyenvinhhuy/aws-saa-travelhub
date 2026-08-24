# TravelHub Backend

REST API (Spring Boot 4.1.0, Java 25) — chạy trên EC2/ASG dựng ở
[terraform/phase2-compute](../terraform/phase2-compute), kết nối RDS PostgreSQL + DynamoDB ở
[terraform/phase3-data](../terraform/phase3-data).

Module: `user` (JWT auth), `tour`, `booking`, `payment` (giả lập, có Idempotency-Key), `cart` (DynamoDB). Xem quy ước
package/coding convention trong [CLAUDE.md](../CLAUDE.md).

## Build

Không cần cài Maven lên máy — dùng image Maven chính thức, mount thẳng source + cache `.m2` sẵn có:

```bash
docker run --rm \
  -v "$(pwd):/app" \
  -v "$HOME/.m2:/root/.m2" \
  -w /app \
  maven:3.9.16-eclipse-temurin-25 \
  mvn clean package
```

Jar build ra ở `target/backend-1.0.0.jar`. Nếu máy đã có Maven + JDK 25 thật thì chạy thẳng `mvn clean package` cũng
được, không cần Docker.

Chạy test: `mvn test` (hoặc qua Docker như trên). Unit test (JUnit 5 + Mockito) cho service layer + mapper của cả 5
module — repository/service phụ thuộc đều mock, không cần DB thật. Workflow `CI` (`.github/workflows/ci.yml`) chạy test
này trên mọi push/PR vào `main`; `CD` (`.github/workflows/cd.yml`) chỉ deploy nếu `CI` pass.

## Chạy local

Cần Postgres 18 + set các biến môi trường sau (không có default an toàn cho secret):

| Biến              | Bắt buộc | Mặc định             | Ghi chú                                    |
|-------------------|----------|----------------------|---------------------------------------------|
| `JWT_SECRET`      | có       | —                    | key HMAC ký JWT, base64                    |
| `RDS_SECRET_ARN`  | có*      | —                    | ARN secret Secrets Manager (RDS-managed)   |
| `SERVER_PORT`     | không    | `8080`                |                                             |
| `AWS_REGION`      | không    | `ap-southeast-1`      |                                             |
| `DYNAMODB_TABLE_NAME` | không | `travelhub-sessions` |                                          |

\* `RDS_SECRET_ARN` dùng cơ chế `spring.config.import: aws-secretsmanager:...` để tự fetch host/port/username/password —
chạy local không có AWS thật thì phải tự set `spring.datasource.url/username/password` qua profile riêng
(`application-local.yaml`, chưa có sẵn) thay vì set biến này.

```bash
JWT_SECRET=<base64-random> \
RDS_SECRET_ARN=<arn-thật-từ-output-phase3> \
java -jar target/backend-1.0.0.jar
```

## CI/CD — GitHub Actions + AWS CodeDeploy

Tách 2 workflow, `CD` chỉ chạy khi `CI` pass (`workflow_run`, không phải `needs:` vì khác file):

- **`ci.yml`**: chạy trên mọi push/PR vào `main` (đổi gì trong `backend/**`) — build + `mvn clean verify` (toàn bộ unit
  test), build jar và upload làm artifact.
- **`cd.yml`**: trigger sau khi `ci.yml` hoàn tất — chỉ deploy nếu CI **pass** + chạy trên đúng **branch `main`** + do
  **push thật** (không phải PR hay chạy thủ công từ nhánh khác). Tải lại đúng jar CI đã build (không build lại lần 2) →
  đóng gói cùng `appspec.yml` + `scripts/` → upload S3 → trigger CodeDeploy → **chờ deploy xong thật** (`aws deploy wait
  deployment-successful`, không chỉ submit rồi báo xanh ngay) → smoke test qua ALB DNS thật (không chỉ localhost trên
  instance).

Job `deploy` khai `environment: production` (không có required reviewer — solo project) + `concurrency` (2 push liên
tiếp sẽ xếp hàng, không chạy chồng lên nhau).

Auth bằng GitHub OIDC (`aws_iam_openid_connect_provider` + `github_actions_deploy` role ở
`phase2-compute/codedeploy.tf`) — không dùng access key dài hạn. Trust policy giới hạn theo **environment**
(`repo:<repo>:environment:production`) — GitHub chỉ gắn claim này khi job thật sự khai `environment: production`, nên
chỉ `cd.yml` mới lấy được quyền, `ci.yml`/PR không bao giờ assume được role deploy.

CodeDeploy rollback tự động khi: (a) hook `validate_service.sh` fail, hoặc (b) CloudWatch alarm thật kích hoạt
(`target-unhealthy`, `alb-5xx` — bắt được cả trường hợp app start được nhưng traffic thật đang lỗi cao, không chỉ dựa
exit code script).

Actions bên thứ 3 (`checkout`, `setup-java`, `configure-aws-credentials`, `upload/download-artifact`) đều pin bằng full
commit SHA (kèm comment version) thay vì tag — tránh rủi ro supply-chain nếu tag bị trỏ lại sang commit khác. Dependency
(Maven + GitHub Actions) được Dependabot quét hàng tuần (`.github/dependabot.yml`).

**Setup 1 lần** (sau khi `terraform apply` phase2-compute với `github_repo` đã set đúng repo thật):

1. Lấy 2 output: `terraform output deploy_artifacts_bucket` và `terraform output github_actions_deploy_role_arn`.
2. Vào GitHub repo → Settings → Environments → tạo environment tên **`production`** (không cần thêm reviewer/protection
   rule nào).
3. Trong environment `production` vừa tạo → thêm 2 **Variables**: `DEPLOY_ARTIFACTS_BUCKET` và `DEPLOY_ROLE_ARN` với giá
   trị lấy ở bước 1 (không phải secret, chỉ là ARN + tên bucket).
4. `JWT_SECRET` + `RDS_SECRET_ARN` set 1 lần trên từng EC2 instance qua SSM (bước 2 ở mục thủ công bên dưới) — CI/CD chỉ
   deploy code, không đụng tới secret runtime.

Từ lần deploy sau: chỉ cần push code, workflow tự lo hết. Xem tiến trình ở tab Actions, hoặc `aws deploy get-deployment
--deployment-id <id>`.

## Deploy thủ công qua S3 + SSM (fallback / lần đầu setup secret)

Terraform (`phase2-compute/launch_template.tf`) đã cài sẵn Java 25 Corretto và tạo systemd service `travelhub-backend`
lúc launch, nhưng service chưa có jar để chạy — deploy là bước tách riêng, làm lại mỗi lần có code mới:

**1. Build và upload jar lên S3** (bucket tự chọn, tạo trước nếu chưa có):

```bash
mvn clean package -DskipTests
aws s3 cp target/backend-1.0.0.jar s3://<your-deploy-bucket>/backend.jar
```

**2. Tạo file env chứa secret** (không đi qua Terraform/user_data, set trực tiếp trên từng instance qua SSM):

```bash
INSTANCE_IDS=$(aws autoscaling describe-auto-scaling-groups \
  --auto-scaling-group-names travelhub-asg \
  --query "AutoScalingGroups[0].Instances[].InstanceId" --output text)

aws ssm send-command \
  --instance-ids $INSTANCE_IDS \
  --document-name "AWS-RunShellScript" \
  --parameters commands='[
    "aws s3 cp s3://<your-deploy-bucket>/backend.jar /opt/travelhub/backend.jar",
    "cat > /etc/travelhub-backend.env <<ENV\nJWT_SECRET=<base64-random>\nRDS_SECRET_ARN=<arn-thật-từ-output-phase3>\nENV",
    "systemctl restart travelhub-backend"
  ]'
```

Thay `<your-deploy-bucket>`, `<base64-random>`, `<arn-thật-từ-output-phase3>` (lấy từ `terraform output
rds_master_secret_arn` ở `phase3-data`) bằng giá trị thật. `JWT_SECRET`/`RDS_SECRET_ARN` chỉ set 1 lần trên
`/etc/travelhub-backend.env`, các lần deploy sau chỉ cần copy jar mới + `systemctl restart` — không cần gửi lại secret.

**3. Kiểm tra:**

```bash
aws ssm send-command \
  --instance-ids $INSTANCE_IDS \
  --document-name "AWS-RunShellScript" \
  --parameters commands='["systemctl status travelhub-backend", "curl -s localhost:8080/actuator/health"]'
```

## API docs — Swagger UI

Sau khi app chạy: mở `http://<host>:8080/swagger-ui.html` (qua ALB DNS lúc deploy thật, `alb_dns_name` output ở
`phase2-compute`).

Hầu hết endpoint cần Bearer JWT:

1. `POST /api/auth/register` hoặc `/api/auth/login` — lấy `accessToken` từ response.
2. Trong Swagger UI, bấm nút **Authorize** (góc trên phải) → dán `accessToken` (không cần gõ chữ `Bearer `, Swagger tự
   thêm) → Authorize.
3. Các request "Try it out" sau đó tự đính kèm header `Authorization`.

Endpoint public không cần token: `GET /api/tours/**`, `POST /api/auth/**`, `/swagger-ui/**`, `/v3/api-docs/**`,
`/actuator/health`.

OpenAPI JSON thô (không phải UI): `GET /v3/api-docs`.

## Health check

`GET /actuator/health` — dùng làm ALB target group health check (`health_check_path` ở `phase2-compute/variables.tf`).
Chỉ expose đúng endpoint này qua Actuator (`management.endpoints.web.exposure.include: health` trong
`application.yaml`), không mở `/actuator/**` toàn bộ.

## Migration DB

Flyway tự chạy lúc app start (`spring.flyway.enabled: true`), migration ở
`src/main/resources/db/migration/V1__init_schema.sql`. Không dùng `ddl-auto: update` — schema chỉ đổi qua migration file
mới (`V2__...`), Hibernate chỉ `validate` khớp entity với schema thật.
