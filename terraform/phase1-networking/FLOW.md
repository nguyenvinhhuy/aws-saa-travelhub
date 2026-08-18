# Flow thực hành Phase 1 — VPC Networking

File này khác [README.md](README.md) — README nói "cái gì được dựng, tại
sao", còn file này mô phỏng **toàn bộ flow từ lúc nhận task tới lúc dọn
dẹp**, gồm 2 phần rất khác nhau:

- **Phần A**: flow lúc **CHƯA có file `.tf` nào cả** — bạn chỉ có 1 yêu
  cầu bằng lời, phải tự research ra cần dùng resource gì. Đây là phần hay
  bị bỏ qua khi nhìn code đã viết sẵn (giống nãy tôi bỏ qua), nhưng là
  phần khó và quan trọng nhất trong công việc thật — không ai đưa sẵn code
  cho bạn.
- **Phần B**: flow **SAU KHI đã có code** — gõ lệnh Terraform theo thứ
  tự, đây là phần máy móc, dễ hơn nhiều so với Phần A. Phần B đánh số
  Bước 0-8 riêng, không tiếp nối số của Phần A.

Điều kiện trước khi bắt đầu: đã cài Terraform + AWS CLI, đã `aws configure`
xong (xem [SETUP.md](../../SETUP.md) nếu chưa).

---

## PHẦN A — Từ yêu cầu tới code (chưa có file `.tf` nào)

#### Bước 0 — Nhận task, viết lại bằng ngôn ngữ kỹ thuật

Task gốc (giống cách sếp/khách hàng nói): *"Dựng network nền cho app, có
chỗ đặt máy chủ web công khai và chỗ đặt database riêng, 2 khu vực để
không sập hết nếu 1 khu vực lỗi, tiết kiệm chi phí."*

Việc đầu tiên **không phải mở VS Code** — là dịch câu đó ra khái niệm AWS
cụ thể:

| Câu yêu cầu | Khái niệm AWS tương ứng |
|---|---|
| "network nền cho app" | VPC |
| "chỗ đặt web công khai" | Public subnet (có route ra Internet Gateway) |
| "chỗ đặt database riêng" | Private subnet (không route ra internet trực tiếp) |
| "2 khu vực không sập hết" | 2 Availability Zone (đây là câu SAA-C03 hỏi thẳng: "Multi-AZ để làm gì") |
| "tiết kiệm chi phí" | Tránh NAT Gateway (đắt), ưu tiên NAT Instance hoặc bỏ NAT |

Nếu câu yêu cầu mơ hồ hơn (thực tế thường vậy), đây là lúc **hỏi lại
người giao task** trước khi research, không đoán bừa.

#### Bước 1 — Research: resource nào tồn tại để làm việc này?

