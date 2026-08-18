# Phase 1 — VPC Networking

Domain 1 SAA-C03: VPC 2 AZ, public/private subnet, Internet Gateway, route
table, NAT instance (tùy chọn). Đây là phần bị hỏi nhiều nhất trong đề thi
nhưng dễ bị học sinh bỏ qua vì tưởng "chỉ là hạ tầng nền".

## Trước khi chạy

```bash
curl.exe ifconfig.me     # lấy IP cá nhân, thêm /32 vào my_ip_cidr
cp terraform.tfvars.example terraform.tfvars
# sửa my_ip_cidr, region nếu cần
```

## Chạy

```bash
terraform init
terraform apply
```

## Những gì được dựng

- 1 VPC, CIDR `10.0.0.0/16`
- 2 public subnet (mỗi AZ 1), route ra Internet Gateway
- 2 private subnet (mỗi AZ 1), chưa có route ra internet (đúng chuẩn —
  private subnet không nên có internet trực tiếp)
- (Tùy chọn) 1 NAT instance ở public subnet, cho private subnet ra internet
  qua nó nếu `enable_nat_instance = true`

## Bài tập thực hành gợi ý (để nhớ lâu, không chỉ apply rồi thôi)

1. Vào Console, thử ping từ instance ở private subnet ra ngoài khi
   `enable_nat_instance = false` → quan sát fail, hiểu vì sao.
2. Bật `enable_nat_instance = true`, `apply` lại, thử ping lại → thành công.
   Đây chính là khái niệm SAA-C03 hay hỏi: "NAT Gateway vs NAT Instance vs
   Internet Gateway khác gì nhau".
3. Thử sửa Security Group NAT chỉ cho phép 1 subnet CIDR, quan sát subnet
   còn lại mất kết nối → hiểu SG là stateful, áp theo ENI.
4. So sánh với NACL (chưa có trong phase này) — NACL là stateless, áp theo
   subnet. Có thể tự thêm 1 NACL để thử chặn 1 port cụ thể.

## Destroy sau buổi học

```bash
terraform destroy
```

VPC/subnet không tốn phí, nhưng nếu có bật NAT instance thì nên destroy để
tránh cộng dồn giờ chạy EC2 (free tier chỉ có 750h/tháng cho toàn account).
