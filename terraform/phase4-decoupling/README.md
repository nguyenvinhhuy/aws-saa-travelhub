# Phase 4 — Decoupling (SQS + Lambda + SNS + SES)

Domain 2 SAA-C03: xử lý bất đồng bộ, giảm coupling giữa "đặt hàng" và "xác
nhận đơn" — chủ đề rất hay bị hỏi ("client không nên chờ downstream xử lý
xong mới trả response").

Lambda viết bằng **Spring Boot (Java 25) + Spring Cloud Function**, bật
**AWS Lambda SnapStart** để giảm cold start JVM. Xem [RISK.md](RISK.md)
cho 2 rủi ro đã biết của SnapStart (uniqueness + frozen connection) trước
khi mở rộng thêm logic.

## Yêu cầu trước khi chạy

- JDK 25 + Maven đã cài (`java -version`, `mvn -version` để kiểm tra)
- Build jar TRƯỚC khi `terraform apply` — Terraform không tự chạy Maven:

```bash
cd lambda_src
mvn clean package
cd ..
```

Kiểm tra ra đúng file `lambda_src/target/order-processor-1.0.0-aws.jar`
(classifier `aws` — bản đã shade toàn bộ dependency) trước khi apply.

## Chạy

```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform apply
```

## Sau khi apply — verify SES

AWS gửi 1 email tới `alert_email` để xác nhận SES identity — **phải bấm
link verify trong email đó**, không tự động hoá được bước này.

## Test thử luồng

```bash
aws sqs send-message \
  --queue-url "$(terraform output -raw orders_queue_url)" \
  --message-body '{"order_id": "TH-001"}'
```

Chờ vài giây → check email nhận từ SNS subscription (cũng cần confirm
subscription 1 lần).

## Bài tập thực hành

1. Gửi 1 message body sai định dạng JSON → quan sát Lambda lỗi, message
   nhảy qua DLQ sau 3 lần retry (`maxReceiveCount = 3` trong
   [sqs.tf](sqs.tf)) → hiểu vì sao DLQ là bắt buộc trong kiến trúc
   event-driven.
2. Xem CloudWatch Logs của Lambda (`/aws/lambda/travelhub-order-processor`)
   để debug.
3. So sánh: nếu dùng SNS fan-out ra nhiều Lambda cùng lúc (thêm 1 Lambda
   subscribe SNS) thì khác gì so với 1 SQS - 1 Lambda 1-1.
4. Vào CloudWatch Logs, tìm log dòng đầu tiên sau khi Lambda không có
   traffic trong vài tiếng (cold start resume từ SnapStart) — so sánh
   thời gian init với 1 lần invoke bình thường ngay sau đó. Đọc thêm
   [RISK.md](RISK.md) trước khi thêm bất kỳ logic sinh mã/token hay kết
   nối RDS trực tiếp vào Lambda này.

## Chi phí

SQS/SNS đều rất rộng free tier, SES sandbox free cho gửi thử. Riêng
Lambda **không còn hoàn toàn $0 như bản Python trước** vì 2 lý do:

- `memory_size = 512` (Spring context cần nhiều RAM hơn Python) → nhiều
  GB-giây hơn mỗi lần chạy so với mức 128MB mặc định.
- **SnapStart tính phí riêng**: phí cache snapshot (~$0.0000015/GB-giây,
  tính tối thiểu 3 tiếng mỗi bản publish) + phí restore
  (~$0.00014/GB mỗi lần cold start resume). Ở quy mô học tập (vài chục
  request/buổi), vẫn chỉ vài cent/tháng — không đáng lo nhưng không còn
  "chắc chắn $0" như trước.

## Destroy sau buổi học

```bash
terraform destroy
```
