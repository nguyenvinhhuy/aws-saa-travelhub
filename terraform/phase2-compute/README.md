# Phase 2 — Compute (ALB + ASG + EC2)

Domain 1 + 2 SAA-C03: cặp ALB/ASG kinh điển — load balancing, health check,
self-healing, target tracking scaling.

## Trước khi chạy

Instance nằm ở **private subnet**, cần internet ra ngoài để `dnf install
httpd` và để SSM Session Manager hoạt động → **bật NAT instance ở Phase 1
trước**:

```bash
cd ../phase1-networking
# sửa terraform.tfvars: enable_nat_instance = true
terraform apply
```

## Chạy Phase 2

```bash
cp terraform.tfvars.example terraform.tfvars
terraform init
terraform apply
```

Lấy DNS của ALB từ output `alb_dns_name`, mở trình duyệt — refresh vài lần
sẽ thấy instance-id/AZ đổi qua lại giữa 2 AZ (load balancing).

## Bài tập thực hành

1. Vào EC2 Console → Connect → **Session Manager** (không cần SSH key, không
   mở port 22) → xác nhận đúng nguyên tắc "không bastion host".
2. Tắt healthy check giả lập bằng cách `systemctl stop httpd` trên 1
   instance qua Session Manager → quan sát ALB đánh unhealthy → ASG tự
   terminate và launch instance mới (self-healing).
3. Tạo tải giả (`stress-ng --cpu 2 --timeout 120s` qua Session Manager) →
   quan sát CloudWatch alarm kích hoạt target tracking scaling, ASG tăng
   instance.

## Chi phí

- ALB: ~$0.0225/h + LCU (không free tier) — vài giờ thực hành ~$0.1–0.3
- EC2 t3.micro x2: nằm trong free tier 750h/tháng nếu không chạy instance
  nào khác cùng lúc

## Destroy sau buổi học

```bash
terraform destroy
```

Nhớ tắt lại `enable_nat_instance = false` ở Phase 1 nếu không cần nữa.
