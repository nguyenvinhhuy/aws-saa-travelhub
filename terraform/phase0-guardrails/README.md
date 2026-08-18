# Phase 0 — Guardrails (Budgets Alarm)

Chạy **một lần đầu tiên**, trước khi làm bất kỳ phase nào khác. Không cần
destroy — đây là lớp bảo vệ chi phí, giữ nguyên suốt quá trình thực hành.

## Chạy

```bash
cp terraform.tfvars.example terraform.tfvars
# sửa alert_email nếu cần
terraform init
terraform apply
```

## Sau khi apply

- Bạn sẽ nhận email xác nhận từ AWS Budgets — cần confirm subscription
  (giống SNS) để nhận cảnh báo.
- Cảnh báo **FORECASTED** ở $5: báo trước khi có nguy cơ vượt ngưỡng.
- Cảnh báo **ACTUAL** ở $10: báo khi đã thực sự chi tới ngưỡng.
- Muốn siết chặt hơn, giảm `monthly_budget_limit` trong `terraform.tfvars`.

## Không destroy phase này

Budget alarm không tốn phí và nên chạy suốt quá trình học. Chỉ `destroy`
nếu bạn ngừng hẳn project.
