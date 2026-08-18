# Phase 8 — DR Drill (Backup + Route 53 Failover)

Domain 1 + 4 SAA-C03: đây là phase biến lý thuyết RTO/RPO/Multi-AZ/Backup
thành trải nghiệm thật — bạn tự tay tắt 1 thứ và xem hệ thống phản ứng ra
sao.

## Chạy

```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform apply
```

Không cần domain riêng để thấy site dự phòng và backup plan hoạt động —
chỉ cần domain khi muốn thực hành thật Route 53 failover routing.

## Bài tập thực hành (quan trọng nhất của cả project)

1. **DR drill thật**: nếu có domain + `enable_alb_failover = true`, vào
   Phase 2, `terraform destroy` (hoặc scale ASG về 0) để giả lập ALB chết
   → chờ Route 53 health check phát hiện (3 lần fail x 30s) → DNS tự
   chuyển sang site dự phòng ở `dr_region`. Đây chính là **Active-Passive
   DR pattern** SAA-C03 hay hỏi.
2. Vào AWS Backup Console, xem backup plan đã tạo — trigger 1 backup thủ
   công (không cần chờ lịch `cron(0 3 * * ? *)`) để thấy snapshot RDS xuất
   hiện trong vault.
3. Restore thử từ 1 backup → so sánh thời gian restore (RTO thực tế) với
   con số bạn học trong khóa (Multi-AZ failover ~1-2 phút vs restore from
   backup ~10-30 phút) — hiểu tại sao 2 cơ chế này giải quyết 2 vấn đề khác
   nhau (HA vs DR).

## Chi phí

- AWS Backup: tính theo GB lưu trữ snapshot — RDS `db.t3.micro` 20GB retain
  7 ngày ~$0.5-1/tháng
- S3 site dự phòng: gần $0
- Route 53 health check: $0.50-1/tháng/health check (không free tier)

## Destroy sau buổi học

```bash
terraform destroy
```

Nếu muốn giữ lại backup plan để thực hành restore sau, chỉ destroy phần
Route 53 (`enable_alb_failover = false`, apply lại) và giữ `enable_rds_backup
= true`.
