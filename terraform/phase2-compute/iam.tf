# IAM role cho EC2 để dùng SSM Session Manager — thay hẳn SSH/bastion. Đây đúng là pattern SAA-C03 hay hỏi: "làm sao
# truy cập private instance mà không cần bastion host / mở port 22".

data "aws_caller_identity" "current" {}

resource "aws_iam_role" "ec2_ssm" {
  name = "${var.project_name}-ec2-ssm-role"

  assume_role_policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect    = "Allow"
      Principal = { Service = "ec2.amazonaws.com" }
      Action    = "sts:AssumeRole"
    }]
  })
}

resource "aws_iam_role_policy_attachment" "ssm_core" {
  role       = aws_iam_role.ec2_ssm.name
  policy_arn = "arn:aws:iam::aws:policy/AmazonSSMManagedInstanceCore"
}

resource "aws_iam_instance_profile" "ec2_ssm" {
  name = "${var.project_name}-ec2-ssm-profile"
  role = aws_iam_role.ec2_ssm.name
}

# Backend fetch RDS password lúc chạy qua "aws-secretsmanager:${RDS_SECRET_ARN}" (Spring Cloud AWS). RDS-managed
# master-user secret luôn đặt tên với tiền tố "rds!db-" (theo tài liệu AWS chính thức), không biết trước tên chính xác
# nên phải dùng wildcard ở đây.
resource "aws_iam_role_policy" "secrets_manager_access" {
  name = "${var.project_name}-secrets-manager-access"
  role = aws_iam_role.ec2_ssm.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect   = "Allow"
      Action   = "secretsmanager:GetSecretValue"
      Resource = "arn:aws:secretsmanager:${var.aws_region}:${data.aws_caller_identity.current.account_id}:secret:rds!db-*"
    }]
  })
}

# Module cart (Spring Cloud AWS DynamoDbTemplate) đọc/ghi bảng session của Phase 3.
resource "aws_iam_role_policy" "dynamodb_access" {
  name = "${var.project_name}-dynamodb-access"
  role = aws_iam_role.ec2_ssm.id

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [{
      Effect = "Allow"
      Action = [
        "dynamodb:GetItem",
        "dynamodb:PutItem",
        "dynamodb:UpdateItem",
        "dynamodb:DeleteItem",
        "dynamodb:Query",
      ]
      Resource = "arn:aws:dynamodb:${var.aws_region}:${data.aws_caller_identity.current.account_id}:table/${var.project_name}-sessions"
    }]
  })
}
