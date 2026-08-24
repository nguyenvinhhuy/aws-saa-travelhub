# TravelHub — Dự án thực hành sau SAA-C03

Ứng dụng đặt tour/booking giả lập, dựng theo kiến trúc production để ôn và áp dụng kiến thức SAA-C03. Mục tiêu kép:

1. **Ôn thi**: chạm tay vào đúng các dịch vụ/khái niệm SAA-C03 hỏi nhiều nhất (VPC, EC2/ALB/ASG, RDS Multi-AZ,
   decoupling, security, cost).
2. **Portfolio**: có một project thật, dựng bằng Terraform, deploy được, viết được case study khi đi phỏng vấn.

Xem lộ trình chi tiết ở [ROADMAP.md](ROADMAP.md).

## Kiến trúc tổng thể

```
                        Route 53 (failover/health check)
                                  │
                    CloudFront (CDN) ── S3 (frontend tĩnh)
                                  │
                       ALB (2 AZ) ── ASG (EC2, Phase 2)
                                  │
                ┌─────────────────┴──────────────────┐
          RDS MySQL (Single-AZ, Phase 3)        DynamoDB (session/cart)
                                  │
                       SQS ──► Lambda ──► SES (email xác nhận)
                                  │
                                 SNS (fan-out thông báo)
```

## Nguyên tắc chi phí (đọc trước khi làm)

- **Không dùng NAT Gateway** ($32/tháng) → dùng NAT Instance (free tier t3.micro) hoặc bỏ NAT khi chỉ test.
- **Không dùng Aurora** (không có free tier) → dùng RDS MySQL/Postgres `db.t3.micro` Single-AZ (free tier 750h/tháng).
- **ALB không free** (~$16-18/tháng) → chỉ `terraform apply` khi thực hành Phase 2, `terraform destroy` ngay sau buổi
  học.
- **AWS Budgets alarm** được set ngay từ Phase 0, ngưỡng $5 và $10.
- Quy tắc vàng: **apply đầu buổi, destroy cuối buổi** cho mọi phase có compute/database/load balancer.

## Cấu trúc thư mục

```
aws-saa-travelhub/
├── README.md
├── ROADMAP.md
├── SETUP.md
├── backend/                   # Spring Boot REST API — chạy trên EC2/ASG (Phase 2)
├── frontend/                  # React (Vite) — deploy lên S3/CloudFront (Phase 5)
├── terraform/
│   ├── phase0-guardrails/     # Budgets alarm, IAM baseline — apply 1 lần, giữ mãi
│   ├── phase1-networking/     # VPC, subnet, NAT instance, SG
│   ├── phase2-compute/        # ALB, ASG, EC2 (theo sau, dùng phase1 làm nền)
│   ├── phase3-data/           # RDS, DynamoDB
│   ├── phase4-decoupling/     # SQS, SNS, Lambda, SES
│   ├── phase5-edge/           # S3, CloudFront, Route 53
│   ├── phase6-security/       # IAM ABAC, KMS, Secrets Manager, WAF
│   ├── phase7-observability/  # CloudWatch, CloudTrail, X-Ray
│   └── phase8-dr/             # AWS Backup, Route 53 failover drill
└── docs/                      # architecture.svg — sơ đồ kiến trúc tổng thể
```

## Quy trình thực hành mỗi buổi

```bash
cd terraform/phaseN-xxx
terraform init
terraform apply    # dựng, thực hành, quan sát
# ... học, test, chụp screenshot cho portfolio ...
terraform destroy  # tắt trước khi kết thúc buổi
```

Phase 0 và Phase 1 (VPC) gần như free tier hoàn toàn nên có thể giữ lâu dài làm nền cho các phase sau.
