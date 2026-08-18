# SETUP — Cài Terraform CLI + AWS CLI (Windows)

## 1. Cài Terraform CLI

### Cách 1 — winget (khuyến nghị, có sẵn trên Windows 11)

```powershell
winget install Hashicorp.Terraform
```

### Cách 2 — Chocolatey (nếu đã dùng choco)

```powershell
choco install terraform
```

### Cách 3 — Cài tay (nếu 2 cách trên không dùng được)

```powershell
Invoke-WebRequest -Uri "https://releases.hashicorp.com/terraform/1.15.8/terraform_1.15.8_windows_amd64.zip" -OutFile "$env:TEMP\terraform.zip"
Expand-Archive -Path "$env:TEMP\terraform.zip" -DestinationPath "C:\terraform" -Force
```

Sau đó thêm `C:\terraform` vào PATH (Settings → System → About → Advanced
system settings → Environment Variables → Path → New).

Kiểm tra bản mới nhất tại [releases.hashicorp.com/terraform](https://releases.hashicorp.com/terraform/)
nếu 1.15.8 đã cũ hơn khi bạn đọc file này.

### Verify

```powershell
terraform -version
```

## 2. Cài AWS CLI v2

### Cách 1 — winget (khuyến nghị)

```powershell
winget install Amazon.AWSCLI
```

### Cách 2 — MSI installer chính thức

```powershell
Invoke-WebRequest -Uri "https://awscli.amazonaws.com/AWSCLIV2.msi" -OutFile "$env:TEMP\AWSCLIV2.msi"
Start-Process msiexec.exe -ArgumentList "/i `"$env:TEMP\AWSCLIV2.msi`" /quiet" -Wait
```

MSI này luôn tự lấy bản mới nhất — không cần pin version.

### Verify

```powershell
aws --version
```

Mở terminal mới (PowerShell) sau khi cài để PATH được nạp lại nếu
`terraform`/`aws` chưa nhận lệnh.

## 3. Tạo IAM user riêng cho project (KHÔNG dùng root account)

Root account access key là rủi ro bảo mật lớn nhất khi tự học AWS — nếu
key bị lộ (commit nhầm lên GitHub, log ra terminal...), kẻ tấn công có
toàn quyền account. Luôn tạo IAM user riêng:

1. Console AWS → IAM → Users → Create user → tên ví dụ `travelhub-terraform`
2. Attach policy: `AdministratorAccess` **cho account sandbox học tập**
   (production thật nên scope hẹp hơn, nhưng project này cần tạo nhiều
   loại resource khác nhau nên dùng Admin cho tiện — chấp nhận được vì
   đây là tài khoản cá nhân dùng để học, không phải môi trường nhiều
   người dùng chung)
3. Security credentials → Create access key → chọn use case
   "Command Line Interface (CLI)" → lưu **Access key ID** và
   **Secret access key** (chỉ hiện 1 lần)

## 4. Cấu hình AWS CLI

```powershell
aws configure
```

Nhập theo thứ tự:
```
AWS Access Key ID: <access key vừa tạo>
AWS Secret Access Key: <secret key vừa tạo>
Default region name: ap-southeast-1
Default output format: json
```

### Verify — xác nhận CLI đã nhận đúng identity

```powershell
aws sts get-caller-identity
```

Kết quả phải trả về đúng `Account` và `arn:aws:iam::...:user/travelhub-terraform`
(không phải root).

## 5. Chạy thử Phase 0 để xác nhận toàn bộ chuỗi hoạt động

```powershell
cd terraform\phase0-guardrails
Copy-Item terraform.tfvars.example terraform.tfvars
terraform init
terraform validate
terraform plan
```

`terraform validate` phải pass, `terraform plan` phải hiện ra kế hoạch tạo
budget alarm — nếu cả hai chạy sạch, môi trường đã sẵn sàng cho các phase
còn lại. Chưa `apply` — chỉ cần xác nhận setup đúng ở bước này.

## Bảo mật access key — lưu ý quan trọng

- **Không bao giờ** paste access key vào chat, commit vào git, hoặc để
  trong file `.tf`/`terraform.tfvars` — các file này chỉ chứa cấu hình,
  không chứa credentials.
- Access key nằm ở `~/.aws/credentials` sau khi `aws configure` — không
  chia sẻ file này.
- Nếu nghi ngờ key bị lộ: IAM Console → user → Security credentials →
  Deactivate/Delete access key ngay, tạo key mới.
