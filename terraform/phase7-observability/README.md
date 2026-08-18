# Phase 7 — Observability (CloudWatch + CloudTrail + X-Ray)

Domain 3 + 4 SAA-C03: giám sát, audit log, và distributed tracing — phần
hay bị coi là "phụ" nhưng đề thi hỏi khá đều.

## Chạy

```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform apply
```

## Bật thêm X-Ray active tracing (sau khi apply Phase 7 với
`enable_xray_on_lambda = true`)

Vào `../phase4-decoupling/lambda.tf`, thêm block sau vào
`aws_lambda_function.order_processor`, rồi `terraform apply` lại ở Phase 4:

```hcl
tracing_config {
  mode = "Active"
}
```

## Bài tập thực hành

1. Mở CloudWatch Dashboard `${project_name}-overview` — quan sát CPU/Request
   count đổi theo tải bạn tạo ở Phase 2.
2. Bật `enable_asg_alarm = true`, tạo tải CPU cao (Phase 2, bài tập 3) →
   nhận email cảnh báo từ SNS khi CPU > 80% trong 2 chu kỳ liên tiếp.
3. Xem CloudTrail log trong S3 (`aws s3 ls s3://<bucket>/AWSLogs/... `) —
   tìm 1 event `RunInstances` hoặc `CreateBucket` bạn vừa tạo, hiểu đây là
   "ai làm gì, lúc nào" cho mục đích audit/forensics.
4. So sánh CloudTrail (audit API calls) vs CloudWatch Logs (log ứng dụng)
   vs X-Ray (trace latency giữa các service) — 3 công cụ trả lời 3 câu hỏi
   khác nhau, đề thi hay đánh lẫn 3 cái này.

## Chi phí

CloudTrail (1 trail management events): free. CloudWatch Dashboard: 3 đầu
tiên free, thêm thì $3/tháng/dashboard. Alarm: 10 đầu free.

## Destroy sau buổi học

```bash
terraform destroy
```

CloudTrail log trong S3 sẽ mất khi bucket bị xoá — nếu muốn giữ log để
tham khảo, bỏ qua bước destroy bucket này hoặc backup trước.
