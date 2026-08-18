# Lộ trình 8 phase — vừa ôn thi vừa build portfolio

Mỗi phase map tới domain SAA-C03 tương ứng, để bạn biết mình đang "trả bài"
phần nào của kỳ thi. Thời lượng ước tính cho người đã học xong khóa, cần
thực hành lại.

| Phase | Nội dung | SAA-C03 Domain | Thời gian | Chi phí thực hành |
|-------|----------|-----------------|-----------|---------------------|
| 0 | Budgets alarm, IAM baseline, tài khoản sandbox | Domain 4 (Cost) | 1 buổi | $0 |
| 1 | VPC 2 AZ, public/private subnet, IGW, NAT instance, SG/NACL | Domain 1 (Resilient Arch) | 2-3 buổi | ~$0 (free tier) |
| 2 | EC2 + ALB + ASG, health check, scaling policy | Domain 1 + 2 | 3-4 buổi | $0.5-1/buổi (ALB) |
| 3 | RDS Single-AZ → bật Multi-AZ thử, Read Replica, DynamoDB | Domain 1 | 2-3 buổi | $0-1/buổi |
| 4 | SQS + Lambda (Spring Boot + SnapStart) + SNS + SES, xử lý đặt hàng bất đồng bộ | Domain 2 (High-Performing) | 2 buổi | vài cent/tháng |
| 5 | S3 + CloudFront + Route 53 (routing, failover) | Domain 2 | 2 buổi | ~$0 |
| 6 | IAM least-privilege, KMS, Secrets Manager, WAF | Domain 3 (Secure) | 2 buổi | ~$0 |
| 7 | CloudWatch dashboard/alarm, CloudTrail, X-Ray | Domain 3 + 4 | 1-2 buổi | ~$0 |
| 8 | DR drill: tắt 1 AZ, failover Route 53, backup/restore | Domain 1 + 4 | 1-2 buổi | ~$0 |

**Tổng: ~6-8 tuần** nếu học 2-3 buổi/tuần.

## Vì sao thứ tự này

- Phase 1 (networking) là nền của mọi thứ sau — và đúng phần thi hỏi nhiều
  nhất nhưng dễ bị bỏ qua nếu chỉ học lý thuyết.
- Phase 2-3 là "xương sống" của Domain 1 (Resilient Architecture) — ASG,
  Multi-AZ, Read Replica là các câu hỏi kinh điển trong đề thi.
- Phase 4-5 dạy tư duy decoupling — chủ đề SAA-C03 rất thích hỏi ("làm sao
  giảm coupling giữa 2 service", "xử lý traffic đột biến").
- Phase 6-7 dễ bị bỏ quên khi tự học nhưng chiếm khá nhiều điểm thi
  (Domain 3: Secure Architecture ~30%).
- Phase 8 (DR) là phần biến kiến thức lý thuyết thành hiểu thật — bạn sẽ
  nhớ RTO/RPO khác gì Multi-AZ vs Read Replica sau khi tự tay làm failover.

## Sau khi xong: checklist portfolio

- [ ] Repo Terraform đầy đủ, README có diagram
- [ ] 1 bài case-study (README hoặc blog) mô tả: vấn đề → kiến trúc → trade-off
- [ ] Screenshot/video demo: scaling khi tải tăng, failover khi tắt 1 AZ
- [ ] Cost report: chi phí thực tế đã tốn qua Cost Explorer
- [ ] (Optional) CI/CD: GitHub Actions chạy `terraform plan` khi có PR

## Bước tiếp theo ngay bây giờ

1. Tạo tài khoản AWS riêng cho project (hoặc dùng sandbox có sẵn).
2. Chạy Phase 0 (Budgets alarm) — xem [terraform/phase0-guardrails](terraform/phase0-guardrails).
3. Chạy Phase 1 (VPC) — xem [terraform/phase1-networking](terraform/phase1-networking).
