# Phase 6 — Security (IAM + KMS + Secrets Manager + WAF)

Domain 3 SAA-C03 (~30% đề thi) — phần hay bị bỏ quên khi tự học nhưng
chiếm điểm nhiều.

## Chạy

```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform apply
```

## Nội dung và lý do chọn

- **IAM ABAC** ([iam.tf](iam.tf)): policy cấp quyền Start/Stop EC2 theo tag
  `Project` thay vì liệt kê ARN — pattern scale được khi resource tăng.
  Chú ý: các action `Describe*/List*` luôn phải `Resource = "*"`, đây là
  giới hạn của AWS, không phải thiếu sót của policy.
- **KMS CMK** ([kms.tf](kms.tf)): tạo customer-managed key, minh hoạ đúng
  cái hay gây lỗi nhất — **key policy** (resource policy của KMS) khác với
  **IAM policy**; thiếu statement cho root account sẽ tự lock key.
- **Secrets Manager** ([secrets.tf](secrets.tf)): lưu 1 secret mẫu, mã hoá
  bằng CMK vừa tạo — minh hoạ Secrets Manager luôn cần 1 KMS key đứng sau.
- **WAFv2** ([waf.tf](waf.tf)): Web ACL với AWS Managed Rules Common Rule
  Set (chặn SQLi/XSS phổ biến), gắn vào ALB của Phase 2 nếu
  `enable_waf_on_alb = true`.

## Bài tập thực hành

1. Thử gửi request có payload SQL injection tới ALB (`enable_waf_on_alb =
   true`) → quan sát WAF chặn (CloudWatch metric `BlockedRequests`).
2. Xoá statement root khỏi key policy trong `kms.tf`, apply thử → quan sát
   lỗi/khoá quyền — rồi trả lại để hiểu tại sao statement đó bắt buộc.
3. Gắn thêm `enable_key_rotation` (đã có) — kiểm tra trong Console KMS.

## Mở rộng (không implement sẵn, tự làm nếu muốn)

WAF cho **CloudFront** (Phase 5) yêu cầu WebACL `scope = "CLOUDFRONT"` và
**bắt buộc tạo ở region us-east-1** — khác hẳn ALB (regional, theo region
bạn chọn). Đây là điểm SAA-C03 hay hỏi riêng. Muốn thực hành: tạo thêm 1
`provider "aws" { alias = "us_east_1", region = "us-east-1" }`, 1
`aws_wafv2_web_acl` scope CLOUDFRONT dùng provider đó, rồi gán ARN vào
`web_acl_id` trong `aws_cloudfront_distribution` ở Phase 5.

## Chi phí

WAF: ~$5/tháng cho Web ACL + $1/rule + $0.60/1 triệu request — bật/apply
theo buổi rồi destroy để tránh cộng dồn. KMS/Secrets Manager: ~$1/tháng
mỗi cái nếu giữ lâu — cân nhắc destroy nếu chỉ học 1 buổi.

## Destroy sau buổi học

```bash
terraform destroy
```
