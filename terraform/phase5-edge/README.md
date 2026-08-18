# Phase 5 — Edge (S3 + CloudFront + Route 53)

Domain 2 SAA-C03: caching, edge distribution, private S3 origin qua OAC —
đúng pattern "S3 không public nhưng vẫn phục vụ web qua CDN".

## Chạy

```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform apply
```

Không cần domain riêng — để trống `hosted_zone_id`/`domain_name` là chạy
đủ S3 + CloudFront, chỉ bỏ qua bước gắn Route 53 record.

## Kiểm tra

```bash
curl "https://$(terraform output -raw cloudfront_domain_name)"
```

Thử truy cập trực tiếp S3 (không qua CloudFront) → phải bị từ chối (403),
xác nhận bucket policy chỉ cho CloudFront đọc qua OAC.

## Bài tập thực hành

1. Sửa `site/index.html`, `terraform apply` lại, `curl` lại → quan sát
   CloudFront **cache cũ** (chưa invalidate) → hiểu vì sao cần
   `aws cloudfront create-invalidation`.
2. Nếu có domain riêng: điền `hosted_zone_id`, `domain_name`, xin ACM cert
   ở **us-east-1** (bắt buộc, khác region distribution) rồi apply lại.

## Chi phí

CloudFront: 1TB/tháng always-free-tier — gần $0 ở traffic học tập. S3
storage vài KB cũng gần $0.

## Destroy sau buổi học

```bash
terraform destroy
```

CloudFront distribution destroy có thể mất vài phút (cần disable trước khi
xoá) — Terraform tự xử lý, chỉ cần chờ.
