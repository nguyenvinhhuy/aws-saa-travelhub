data "aws_caller_identity" "current" {}

resource "aws_kms_key" "app" {
  description             = "${var.project_name} CMK — dùng để mã hoá S3/DynamoDB/Secrets thay cho SSE-S3 mặc định"
  deletion_window_in_days = 7
  enable_key_rotation      = true

  # Key policy khác IAM policy: đây là "resource policy" của chính KMS key —
  # thiếu statement cho root account sẽ tự khoá key khỏi mọi IAM principal,
  # kể cả admin. Đây là lỗi rất hay gặp khi mới học KMS.
  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Sid       = "EnableRootAccountFullAccess"
      Effect    = "Allow"
      Principal = { AWS = "arn:aws:iam::${data.aws_caller_identity.current.account_id}:root" }
      Action    = "kms:*"
      Resource  = "*"
    }]
  })

  tags = {
    Name = "${var.project_name}-cmk"
  }
}

resource "aws_kms_alias" "app" {
  name          = "alias/${var.project_name}-cmk"
  target_key_id = aws_kms_key.app.key_id
}
