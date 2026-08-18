# SES ở sandbox mode theo default — chỉ gửi được tới địa chỉ đã verify.
# Sau apply, AWS gửi email xác nhận tới alert_email — phải bấm link verify
# thủ công (đây là hành động bên ngoài Terraform, không tự động hoá được).

resource "aws_ses_email_identity" "sender" {
  email = var.alert_email
}
