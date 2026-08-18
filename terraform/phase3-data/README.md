# Phase 3 — Data (RDS + DynamoDB)

Domain 1 SAA-C03: RDS Single-AZ, khái niệm Multi-AZ/Read Replica, và
DynamoDB cho session/cart (pattern polyglot persistence).

## Chạy

```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform apply
```

## Lấy password RDS

Password không nằm trong Terraform state — AWS tự sinh và lưu trong Secrets
Manager:

```bash
aws secretsmanager get-secret-value \
  --secret-id "$(terraform output -raw rds_master_secret_arn)" \
  --query SecretString --output text
```

## Bài tập thực hành

1. Thử bật `multi_az = true`, `apply` lại → quan sát AWS tạo standby ở AZ
   khác. Đây chính là câu hỏi thi kinh điển: **Multi-AZ là để failover
   (HA)**, không phải để scale read — muốn scale read phải dùng **Read
   Replica**.
2. (Optional, nếu muốn thực hành Read Replica) tạo thêm
   `aws_db_instance` với `replicate_source_db = aws_db_instance.main.identifier`.
3. Query thử DynamoDB bằng AWS CLI, so sánh latency/mô hình dữ liệu với
   RDS — hiểu vì sao session/cart hợp với NoSQL hơn là quan hệ.

## Chi phí

- RDS `db.t3.micro` Single-AZ: free tier 750h/tháng
- Multi-AZ: **không free tier**, nhân đôi giá — chỉ bật vài giờ để thử
- DynamoDB PAY_PER_REQUEST: gần $0 ở traffic học tập

## Destroy sau buổi học

```bash
terraform destroy
```