Vào [registry.terraform.io/providers/hashicorp/aws/latest/docs](https://registry.terraform.io/providers/hashicorp/aws/latest/docs),
tra theo **tên khái niệm AWS** (không phải tên biến bạn tự đặt):

| Tìm từ khoá | Ra resource | Đọc phần nào trong doc |
|---|---|---|
| "vpc" | `aws_vpc` | Argument Reference — biết `cidr_block` là bắt buộc, `enable_dns_support`/`enable_dns_hostnames` là optional (mặc định `true` từ 1 thời điểm nào đó, nhưng khai báo rõ cho chắc) |
| "subnet" | `aws_subnet` | Biết `availability_zone` optional (AWS tự chọn nếu bỏ trống) — nhưng bài này CẦN chỉ định rõ vì muốn kiểm soát AZ nào |
| "internet gateway" | `aws_internet_gateway` | Biết nó cần `vpc_id`, không có gì phức tạp |
| "route table" | `aws_route_table`, `aws_route_table_association` | Biết đây là 2 resource TÁCH RIÊNG — table định nghĩa route, association gắn table vào subnet — không phải 1 resource duy nhất |

Đây chính là lúc bạn biết **cần đúng 5 loại resource này**, trước khi viết
1 dòng code nào.

#### Bước 2 — Research: đọc doc AWS (không phải doc Terraform) để hiểu khái niệm + best practice

Doc Terraform chỉ nói "field nào tồn tại", **không nói "nên dùng thế
nào"**. Muốn biết best practice, phải đọc thêm:

- **AWS VPC User Guide**: NAT Gateway vs NAT Instance khác gì — đọc xong
  mới biết NAT Gateway managed (không cần patch, tự HA) nhưng tính phí
  theo giờ + data, còn NAT Instance là EC2 thường, rẻ hơn (free tier) nhưng
  tự quản lý, tự chịu trách nhiệm nếu nó chết (không tự HA).
- **AWS Pricing page**: NAT Gateway ~$0.045/giờ + data transfer ≈
  $32/tháng chạy 24/7 → đây là **số liệu** dẫn tới quyết định "né NAT
  Gateway" đã ghi trong [README.md](../../README.md) của cả project, không
  phải tôi tự nghĩ ra.
- **AWS Well-Architected Framework (Reliability pillar)**: lý do "2 AZ" —
  1 AZ có thể mất điện/mất mạng độc lập, dùng ≥2 AZ là pattern chuẩn cho
  mọi service quan trọng.

#### Bước 3 — Thiết kế TRƯỚC khi viết code (trên giấy/note, chưa mở editor)

Từ 2 bước research trên, quyết định trước:

```
CIDR VPC:        10.0.0.0/16
Public subnet:   10.0.0.0/24 (AZ-a), 10.0.1.0/24 (AZ-b)
Private subnet:  10.0.10.0/24 (AZ-a), 10.0.11.0/24 (AZ-b)
NAT:             Instance (free tier), TÙY CHỌN qua 1 biến bật/tắt
Chia file:       main.tf (core networking, luôn cần) / nat.tf (tuỳ chọn, tách riêng)
```

**Đây mới là lúc bạn mở VS Code và bắt đầu gõ `resource "aws_vpc" "main"
{ ... }`** — và trong lúc gõ, vẫn tiếp tục tra lại doc argument reference
liên tục (không ai nhớ hết field của từng resource), giống hệt comment
`# Search doc tạo Security Group mở port 80` trong bài lab bạn gửi.

---

## PHẦN B — Đã có code, chạy lệnh Terraform

Từ đây là phần bạn đã hỏi ban đầu — thứ tự lệnh, biết trước kết quả mong
đợi. Phần này **dễ và máy móc hơn Phần A nhiều** vì không cần tự quyết
định gì nữa, chỉ làm theo đúng thứ tự.

#### Bước 0 — Vào đúng thư mục

```powershell
cd D:\aws-saa-travelhub\terraform\phase1-networking
```

Mọi lệnh Terraform chỉ tác động tới file `.tf` trong **thư mục hiện tại**
— đứng nhầm thư mục là nguyên nhân phổ biến nhất khi thấy "sao apply mà
không có gì xảy ra" hoặc "sao lại tạo nhầm phase khác".

### Bước 1 — Tạo file giá trị thật từ file mẫu

```powershell
Copy-Item terraform.tfvars.example terraform.tfvars
```

Mở `terraform.tfvars` lên, sửa dòng `my_ip_cidr` — lấy IP của bạn:

```powershell
curl.exe ifconfig.me
```

Thêm `/32` vào sau IP lấy được (ví dụ `113.22.44.10/32`), dán vào
`my_ip_cidr` trong `terraform.tfvars`.

> `terraform.tfvars` sẽ được `.gitignore` bỏ qua nếu bạn dùng git về sau —
> vì đây là giá trị thật (IP cá nhân), khác `terraform.tfvars.example` là
> file mẫu để chia sẻ.

### Bước 2 — `terraform init`

```powershell
terraform init
```

**Terraform làm gì:** đọc `versions.tf`, thấy cần AWS provider `~> 6.0` →
tự tải về, lưu trong thư mục ẩn `.terraform/` (không commit lên git) và
ghi lại version chính xác đã tải vào `.terraform.lock.hcl` (**file này
NÊN commit**, để lần sau `init` luôn ra đúng version, không bị lệch).

**Kết quả mong đợi:** dòng cuối in ra `Terraform has been successfully
initialized!`. Nếu lỗi ở bước này, thường là do không có mạng hoặc
`versions.tf` viết sai cú pháp.

### Bước 3 — `terraform fmt` (tuỳ chọn nhưng nên làm)

```powershell
terraform fmt
```

Tự căn lại khoảng trắng/thẳng cột `=` cho toàn bộ file `.tf` trong thư
mục. Không ảnh hưởng logic, chỉ để code dễ đọc. Nếu không có gì lệch, lệnh
này chạy xong không in ra gì cả — đó là bình thường.

### Bước 4 — `terraform validate`

```powershell
terraform validate
```

Kiểm tra **cú pháp HCL đúng không** (thiếu dấu `}`, sai tên argument...).
**Không** kiểm tra credentials AWS đúng/sai, không gọi API AWS. Chỉ cần
đọc file, xong.

**Kết quả mong đợi:** `Success! The configuration is valid.`

### Bước 5 — `terraform plan`

```powershell
terraform plan
```

Đây là bước **quan trọng nhất** — Terraform gọi API AWS để so sánh
"những gì đang có trên AWS" với "những gì code khai báo", rồi in ra sẽ
tạo/sửa/xoá gì, **chưa làm gì thật**.

**Kết quả mong đợi** (nếu để `enable_nat_instance = false` như mặc định):

```
Plan: 13 to add, 0 to change, 0 to destroy.
```

Đếm ra 13 = 1 VPC + 1 IGW + 2 public subnet + 1 public route table + 2
public route table association + 2 private subnet + 2 private route
table + 2 private route table association (số thật có thể khác nếu bạn
đổi số subnet trong `terraform.tfvars`). Nếu bật `enable_nat_instance =
true`, cộng thêm 4 nữa (1 EC2 NAT + 1 SG + 2 route — mỗi private route
table 1 route riêng trỏ qua NAT) → tổng 17 — đúng theo cơ chế `count` đã
học ở phần trước.

**Đọc kỹ trước khi qua bước 6** — nếu thấy dòng `-` (destroy) mà bạn không
ngờ tới, DỪNG lại, hỏi lại trước khi apply.

### Bước 6 — `terraform apply`

```powershell
terraform apply
```

Terraform in lại plan lần nữa, hỏi:

```
Do you want to perform these actions?
  Terraform will perform the actions described above.
  Only 'yes' will be accepted to approve.

  Enter a value:
```

Gõ `yes` rồi Enter. Chờ khoảng 30-60s (VPC/subnet tạo nhanh; nếu bật NAT
instance sẽ lâu hơn vài chục giây do phải boot EC2).

**Kết quả mong đợi:** dòng cuối `Apply complete! Resources: 13 added, 0
changed, 0 destroyed.` kèm output:

```
Outputs:

nat_instance_public_ip = null
private_subnet_ids = [
  "subnet-0abc...",
  "subnet-0def...",
]
public_subnet_ids = [
  "subnet-0111...",
  "subnet-0222...",
]
vpc_id = "vpc-0xyz..."
```

Ngay lúc này, Terraform tạo ra file `terraform.tfstate` trong thư mục —
đây là "bộ nhớ" để Terraform biết những ID thật này thuộc về resource nào
trong code.

### Bước 7 — Test thử trên AWS Console

Vào Console → VPC → xác nhận:
- 1 VPC với CIDR `10.0.0.0/16`
- 2 subnet public (map public IP = Yes), 2 subnet private (map public IP =
  No) — đúng 2 AZ khác nhau
- Route table public có route `0.0.0.0/0` → Internet Gateway
- Route table private (2 cái) — nếu `enable_nat_instance = false`, sẽ
  **không có route ra internet nào cả** — đúng như thiết kế, private
  subnet vốn không nên có internet trực tiếp.

### Bước 8 — Dọn dẹp: `terraform destroy`

```powershell
terraform destroy
```

Gõ `yes` khi được hỏi. Terraform đọc `terraform.tfstate`, tìm ngược lên
AWS, xoá theo **thứ tự ngược phụ thuộc** (route table association trước,
VPC xoá cuối — vì các resource khác đang "gắn" vào VPC, phải xoá hết rồi
mới xoá được VPC).

**Kết quả mong đợi:** `Destroy complete! Resources: 13 destroyed.`

VPC/subnet không tốn phí nên bước này với Phase 1 không bắt buộc gấp —
nhưng nếu bạn có bật `enable_nat_instance = true` (có EC2 chạy), **destroy
ngay sau buổi học** để không bị cộng dồn giờ chạy free tier.

---

## Tóm tắt 1 dòng mỗi bước (để nhìn lại nhanh)

```
cd phase1-networking        → đúng thư mục
cp tfvars.example → tfvars  → điền IP cá nhân
terraform init               → tải provider
terraform fmt                → căn format
terraform validate            → check cú pháp
terraform plan                → xem trước, ĐỌC KỸ
terraform apply → yes          → tạo thật
(test trên Console)
terraform destroy → yes        → dọn dẹp
```
