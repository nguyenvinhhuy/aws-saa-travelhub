# ABAC (Attribute-Based Access Control) — cấp quyền theo TAG thay vì liệt
# kê ARN cụ thể. Đây là chủ đề Domain 3 SAA-C03: "làm sao scale IAM policy
# khi số lượng resource tăng liên tục mà không phải sửa policy mỗi lần".
#
# Lưu ý quan trọng: ec2:Describe* KHÔNG hỗ trợ resource-level permission
# (AWS bắt buộc Resource = "*" cho các action Describe/List) — đây là giới
# hạn thật của AWS IAM, không phải lỗi ở policy này.

resource "aws_iam_policy" "developer_scoped" {
  name        = "${var.project_name}-developer-abac"
  description = "Start/Stop EC2 chỉ trên resource có tag Project=${var.project_name}"

  policy = jsonencode({
    Version = "2012-10-17"
    Statement = [
      {
        Sid      = "DescribeAlwaysNeedsWildcard"
        Effect   = "Allow"
        Action   = ["ec2:DescribeInstances", "ec2:DescribeTags"]
        Resource = "*"
      },
      {
        Sid      = "StartStopOnlyOwnProjectTag"
        Effect   = "Allow"
        Action   = ["ec2:StartInstances", "ec2:StopInstances"]
        Resource = "arn:aws:ec2:*:*:instance/*"
        Condition = {
          StringEquals = {
            "ec2:ResourceTag/Project" = var.project_name
          }
        }
      },
    ]
  })
}

resource "aws_iam_group" "developers" {
  name = "${var.project_name}-developers"
}

resource "aws_iam_group_policy_attachment" "developers_abac" {
  group      = aws_iam_group.developers.name
  policy_arn = aws_iam_policy.developer_scoped.arn
}
